
package edu.elon.robotics.teleop;

import com.bylazar.configurables.annotations.Configurable;
import com.qualcomm.hardware.dfrobot.HuskyLens;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;

import edu.elon.robotics.hardware.ControlledServo;
import edu.elon.robotics.hardware.KiwiBot;

@Configurable
@TeleOp(name = "Competition_TeleOp", group = "TeleOp")
public class CompetitionJose extends LinearOpMode {
//public class WithArmExtraWHY extends DrivingInstruction {
    private KiwiBot robot;

    // Servo controllers
    ControlledServo shoulder, elbow, gripper;

    // =====================================
    // MANUAL ARM SETTINGS
    // =====================================

    private boolean wasAPressed = false;
    private boolean wasBPressed = false;
    private boolean wasXPressed = false;
    private boolean wasYPressed = false;


    public ElapsedTime armTimer = new ElapsedTime();

    public static double SHOULDER_MAX = 0.87;
    public static double SHOULDER_MIN = .5;
    public static double ELBOW_MAX = 0.2;
    public static double ELBOW_MIN = 0.6;
    public static double GRIPPER_MAX = 0.7;
    public static double GRIPPER_MIN = 0.4;

    public final long UP_MOVE_TIME = 2000;

    // Driving speed
    public static double DRIVE_SPEED = 0.5;


    // INITIALIZE ROBOT


    @Override
    public void runOpMode() throws InterruptedException {

        robot = new KiwiBot(hardwareMap, false);

        // Initialize servos
        shoulder = new ControlledServo(
                robot.servoShoulder, "shoulder", SHOULDER_MIN, SHOULDER_MIN, SHOULDER_MAX);

        elbow = new ControlledServo(
                robot.servoElbow, "elbow", ELBOW_MIN, ELBOW_MIN, ELBOW_MAX);

        gripper = new ControlledServo(robot.servoGripper, "gripper", GRIPPER_MAX, GRIPPER_MIN, GRIPPER_MAX);

        shoulder.update();
        elbow.update();
        gripper.update();

        sleep(2000);

        telemetry.addData("Status", "Robot is ready!");
        telemetry.update();

        waitForStart();

        while (opModeIsActive()) {
            control();
            stickDriving();
            telemetry.update();
        }

        robot.stopMove();
    }


    boolean isGripperOpen = true;
    boolean isElbowStraight = false;
    public static double rotateDelta = 0.0025; //:3
    public static long sleepTime = 25;
    public void control() {
        // pressing "A" updates the gripper to open or closed positions
        if (gamepad1.a && !wasAPressed) {
            if (isGripperOpen) {
                gripper.setPosition(GRIPPER_MIN);
                isGripperOpen = false;
            }
            else {
                gripper.setPosition(GRIPPER_MAX);
                isGripperOpen = true;
            }
        }
        wasAPressed = gamepad1.a;

        // pressing "B" updates the gripper to open or closed positions
        if (gamepad1.b && !wasBPressed) {
            if (isElbowStraight) {
                elbow.setPosition(ELBOW_MIN);
                isElbowStraight = false;
            }
            else {
                elbow.setPosition(ELBOW_MAX);
                isElbowStraight = true;
            }
        }
        wasBPressed = gamepad1.b;

        if (gamepad1.dpad_up){
            shoulder.changePositionBy(rotateDelta);
            sleep(sleepTime);
        }
        if (gamepad1.dpad_down){
            shoulder.changePositionBy(-rotateDelta);
            sleep(sleepTime);
        }

        if (gamepad1.left_bumper){
            sleepTime = 25;
            rotateDelta = 0.0025; //:3
            DRIVE_SPEED = 0.20;
        } else if (gamepad1.left_trigger_pressed) {
            sleepTime = 5;
            rotateDelta = 0.01;
            DRIVE_SPEED = 0.90;
        } else {
            sleepTime = 10;
            rotateDelta = 0.005;
            DRIVE_SPEED = 0.5;
        }

        shoulder.update();
        elbow.update();
        gripper.update();
    }

    // =====================================
    // MANUAL DRIVING
    // =====================================

    public void stickDriving() {

        double drive = -gamepad1.left_stick_y * DRIVE_SPEED;
        double strafe = -gamepad1.left_stick_x * DRIVE_SPEED;
        double turn = gamepad1.right_stick_x * DRIVE_SPEED;

        telemetry.addData("drive", drive);
        telemetry.addData("strafe", strafe);
        telemetry.addData("turn", turn);

        robot.startMove(drive, strafe, turn);
    }
}
