// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package frc.robot;

//import edu.wpi.first.math.VecBuilder;
//import edu.wpi.first.math.controller.LTVUnicycleController;
import edu.wpi.first.math.filter.SlewRateLimiter;
import edu.wpi.first.math.geometry.Pose2d;
//import edu.wpi.first.math.geometry.Rotation2d;
/* 
import edu.wpi.first.math.kinematics.ChassisSpeeds;
import edu.wpi.first.math.trajectory.Trajectory;
import edu.wpi.first.math.trajectory.TrajectoryConfig;
import edu.wpi.first.math.trajectory.TrajectoryGenerator;
*/
import edu.wpi.first.wpilibj.TimedRobot;
import edu.wpi.first.wpilibj.Timer;
import edu.wpi.first.wpilibj.XboxController;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
//import java.util.List;

public class Robot extends TimedRobot {
  private final double HALF = 0.5;
  private final XboxController m_controller = new XboxController(0);

  // Slew rate limiters to make joystick inputs more gentle; 1/3 sec from 0
  // to 1.
  private final SlewRateLimiter m_speedLimiter = new SlewRateLimiter(3);
  private final SlewRateLimiter m_rotLimiter = new SlewRateLimiter(3);

  private final Drivetrain m_drive = new Drivetrain();
  //private final LTVUnicycleController m_feedback = new LTVUnicycleController(VecBuilder.fill(0.0625, 0.125, 2.0), VecBuilder.fill(1.0, 2.0), 0.02, 9);
  private final Timer m_timer = new Timer();
  //private final Trajectory m_trajectory;
  private Pose2d lastPose, currentPose = new Pose2d();
  private boolean isTurning = false;
  private int step = 0;

  /** Called once at the beginning of the robot program. */
  public Robot() {
      /*
      m_trajectory =
        TrajectoryGenerator.generateTrajectory(
            new Pose2d(2, 2, Rotation2d.kZero),
            List.of(),
            new Pose2d(2, 3, Rotation2d.kZero),
            new TrajectoryConfig(2, 2));
      */
  }

  /** Drive at max speed until the amount of seconds is up, then set speed to 0 / stop */
  private void driveMaxSpeedForSeconds(double seconds) {
    if (m_timer.hasElapsed(seconds))
    {
      m_drive.drive(0, 0);
    }
    else
    {
      m_drive.drive(Drivetrain.kMaxSpeed, 0);
    }
  }

  /** Drive forward for the specified amount of meters, then turn the specified amount of degrees
   * <p>
   * Can choose speed (m/s, max of 3 m/s) and rotational speed (deg/s, max of 180 deg/s)
   * <p>
   * Repeats as many times as specified in the steps argument
   */
  private void driveAndTurn(double meters, double degrees, double speed, double rotSpeed, int steps){
    SmartDashboard.putNumber("LastX", lastPose.getX());
    SmartDashboard.putNumber("LastY", lastPose.getY());
    SmartDashboard.putNumber("DiffX", currentPose.getX() - lastPose.getX());
    SmartDashboard.putNumber("DiffY", currentPose.getY() - lastPose.getY());
    
    double diffX = currentPose.getX() - lastPose.getX();
    double diffY = currentPose.getY() - lastPose.getY();
    double diffRot = currentPose.getRotation().minus(lastPose.getRotation()).getDegrees();
    double distanceTraveled = Math.sqrt(diffX * diffX + diffY * diffY);
    if (step < steps)
    {
      if (!isTurning)      
      {
        if (distanceTraveled < meters - 0.01) 
        {
          m_drive.drive(speed * ((meters - distanceTraveled) / meters), 0);
        }
        else if (distanceTraveled > meters + 0.01) 
        {
          m_drive.drive(-speed * ((meters - distanceTraveled) / meters), 0);
        }
        else
        {
          lastPose = m_drive.getPose();
          step++;
          isTurning = true;
        }
      }
      else
      {
        if (diffRot < degrees - 1)
        {
          m_drive.drive(0, rotSpeed * (Math.PI / 180) * ((degrees - diffRot) / degrees));
        }
        else if (diffRot > degrees + 1)
        {
          m_drive.drive(0, -rotSpeed * (Math.PI / 180) * ((degrees - diffRot) / degrees));
        }
        else
        {
          lastPose = m_drive.getPose();
          isTurning = false;
        }
      }
    }
    else
    {
      m_drive.drive(0, 0);
    }
}

  @Override
  public void robotPeriodic() {
    m_drive.periodic();
    currentPose = m_drive.getPose();
    SmartDashboard.putNumber("X", currentPose.getX());
    SmartDashboard.putNumber("Y", currentPose.getY());
  }

  @Override
  public void autonomousInit() {
    m_timer.restart();
    lastPose = m_drive.getPose();
    isTurning = false;
    step = 0;

  }

  @Override
  public void autonomousPeriodic() {
    /* Drives robot one meter, then turns ~90 degrees CCW
       Does it four times, follows a square path */
    driveAndTurn(1, 90, 1, 60, 4);
  }

  @Override
  public void teleopPeriodic() {
    // Get the x speed. We are inverting this because Xbox controllers return
    // negative values when we push forward.
    // When Button 4 is pressed (mapped to v), halve forward/backward inputs (w/s).
    double xSpeed, rot;
    if (m_controller.getRawButton(4))
    {
      xSpeed = -m_speedLimiter.calculate(HALF * m_controller.getLeftY()) * Drivetrain.kMaxSpeed;
      rot = -m_rotLimiter.calculate(HALF * m_controller.getRightX()) * Drivetrain.kMaxAngularSpeed;
    }
    else
    {
      xSpeed = -m_speedLimiter.calculate(m_controller.getLeftY()) * Drivetrain.kMaxSpeed;
      rot = -m_rotLimiter.calculate(m_controller.getRightX()) * Drivetrain.kMaxAngularSpeed;
    }
    // Get the rate of angular rotation. We are inverting this because we want a
    // positive value when we pull to the left (remember, CCW is positive in
    // mathematics). Xbox controllers return positive values when you pull to
    // the right by default.
    m_drive.drive(xSpeed, rot);
  }

  @Override
  public void disabledPeriodic() {
    //No driving during this period
    m_drive.drive(0, 0);
  }

  @Override
  public void simulationPeriodic() {
    m_drive.simulationPeriodic();
  }
}
