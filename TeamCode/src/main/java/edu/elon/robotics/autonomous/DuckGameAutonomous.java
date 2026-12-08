package edu.elon.robotics.autonomous;

import com.bylazar.configurables.annotations.Configurable;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;

import java.util.function.BooleanSupplier;

import edu.elon.robotics.JoseTools.DrivingInstruction;
import edu.elon.robotics.hardware.ControlledServo;
import edu.elon.robotics.hardware.KiwiBot;

/**
 * Straightforward, reliable Autonomous OpMode for the Lucky Duck Game.
 */
@Configurable
@Autonomous(name="DuckGameAutonomous", group = "DuckGame")
public class DuckGameAutonomous extends DrivingInstruction {

    // Servo helper objects
    public ControlledServo shoulder, elbow, gripper;

    // Arm preset constants
    public static double SHOULDER_UP = 0.7;
    public static double SHOULDER_DOWN = 0.5;
    public static double ELBOW_UP = 0.3;
    public static double ELBOW_DOWN = 0.5;
    public static double GRIPPER_OPEN = 0.8;
    public static double GRIPPER_CLOSED = 0.45;



    public static double RightDuckoffset = 20;

    // Enums for Driver Station Dropdown Selection
    public enum ConeStrategy { DISTANCE_SENSOR_RAM, MULTI_SWEEP_RAM }
    public enum Side { Right, Left }
    public enum TeamColor { Red, Blue }

    // Static Variables (appear as dropdown menus on Driver Station phone)
    public static Side side = Side.Right;
    public static ConeStrategy coneStrategy = ConeStrategy.MULTI_SWEEP_RAM;
    public static TeamColor teamColor = TeamColor.Red;

    // Field & Cone Constants
    public static double TILE_CM = 59.0;
    public static double CONE_PUSH_DISTANCE_CM = 60.0;

    // Stall / Defense variables
    private int previousTick = 0;
    private ElapsedTime stallTimer = new ElapsedTime();
    private double activeSpeed = 0.3;
    public double sensorReading;

    public static double LeftDuckDistance = 200;
    public static double LeftDuckAngle = 58;

    public DuckGameAutonomous() {
        tag = "[DuckGameAuto]";
        resetInstructions();

        // Queue main autonomous routine to run after START
        addInstruction(this::runAutonomousRoutine);
    }

    private void initArmServos() {
        shoulder = new ControlledServo(robot.servoShoulder, "shoulder", 0.5, 0.14, 0.85);
        elbow    = new ControlledServo(robot.servoElbow, "elbow", 0.5, 0.0, 1.0);
        gripper  = new ControlledServo(robot.servoGripper, "gripper", GRIPPER_OPEN, 0.35, 0.8);

        shoulder.setPosition(SHOULDER_DOWN);
        elbow.setPosition(ELBOW_UP);
        gripper.setPosition(GRIPPER_CLOSED);
        shoulder.update();
        elbow.update();
        gripper.update();
    }

    @Override
    public void runOpMode() throws InterruptedException {

        // 1. Initialize Robot Hardware Base
        robot = new KiwiBot(hardwareMap, true);

        initArmServos();
        gripper.setPosition(GRIPPER_OPEN);
        gripper.update();

        telemetry.addData("Status", "Gripper Open will close in 5 seconds");
        telemetry.update();

        sleep(5000);

        gripper.setPosition(GRIPPER_CLOSED);
        gripper.update();

        telemetry.addData("Status", "Item Secured! Press START when ready.");
        telemetry.update();

        super.runOpMode();
    }

    /**
     * Straightforward Main Autonomous Routine
     */
    private void runAutonomousRoutine() {
        switch (side) {
            case Right:

                RightDuck();

                // 6. Drive until Ram (Cone detection & ramming)
                switch (coneStrategy) {
                    case MULTI_SWEEP_RAM:
                        sweepConePass(TILE_CM /2.0);
                        sleep(300);
                        sweepConePass(TILE_CM / 2.0);
                        sleep(500);
                        sweepConePass(TILE_CM / 2.0);
                        sleep(500);
                        sweepConePass(TILE_CM / 2.0);
                        break;

                    case DISTANCE_SENSOR_RAM:
                        driveUntilRam();
                        break;
                }
                break;


            case Left:
                // Left Side Routine
                LeftDuck();
                break;
        }
    }

    protected void sweepConePass(double stepForwardCm) {
        shoulder.setPosition(SHOULDER_UP);
        shoulder.update();
        print("Initiating Sweep");
        driveDistance(stepForwardCm, 0, Speed.MEDIUM.speed);

        // Turn +90° RIGHT so front plow faces cone
        turnIMU(90, Speed.MEDIUM.speed);

        // Drive forward to push cone off field (+10 pts)
        driveUntilPushedOrTarget(CONE_PUSH_DISTANCE_CM);

        // Back up away from field edge
        driveDistance(-CONE_PUSH_DISTANCE_CM, 0, Speed.MEDIUM.speed);

        // Turn -90° LEFT to face forward again
        turnIMU(-90, Speed.MEDIUM.speed);
        print("Finished Sweep");
    }

    protected void driveUntilRam() {
        double distanceToWall = robot.distanceSensor.getDistance(DistanceUnit.CM);
        activeSpeed = 0.3;
        stallTimer.reset();

        Runnable moveAndMeasure = () -> {
            if (beingPushed()) {
                print("Push detected! Increasing speed to push back!");
                activeSpeed = 0.8;
            } else {
                activeSpeed = 0.3;
            }

            robot.startMove(activeSpeed, 0, 0);
            IMU_correction();
            sensorReading = robot.distanceSensor.getDistance(DistanceUnit.CM);
        };

        BooleanSupplier noConeYet = () -> sensorReading >= (distanceToWall - 30.0);

        drive(noConeYet, moveAndMeasure);

        // Ram right to push cone off field surface (+10 pts)
        driveDistance(0, CONE_PUSH_DISTANCE_CM, Speed.MEDIUM.speed);

        // Strafe left back to 1-tile line
        driveDistance(0, -CONE_PUSH_DISTANCE_CM, Speed.SLOW.speed);
    }

    protected boolean beingPushed() {
        if (stallTimer.milliseconds() > 200) {
            int currentTick = robot.motorLeft.getCurrentPosition();
            int ticksMoved = Math.abs(currentTick - previousTick);

            previousTick = currentTick;
            stallTimer.reset();

            if (ticksMoved < 10) {
                return true;
            }
        }
        return false;
    }

    protected void driveUntilPushedOrTarget(double cmDistance) {
        int targetTicks = robot.convertDistanceToTicks(cmDistance);
        robot.resetDriveEncoders();
        stallTimer.reset();

        BooleanSupplier reachedTarget = () -> Math.abs(robot.motorLeft.getCurrentPosition()) >= targetTicks;

        Runnable driveWithStallCheck = () -> {
            double speed = beingPushed() ? 0.8 : 0.5; // Boosts to 80% if blocked!
            robot.startMove(speed, 0, 0);
            IMU_correction();
        };

        drive(() -> !reachedTarget.getAsBoolean(), driveWithStallCheck);
    }

    protected void RightDuck(){
        // 1. Strafe Left 1 tile
        driveDistance(0, -TILE_CM, Speed.MEDIUM.speed);

        // 2. Move Forward 2 tiles using driveIMU to keep driving 100% straight!
        driveIMU(2 * TILE_CM - RightDuckoffset, Speed.MEDIUM.speed);

        // 3. Rotate -90° LEFT to face the perch on the left
        turnIMU(-90, Speed.MEDIUM.speed);

        elbow.setPosition(ELBOW_UP);
        elbow.update();
        sleep(300);

        driveDistance(8,0,Speed.SLOW.speed);
        // 4. Open Claw
        gripper.setPosition(GRIPPER_OPEN);
        gripper.update();
        sleep(300);
        gripper.setPosition(GRIPPER_CLOSED);
        gripper.update();
        sleep(300);

        // 5. Rotate +90° RIGHT to face forward again
        turnIMU(90, Speed.MEDIUM.speed);

        driveIMU(-0.5 * TILE_CM, Speed.MEDIUM.speed);
    }

    protected void LeftDuck(){
        turnIMU(LeftDuckAngle, 0.3);
        sleep(250);

        // Use driveIMU so driving 200cm stays 100% straight without veering!
        driveIMU(LeftDuckDistance, Speed.MEDIUM.speed);

        shoulder.setPosition(SHOULDER_UP);
        shoulder.update();
        elbow.setPosition(ELBOW_DOWN);
        elbow.update();
        sleep(500);

        turnIMU(120 - LeftDuckAngle, Speed.MEDIUM.speed);
        sleep(250);

        turnIMU(-30, Speed.MEDIUM.speed);

        elbow.setPosition(ELBOW_DOWN);
        elbow.update();
        sleep(300);

        gripper.setPosition(GRIPPER_OPEN);
        gripper.update();
    }
}
