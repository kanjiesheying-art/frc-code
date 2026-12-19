package frc.robot;

import edu.wpi.first.math.MathUtil;
import edu.wpi.first.wpilibj.DriverStation;
import edu.wpi.first.wpilibj.RobotBase;
import edu.wpi.first.wpilibj.smartdashboard.SendableChooser;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
import edu.wpi.first.wpilibj2.command.Command;
import edu.wpi.first.wpilibj2.command.Commands;
import edu.wpi.first.wpilibj2.command.button.CommandXboxController;
import edu.wpi.first.wpilibj2.command.button.Trigger;
import frc.robot.commands.DriveForTime;
import frc.robot.subsystems.tank.*;
import frc.robot.subsystems.roller.*;

/** 综合装配中心：连接手动驾驶、自动命令与滚轮机构。 */
public class RobotContainer {
    private final boolean hardwareLocked;
    private final CommandXboxController mainController =
            new CommandXboxController(RobotConstants.DRIVER_PORT);
    private TankSubsystem m_tankSubsystem;
    private RollerSubsystem leftIntake;
    private RollerSubsystem rightIntake;
    private RollerSubsystem shooter;
    private final SendableChooser<Command> chooser = new SendableChooser<>();

    public RobotContainer() {
        this(RobotBase.isReal(), RobotConstants.ALLOW_REAL_HARDWARE);
    }

    RobotContainer(boolean isReal, boolean allowRealHardware) {
        hardwareLocked = isReal && !allowRealHardware;
        SmartDashboard.putBoolean("Robot/HardwareLocked", hardwareLocked);
        if (hardwareLocked) {
            // 保持程序在线，但不创建电机、不绑定手柄、不运行自动命令。
            DriverStation.reportWarning(
                    "kitbot: ALLOW_REAL_HARDWARE=false. All motors locked. Check CAN IDs, "
                            + "directions and current limits before enabling hardware.", false);
            return;
        }
        configureSubsystems(isReal);
        configureBindings();
        configureAuto();
    }

    private void configureSubsystems(boolean isReal) {
        m_tankSubsystem = new TankSubsystem(isReal ? new TankIOReal() : new TankIOSim());
        leftIntake = new RollerSubsystem("IntakeLeft", isReal
                ? new RollerIOReal(RobotConstants.INTAKE_LEFT_ID) : new RollerIOSim());
        rightIntake = new RollerSubsystem("IntakeRight", isReal
                ? new RollerIOReal(RobotConstants.INTAKE_RIGHT_ID) : new RollerIOSim());
        shooter = new RollerSubsystem("Shooter", isReal
                ? new RollerIOReal(RobotConstants.SHOOTER_ID) : new RollerIOSim());
    }

    private void configureBindings() {
        Trigger controlsEnabled = new Trigger(DriverStation::isTeleopEnabled)
                .and(mainController::isConnected);
        Trigger drive = controlsEnabled.and(() -> forwardInput() != 0 || turnInput() != 0);
        Trigger shoot = controlsEnabled.and(mainController.a());
        // A 优先。松开 A 时若仍按住 RB，自动恢复吸取。
        Trigger intake = controlsEnabled.and(mainController.rightBumper()).and(shoot.negate());

        drive.whileTrue(joystickDrive());
        intake.whileTrue(intakeCommand());
        shoot.whileTrue(shootCommand());
    }

    private double forwardInput() {
        return MathUtil.applyDeadband(-mainController.getLeftY(), RobotConstants.DEADBAND);
    }

    private double turnInput() {
        return MathUtil.applyDeadband(mainController.getRightX(), RobotConstants.DEADBAND);
    }

    private Command joystickDrive() {
        return m_tankSubsystem.runEnd(
                () -> m_tankSubsystem.setArcadeOutput(forwardInput(), turnInput()),
                m_tankSubsystem::stop
        ).withName("Joystick Drive");
    }

    private Command intakeCommand() {
        return Commands.parallel(
                leftIntake.runAt(RobotConstants.INTAKE_LEFT_OUTPUT),
                rightIntake.runAt(-RobotConstants.INTAKE_RIGHT_OUTPUT)
        ).withName("Intake");
    }

    private Command shootCommand() {
        return Commands.parallel(
                leftIntake.runAt(RobotConstants.INTAKE_LEFT_OUTPUT),
                rightIntake.runAt(RobotConstants.INTAKE_RIGHT_OUTPUT),
                shooter.runAt(RobotConstants.SHOOTER_OUTPUT)
        ).withName("Shoot");
    }

    private void configureAuto() {
        chooser.setDefaultOption("0 Stop", Commands.none());
        chooser.addOption("1 Drive forward for time",
                new DriveForTime(m_tankSubsystem, RobotConstants.AUTO_OUTPUT, RobotConstants.AUTO_SECONDS));
        chooser.addOption("2 Left only", m_tankSubsystem.runEnd(
                () -> m_tankSubsystem.setOutputs(RobotConstants.TankConstants.SINGLE_TEST_OUTPUT, 0),
                m_tankSubsystem::stop).withTimeout(RobotConstants.TankConstants.TEST_SECONDS));
        chooser.addOption("3 Right only", m_tankSubsystem.runEnd(
                () -> m_tankSubsystem.setOutputs(0, RobotConstants.TankConstants.SINGLE_TEST_OUTPUT),
                m_tankSubsystem::stop).withTimeout(RobotConstants.TankConstants.TEST_SECONDS));
        SmartDashboard.putData("AutoChooser", chooser);
    }
    public Command getAutonomousCommand() {
        return hardwareLocked ? null : chooser.getSelected();
    }

    public void stopAll() {
        if (hardwareLocked) return;
        m_tankSubsystem.stop();
        leftIntake.stop();
        rightIntake.stop();
        shooter.stop();
    }
}
