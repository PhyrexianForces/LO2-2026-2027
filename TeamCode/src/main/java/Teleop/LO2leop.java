package Teleop;

import static java.lang.Thread.sleep;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;

//Limelight
import com.qualcomm.hardware.limelightvision.LLResult;
import com.qualcomm.hardware.limelightvision.Limelight3A;
import com.qualcomm.robotcore.hardware.DcMotorSimple;

//Aiming

import java.lang.Math;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@TeleOp
public class LO2leop extends OpMode{
  private DcMotorEx frontLeftWheel, frontRightWheel, backLeftWheel, backRightWheel, intakeMotor, outtakeMotor, wheelMotor, outtakeRotateMotor;
  private static final boolean useWebcam = true;
  Limelight3A limelight3A;
  double theAngle;
  boolean autoAiming  = false;
  
  @Override
  public void init() {
    frontLeftWheel = hardwareMap.get(DcMotorEx.class, "flw");
    frontRightWheel = hardwareMap.get(DcMotorEx.class, "frw");
    backLeftWheel = hardwareMap.get(DcMotorEx.class, "blw");
    backRightWheel = hardwareMap.get(DcMotorEx.class, "brw");
    intakeMotor = hardwareMap.get(DcMotorEx.class, "im");
    outtakeMotor = hardwareMap.get(DcMotorEx.class, "om");
    wheelMotor = hardwareMap.get(DcMotorEx.class, "wm");
    outtakeRotateMotor = hardwareMap.get(DcMotorEx.class, "orm");

    //Determines motor direction
    frontLeftWheel.setDirection(DcMotorEx.Direction.REVERSE);
    backLeftWheel.setDirection(DcMotorEx.Direction.REVERSE);
    frontRightWheel.setDirection(DcMotorEx.Direction.FORWARD);
    backRightWheel.setDirection(DcMotorEx.Direction.FORWARD);
    intakeMotor.setDirection(DcMotorEx.Direction.FORWARD);
    outtakeMotor.setDirection(DcMotorEx.Direction.FORWARD);
    wheelMotor.setDirection(DcMotorSimple.Direction.FORWARD);
    outtakeRotateMotor.setDirection(DcMotorSimple.Direction.FORWARD);

    //Encodes for motors
    frontLeftWheel.setMode(DcMotorEx.RunMode.RUN_USING_ENCODER);
    frontRightWheel.setMode(DcMotorEx.RunMode.RUN_USING_ENCODER);
    backLeftWheel.setMode(DcMotorEx.RunMode.RUN_USING_ENCODER);
    backRightWheel.setMode(DcMotorEx.RunMode.RUN_USING_ENCODER);
    intakeMotor.setMode(DcMotorEx.RunMode.RUN_USING_ENCODER);
    outtakeMotor.setMode(DcMotorEx.RunMode.RUN_USING_ENCODER);
    wheelMotor.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
    outtakeRotateMotor.setMode(DcMotor.RunMode.RUN_USING_ENCODER);

    limelight3A = hardwareMap.get(Limelight3A.class, "limelight");

  }

  //Triggers on robot startup
  public void start() {
    limelight3A.pipelineSwitch(2);
    limelight3A.start();
  }

  public double getMotorPosition(double speed, int motor) {
    switch (motor) {
      case 0:
        return intakeMotor.getCurrentPosition() / intakeMotor.getMotorType().getTicksPerRev();
      case 1:
        return outtakeMotor.getCurrentPosition() / outtakeMotor.getMotorType().getTicksPerRev();
      case 2:
        return wheelMotor.getCurrentPosition() / wheelMotor.getMotorType().getTicksPerRev();
      case 3:
        return outtakeRotateMotor.getCurrentPosition() / outtakeRotateMotor.getMotorType().getTicksPerRev();
    }
    return 0;
  }

  static double distanceToTarget(double targetY) {
    double LMAD; //Amount of degrees limelight is from being perfectly straight
    double limelightHeight = 10; //10 is a placeholder
    double targetHeight;

    LMAD = 10;
    targetHeight = 1.4478;

    return (targetHeight - limelightHeight) / Math.tan(targetY + LMAD);
  }

  double calculateShotVelocity(double distanceToTarget) {
    //Defining the variables for the equation
    double g = -9.8;
    double y = 1.4478; //meters

    List<Double> possibleVelocities = new ArrayList<>();
    List<Double> possibleAngles = new ArrayList<>();

    for (double angle = 0; angle <= 15.5; angle += 0.5) {

      double possibility = (Math.sqrt((g * Math.pow(distanceToTarget, 2)) / (2 * Math.pow((Math.cos(angle)), 2) * (y - distanceToTarget * Math.tan(angle)))));

      if (possibility < 29.84513) {
        possibleVelocities.add(possibility);
        possibleAngles.add(angle);
      }
    }

    theAngle = possibleAngles.get(Collections.min(possibleVelocities).intValue());
    return Collections.min(possibleVelocities);
  }

  public void driveOmni(double y, double rx, double x) {
    final double MTPS = 4661; //Max ticks per second
    //Finds the greatest, positive, not float value among x, y, and rx
    double maxValue = Math.max(Math.abs(x) + Math.abs(y) + Math.abs(rx), 1);

    //Math stuff
    double flwPower = (y + x + rx) / maxValue;
    double blwPower = (y - x + rx) / maxValue;
    double frwPower = (y - x - rx) / maxValue;
    double brwPower = (y + x - rx) / maxValue;

    frontLeftWheel.setVelocity(flwPower * MTPS);
    frontRightWheel.setVelocity(frwPower * MTPS);
    backLeftWheel.setVelocity(blwPower * MTPS);
    backRightWheel.setVelocity(brwPower * MTPS);
  }

  @Override
  public void loop() {
    double targetX = 0;
    double targetY = 0;
    double targetA = 0;
    double velocity = 0;

     LLResult llResult = limelight3A.getLatestResult();
     if (llResult != null && llResult.isValid()) {
       targetX = llResult.getTx();
       targetY = llResult.getTy();
       targetA = llResult.getTa();

       velocity = calculateShotVelocity(distanceToTarget(targetY));

       //Turns m/s into RPM
       velocity = (velocity * 60) / (Math.PI * 0.95);
     }

    //Determines the inputs of the gamepad
    double y = -gamepad1.left_stick_y;
    double x = gamepad1.left_stick_x;
    double rx = gamepad1.right_stick_x;

    if (gamepad2.a || gamepad2.y || gamepad2.b) {
      if (autoAiming) {
          outtakeMotor.setVelocity(velocity);
      } else {
        if (gamepad2.a) {
          //1.76 m/s
          outtakeMotor.setVelocity(1100);
        } else if (gamepad2.b) {
          //2 m/s
          outtakeMotor.setVelocity(1300);
        }
      }
    } else {
      outtakeMotor.setPower(0);
    }
    if (gamepad1.right_bumper) {
      intakeMotor.setPower(1);
    } else {
      intakeMotor.setPower(0);
    }
    if (gamepad1.left_bumper) {
      wheelMotor.setPower(1);
    } else if (gamepad1.x){
      wheelMotor.setPower(-1);
    } else {
      wheelMotor.setPower(0);
    }
    if (gamepad2.dpad_left) {
      outtakeRotateMotor.setPower(1);
    } else if (gamepad2.dpad_right) {
      outtakeRotateMotor.setPower(-1);
    } else {
      outtakeRotateMotor.setPower(0);
    }
    if (targetX < 0) {
      outtakeRotateMotor.setPower(1);
    }
    else if (targetX > 0) {
      outtakeRotateMotor.setPower(-1);
    } else {
      outtakeRotateMotor.setPower(0);
    }
    driveOmni(y, rx, x);
    telemetry.addLine("AutoAiming is: " + autoAiming);
   }
}
