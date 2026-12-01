
package edu.elon.robotics.teleop;

import com.bylazar.configurables.annotations.Configurable;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.util.ElapsedTime;
import com.qualcomm.hardware.dfrobot.HuskyLens;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;

import edu.elon.robotics.JoseTools.DrivingInstruction;
import edu.elon.robotics.hardware.ControlledServo;
import edu.elon.robotics.hardware.KiwiBot;
@Configurable
@TeleOp(name = "Drive WITH ARM WHY", group = "TeleOp")
public class WithArmExtraWHY extends LinearOpMode {
//public class WithArmExtraWHY extends DrivingInstruction {
    private KiwiBot robot;

    // Servo controllers
    ControlledServo shoulder, elbow, gripper;

    // =====================================
    // COLOR SETTINGS
    // =====================================

    public final int RED_ID = 1;
    public final int BLUE_ID = 2;




    public String detectedColor = "UNKNOWN";
    public int detectedID = 0;


    // Turn toward each box
    // Red turns left. Blue does not turn.
    public static double RED_TURN = -87;

    // Forward distances in centimeters
    public static double RED_DISTANCE = 15;
    public static double BLUE_DISTANCE = 40;

    // Sideways distances in centimeters
    public static double RED_SIDE_DISTANCE = 0;

    // Negative means right based on the current drive mapping.
    // Test this direction at low speed before a full run.
    public static double BLUE_SIDE_DISTANCE = -52;
    public static double BLUE_FORWARD_DISTANCE = -5;

    // Movement speeds
    public static double AUTO_DRIVE_SPEED = 0.3;

    public static double FAST_AUTO = 0.6;
    public static double AUTO_TURN_SPEED = 0.5;

    // Red box arm positions
    // Red box is higher
    public static double RED_SHOULDER_DROP = 0.8;
    public static double RED_ELBOW_DROP = 0.2;

    // Blue box arm positions
    // Blue box is lower
    public static double BLUE_SHOULDER_DROP = 0.5;
    public static double BLUE_ELBOW_DROP = 0.6;

    // Prevent manual control during delivery
    public boolean delivering = false;

    public boolean wasRightBumperPressed = false;

    // =====================================
    // MANUAL ARM SETTINGS
    // =====================================

    private boolean wasAPressed = false;
    private boolean wasBPressed = false;
    private boolean wasXPressed = false;
    private boolean wasYPressed = false;

    private enum ArmMovement {
        PAUSED,
        MOVE_UP_THEN_DROP,
        MOVE_DOWN_FOR_PICKUP,
        GRAB,
        OPEN,

        GO_UP,

        ERECT
    }

    public ArmMovement armMovement = ArmMovement.PAUSED;

    public ElapsedTime armTimer = new ElapsedTime();

    public static double SHOULDER_UP = 0.87;
    public static double SHOULDER_DOWN = .5;
    public static double ELBOW_UP = 0.2;
    public static double ELBOW_DOWN = 0.6;
    public static double GRIPPER_OPEN = 0.7;
    public static double GRIPPER_CLOSED = 0.4;

    public final long UP_MOVE_TIME = 2000;

    // Driving speed
    public static final double DRIVE_SPEED = 0.5;


    // INITIALIZE ROBOT


    @Override
    public void runOpMode() throws InterruptedException {

        robot = new KiwiBot(hardwareMap, false);

        // Set HuskyLens to Color Recognition
        robot.huskyLens.selectAlgorithm(
                HuskyLens.Algorithm.COLOR_RECOGNITION);

        // Initialize servos
        shoulder = new ControlledServo(
                robot.servoShoulder, "shoulder", SHOULDER_DOWN, SHOULDER_DOWN, SHOULDER_UP);

        elbow = new ControlledServo(
                robot.servoElbow, "elbow", ELBOW_DOWN, ELBOW_DOWN, ELBOW_UP);

        gripper = new ControlledServo(robot.servoGripper, "gripper", GRIPPER_OPEN, GRIPPER_CLOSED, GRIPPER_OPEN);

        shoulder.update();
        elbow.update();
        gripper.update();

        sleep(2000);

        gripper.setPosition(GRIPPER_CLOSED);
        gripper.update();

        telemetry.addData("Status", "Robot is ready!");
        telemetry.update();

        waitForStart();



        while (opModeIsActive()) {

            // Check the block color
            recognizeColor();

            // Right bumper starts automatic delivery
            if (gamepad1.right_bumper
                    && !wasRightBumperPressed
                    && !delivering) {

                if (detectedID == RED_ID || detectedID == BLUE_ID) {

                    delivering = true;

                    // Stop manual driving
                    robot.stopMove();

                    // Automatically deliver the block
                    deliverBlock();

                    // Stop delivery mode
                    delivering = false;

                    // Prevent held buttons from triggering
                    // manual actions immediately after delivery
                    wasAPressed = gamepad1.a;
                    wasBPressed = gamepad1.b;
                    wasXPressed = gamepad1.x;
                    wasYPressed = gamepad1.y;

                } else {

                    telemetry.addData(
                            "Delivery", "No color detected!");
                }
            }

            wasRightBumperPressed = gamepad1.right_bumper;

            // Manual controls only when not delivering
            if (!delivering && opModeIsActive()) {

                stickDriving();
                controlArm();
            }

            telemetry.update();
        }

        robot.stopMove();
    }



    public void controlArm() {

        if (gamepad1.a && !wasAPressed) {
            armMovement = ArmMovement.MOVE_DOWN_FOR_PICKUP;
        }
        wasAPressed = gamepad1.a;

        if (gamepad1.b && !wasBPressed) {
            armMovement = ArmMovement.MOVE_UP_THEN_DROP;
            armTimer.reset();
        }
        wasBPressed = gamepad1.b;

        if (gamepad1.x && !wasXPressed) {
            armMovement = ArmMovement.GRAB;
        }

        // added in
        if (gamepad1.dpad_up){
            armMovement = ArmMovement.GO_UP;
        }

        if (gamepad1.left_bumper){
            armMovement = ArmMovement.ERECT;
        }

        wasXPressed = gamepad1.x;

        if (gamepad1.y && !wasYPressed) {
            armMovement = ArmMovement.OPEN;
        }
        wasYPressed = gamepad1.y;

        switch (armMovement) {

            case MOVE_DOWN_FOR_PICKUP:

                shoulder.setPosition(SHOULDER_DOWN);
                elbow.setPosition(ELBOW_UP);
                gripper.setPosition(GRIPPER_OPEN);


                break;

            case MOVE_UP_THEN_DROP:

                shoulder.setPosition(SHOULDER_UP);
                elbow.setPosition(ELBOW_DOWN);

                break;

            case GRAB:
                gripper.setPosition(GRIPPER_CLOSED);
                break;

            // GL changing this nerd
            case GO_UP:

                shoulder.setPosition(SHOULDER_DOWN + 0.03);
                break;

            case ERECT:

                shoulder.setPosition(SHOULDER_UP);
                elbow.setPosition(ELBOW_UP);
                break;


            case OPEN:
                gripper.setPosition(GRIPPER_OPEN);
                break;
        }

        armMovement = ArmMovement.PAUSED;
        shoulder.update();
        elbow.update();
        gripper.update();
    }


    // COLOR RECOGNITION

    public void recognizeColor() {

        detectedColor = "UNKNOWN";
        detectedID = 0;

        for (HuskyLens.Block block : robot.huskyLens.blocks()) {

            if (block.id == RED_ID) {

                detectedColor = "RED";
                detectedID = RED_ID;
                break;

            } else if (block.id == BLUE_ID) {

                detectedColor = "BLUE";
                detectedID = BLUE_ID;
                break;
            }
        }

        telemetry.addData("Detected Color", detectedColor);
        telemetry.addData("Color ID", detectedID);
    }


    // AUTOMATIC DELIVERY


    private void deliverBlock() {

        double turn;
        double forward;
        double side;
        boolean rotateBack = false;

        telemetry.addData("Delivery", "Starting...");
        telemetry.update();

        // Make sure a valid color was detected
        if (detectedID != RED_ID && detectedID != BLUE_ID) {
            return;
        }

//        if (detectedID == RED_ID) {
//            shoulder.setPosition(.3);
//            elbow.setPosition(.75);
//        }
//        else {
//            shoulder.setPosition(.15);
//            elbow.setPosition(.75);
//        }

        shoulder.setPosition(SHOULDER_UP);
        elbow.setPosition(ELBOW_UP);

        shoulder.update();
        elbow.update();

        // Give the arm time to raise
        sleep(500);

        // RED BLOCK


        if (detectedID == RED_ID) {

            telemetry.addData("Delivery", "Red box");
            telemetry.update();

            turn = RED_TURN;
            forward = RED_DISTANCE;
            side = RED_SIDE_DISTANCE;

            // Turn left toward red box
            turnIMU(turn, AUTO_TURN_SPEED);

            // Drive toward red box
            driveDistance(forward, side, FAST_AUTO);

            // Lower arm for higher red box
            shoulder.setPosition(RED_SHOULDER_DROP);
            elbow.setPosition(RED_ELBOW_DROP);
            rotateBack = true;

        }


        // BLUE BLOCK


        else {

            telemetry.addData("Delivery", "Blue box");
            telemetry.update();

            // Do not turn for blue box
            turn = 0;
            forward = 0;
            side = BLUE_SIDE_DISTANCE;

            // Drive right toward blue box
            driveDistance(BLUE_FORWARD_DISTANCE, side, FAST_AUTO);

            // Lower arm for lower blue box
            shoulder.setPosition(BLUE_SHOULDER_DROP);
            elbow.setPosition(BLUE_ELBOW_DROP);
        }


        // DROP THE BLOCK

        shoulder.update();
        elbow.update();

        // Give arm time to reach drop position
        sleep(250);

        // Open gripper to release block
        gripper.setPosition(GRIPPER_OPEN);
        gripper.update();

        sleep(500);

        // =================================
        // RAISE ARM AFTER DROPPING
        // =================================

        shoulder.setPosition(SHOULDER_UP);
        elbow.setPosition(ELBOW_UP);

        shoulder.update();
        elbow.update();

        sleep(500);

        // =================================
        // RETURN TO STARTING POSITION
        // =================================

//        driveDistance(-forward, -side, FAST_AUTO);
//
//        // Only turn back if the robot originally turned
//        if (turn != 0) {
//            turnIMU(-turn, AUTO_TURN_SPEED);
//        }
//
//        telemetry.addData("Delivery", "Finished!");
//        telemetry.update();
//        if (detectedID == RED_ID){
//            driveDistance(-5, 0, FAST_AUTO);
//            turnIMU(40, AUTO_TURN_SPEED);
//        }

        // rotate back to normal if red
        if (rotateBack){
            // Turn left toward red box
            turnIMU(-turn, AUTO_TURN_SPEED);
            rotateBack = false;
        }
    }

    // =====================================
    // DRIVE DISTANCE USING ENCODERS
    // =====================================

    private void driveDistance(double cmForward,
                               double cmSide,
                               double maxPower) {

        double distance = Math.sqrt(
                cmForward * cmForward + cmSide * cmSide);

        if (distance == 0) {
            robot.stopMove();
            return;
        }

        double leftTicks =
                cmForward * robot.LR_TICKS_PER_FWD_CM
                        + cmSide * robot.LR_TICKS_PER_SIDE_CM;

        double rightTicks =
                -cmForward * robot.LR_TICKS_PER_FWD_CM
                        + cmSide * robot.LR_TICKS_PER_SIDE_CM;

        double auxTicks =
                cmSide * robot.AUX_TICKS_PER_SIDE_CM;

        double ticks = Math.max(
                Math.abs(leftTicks),
                Math.max(Math.abs(rightTicks), Math.abs(auxTicks)));

        double drivePower = maxPower * cmForward / distance;
        double strafePower = maxPower * cmSide / distance;

        robot.resetDriveEncoders();

        robot.startMove(drivePower, strafePower, 0);

        while (opModeIsActive()
                && ((Math.abs(auxTicks) == ticks
                && Math.abs(robot.motorAux.getCurrentPosition()) < ticks)
                || (Math.abs(leftTicks) == ticks
                && Math.abs(robot.motorLeft.getCurrentPosition()) < ticks)
                || (Math.abs(rightTicks) == ticks
                && Math.abs(robot.motorRight.getCurrentPosition()) < ticks))) {

            idle();
        }

        robot.stopMove();
    }

    // =====================================
    // TURN USING IMU
    // =====================================

    private void turnIMU(double degrees, double power) {

        robot.imu.resetYaw();

        double previousHeading = 0;
        double totalTurned = 0;

        double direction = Math.signum(degrees);
        double target = Math.abs(degrees) - 1.5;
        double fullPower = Math.abs(power);

        robot.startMove(0, 0, direction * fullPower);

        while (opModeIsActive() && Math.abs(totalTurned) < target) {

            double heading = robot.imu
                    .getRobotYawPitchRollAngles()
                    .getYaw(AngleUnit.DEGREES);

            double change = heading - previousHeading;

            if (change > 180) {
                change -= 360;
            } else if (change < -180) {
                change += 360;
            }

            totalTurned += change * direction;
            previousHeading = heading;

            double currentPower = fullPower;

            if (Math.abs(totalTurned) > target - 15) {
                currentPower = Math.min(fullPower, 0.20);
            }

            robot.startMove(
                    0, 0, direction * currentPower);

            idle();
        }

        robot.stopMove();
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
