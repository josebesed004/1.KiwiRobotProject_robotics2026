package edu.elon.robotics.teleop;

/**
 * Manually drive the robot using the game controller.
 *
 * @author J. Hollingsworth
 */

/*
 * Notice there is one main loop (in runOpMode) that loops until the user
 * presses stop. More than likely that should be the only loop in this
 * program. You should also avoid sleeps anywhere in the main
 * loop. Sleeps and other loops will slow down how fast the main loop is
 * able to iterate making the robot less responsive. In other words, while
 * your program is waiting in a sleep, the user may want to drive the robot
 * and will not be able to until the sleep is finished.
 *
 * Notice how this code uses an ElapsedTime timer to figure out that a
 * certain amount of time has passed (instead of using a sleep).
 *
 * Notice the use of a Finite State Machine (FSM) to automate the arm
 * movements (the enum lists the possible states, you can add more or
 * change what they do).
 *
 * Notice the use of the wasPressed boolean variables to treat each
 * button press as a single button press. Without that variable the
 * main loop may be fast enough to register a single button press from
 * the user as multiple presses. This logic says that the user must
 * release the button before the next press of that button is read.
 * The other option is to hold the button until something should stop.
 * Both options for reading user button presses are useful.
 */

import com.bylazar.configurables.annotations.Configurable;
import com.qualcomm.hardware.dfrobot.HuskyLens;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.util.ElapsedTime;
import com.qualcomm.robotcore.util.Range;

import edu.elon.robotics.JoseTools.DrivingInstruction;
import edu.elon.robotics.autonomous.AutoCommon;
import edu.elon.robotics.hardware.ControlledServo;
import edu.elon.robotics.hardware.KiwiBot;

@Configurable
@TeleOp(name = "Drive Robot with Arm", group = "TeleOp")
public class DriveWithArm extends DrivingInstruction {

    // declare a variable that will represent the robot hardware (i.e., the robot)

    // helper classes for controlling servos
    ControlledServo shoulder, elbow, gripper;

    public static String blue_height = "low";
    public static String red_height = "high";

    public static double red_distance = 14;

    public static double blue_distance = 18;

    public static double red_heading = 90;

    public static double blue_heading = -30.0;

    public static int RED_ID = 1;
    public static int BLUE_ID = 2;

    public static String Color = "";

    public static boolean IsRedOnRight = true;

    public static double MoveSpeed = 0.0;


    @Override
    public void runOpMode() throws InterruptedException {

        // instantiate the robot (pass the hardware configuration)
        robot = new KiwiBot(hardwareMap, false);

        // wrap our servos within a ControlledServo
        shoulder = new ControlledServo(robot.servoShoulder, "shoulder", 0.5, 0.14, 0.85);
        elbow    = new ControlledServo(robot.servoElbow, "elbow", 0.5, 0.0, 1.0);
        gripper  = new ControlledServo(robot.servoGripper, "gripper", GRIPPER_OPEN, 0.35, 0.75);

        // move servos to their initial positions
        shoulder.update();
        elbow.update();
        gripper.update();

        // pause to allow the loading of a cube (this sleep is ok, not in main loop)
        sleep(2000);
        gripper.setPosition(GRIPPER_CLOSED);
        gripper.update();

        telemetry.addData("status", "robot is ready!");
        telemetry.update();

        robot.huskyLens.selectAlgorithm(HuskyLens.Algorithm.COLOR_RECOGNITION);

        // block and wait until start is pressed
        waitForStart();

        // this is the main loop of the teleop
        while (opModeIsActive()){
            stickDriving();
            controlArm();

            telemetry.addData("Detected Color", Color);
            telemetry.update();
        }
    }


    private boolean wasAPressed = false;
    private boolean wasBPressed = false;
    private boolean wasXPressed = false;
    private boolean wasYPressed = false;

    private enum ArmMovement {PAUSED, DELIVER_POSITION, PICK_UP_POSITION, GRAB, OPEN, DELIVER_BLOCK}
    private ArmMovement armMovement = ArmMovement.PAUSED;
    private ElapsedTime armTimer = new ElapsedTime();

    private final double SHOULDER_UP = 0.85;
    private final double SHOULDER_DOWN = 0.5;
    private final double ELBOW_UP = 0.5;
    private final double ELBOW_DOWN = 0.5;
    private final double GRIPPER_OPEN = 0.8;
    private final double GRIPPER_CLOSED = 0.45;

    private static Double left_box = 0.0;

    private static Double right_box = 0.0;

    private final long UP_MOVE_TIME = 2000;  // 2 seconds

    public double CalculateArmAngle(){
        double ShoulderPosition = robot.servoShoulder.getPosition();
        double slope = 90/(0.87-0.5);
        double Theta = (ShoulderPosition - SHOULDER_DOWN) * slope;
        return Theta;

    }

    public double CalculateArmHeight(){
        double ArmAngle = CalculateArmAngle();

        double ArmHeight = 18.5 + 14 * Math.sin(ArmAngle);
        return ArmHeight;
    }

    public double CaclulateRequiredArmPos(double BoxHeight){
        double ReqHeight = BoxHeight + 5;
        double ReqArmHeight = ReqHeight - 18.5;

        // Clip ratio between -1.0 and 1.0 so Math.asin never receives > 1.0 (which returned NaN!)
        double ratio = Range.clip(ReqArmHeight / 14.0, -1.0, 1.0);
        double ReqAngleRad = Math.asin(ratio);
        double ReqAngle = Math.toDegrees(ReqAngleRad);

        double slope = 90.0 / (SHOULDER_UP - SHOULDER_DOWN);

        double ReqShoulderPos = (ReqAngle / slope) + SHOULDER_DOWN;
        return Range.clip(ReqShoulderPos, SHOULDER_DOWN, SHOULDER_UP);
    }

    public void LeftAutonomous() {
        String height = IsRedOnRight ? blue_height : red_height;
        double distance = IsRedOnRight ? blue_distance : red_distance;
        double heading = IsRedOnRight ? blue_heading : red_heading;

        if ("high".equalsIgnoreCase(height)) {
            shoulder.setPosition(SHOULDER_UP);
        } else {
            shoulder.setPosition(SHOULDER_DOWN);
        }
        elbow.setPosition(ELBOW_UP);
        shoulder.update();
        elbow.update();
        sleep(1000);

        driveHeading(-distance, heading, 0.3);

        turnIMU(-90, 0.3);
        sleep(300);

        gripper.setPosition(GRIPPER_OPEN);
        gripper.update();
        sleep(500);

        shoulder.setPosition(SHOULDER_DOWN);
        elbow.setPosition(ELBOW_DOWN);
        shoulder.update();
        elbow.update();
        sleep(500);

        turnIMU(90, 0.3);

        driveHeading(distance, heading, 0.3);
    }

    public void RightAutonomous() {
        String height = IsRedOnRight ? red_height : blue_height;
        double distance = IsRedOnRight ? red_distance : blue_distance;
        double heading = IsRedOnRight ? red_heading : blue_heading;

        if ("high".equalsIgnoreCase(height)) {
            shoulder.setPosition(SHOULDER_UP);
        } else {
            shoulder.setPosition(SHOULDER_DOWN);
        }
        elbow.setPosition(ELBOW_UP);
        shoulder.update();
        elbow.update();
        sleep(1000);

        driveHeading(distance, heading, 0.3);

        turnIMU(90, 0.3);
        sleep(300);

        gripper.setPosition(GRIPPER_OPEN);
        gripper.update();
        sleep(500);

        shoulder.setPosition(SHOULDER_DOWN);
        elbow.setPosition(ELBOW_DOWN);
        shoulder.update();
        elbow.update();
        sleep(500);

        turnIMU(-90, 0.3);

        driveHeading(-distance, heading, 0.3);
    }

    public void controlArm() {
        // what is the player asking us to do?
        if (gamepad1.a && !wasAPressed) {
            armMovement = ArmMovement.PICK_UP_POSITION;
        }
        wasAPressed = gamepad1.a;

        if (gamepad1.b && !wasBPressed) {
            armMovement = ArmMovement.DELIVER_POSITION;
            armTimer.reset();
        }
        wasBPressed = gamepad1.b;

        if (gamepad1.x && !wasXPressed) {
            armMovement = ArmMovement.GRAB;
        }
        wasXPressed = gamepad1.x;

        if (gamepad1.y && !wasYPressed) {
            armMovement = ArmMovement.OPEN;
        }
        wasYPressed = gamepad1.y;

        if (gamepad1.right_bumper && gamepad1.left_bumper) {
            armMovement = ArmMovement.DELIVER_BLOCK;
        }

        // perform the requested action (FSM)
        switch (armMovement) {
            case PICK_UP_POSITION:
                shoulder.setPosition(SHOULDER_DOWN);
                elbow.setPosition(ELBOW_DOWN);
                break;
            case DELIVER_POSITION:
                shoulder.setPosition(SHOULDER_UP);
                elbow.setPosition(ELBOW_UP);
                break;

            case GRAB:
                gripper.setPosition(GRIPPER_CLOSED);
                break;
            case OPEN:
                gripper.setPosition(GRIPPER_OPEN);
                break;
            case DELIVER_BLOCK:

                shoulder.setPosition(SHOULDER_DOWN);
                elbow.setPosition(ELBOW_DOWN);

                shoulder.update();
                elbow.update();

                sleep(400);

                colorDetection();

                if(Color.equals("RED")){
                    if (IsRedOnRight) RightAutonomous();
                    else  LeftAutonomous();
                }

                else if (Color.equals("BLUE")){
                    if (IsRedOnRight) LeftAutonomous();
                    else RightAutonomous();
                }
                break;

        }
        armMovement = ArmMovement.PAUSED;

        // update all of the servo positions
        shoulder.update();
        elbow.update();
        gripper.update();
    }

    /*
     * This is used to adjust the driving speed of the robot.
     * 1.0 is full speed.
     */
    private final double DRIVE_SPEED = 0.35;

    public void stickDriving() {
        /*
         * Read the gamepad joysticks and use that information
         * to drive the robot.
         */
        double drive  = -gamepad1.left_stick_y * DRIVE_SPEED;
        double strafe = -gamepad1.left_stick_x * DRIVE_SPEED;
        double turn   = gamepad1.right_stick_x * DRIVE_SPEED;

        /*
         * Telemetry shows up at the bottom of the
         * drive station. It's a good way to help
         * you debug your code.
         */
        telemetry.addData("drive", drive);
        telemetry.addData("strafe", strafe);
        telemetry.addData("turn", turn);

        // call startMove to move the robot
        robot.startMove(drive, strafe, turn);
    }

    private void colorDetection(){

        robot.huskyLens.blocks();

        Color = "UNKNOWN";

        for (HuskyLens.Block block : robot.huskyLens.blocks()) {
            if (block.id == RED_ID) {
                Color = "RED";
                break;
            }
            // Repeat test for a blue block
            else if (block.id == BLUE_ID) {
                Color = "BLUE";
                break;
            }

        }
    }

}