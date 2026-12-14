package frc.robot;
import edu.wpi.first.math.MathUtil;
import edu.wpi.first.wpilibj.DriverStation;
import edu.wpi.first.wpilibj.RobotBase;
import edu.wpi.first.wpilibj.smartdashboard.SendableChooser;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
import edu.wpi.first.wpilibj2.command.Command;
import edu.wpi.first.wpilibj2.command.Commands;
import edu.wpi.first.wpilibj2.command.button.CommandXboxController;
import frc.robot.commands.DriveForTime;
import frc.robot.subsystems.tank.*;
import frc.robot.subsystems.roller.*;

/** 综合装配中心：连接手动驾驶、自动命令与滚轮机构。 */
public class RobotContainer {
    private final CommandXboxController mainController =
            new CommandXboxController(RobotConstants.DRIVER_PORT);
    private TankSubsystem m_tankSubsystem;
    private RollerSubsystem intake;
    private RollerSubsystem shooter;
    private final SendableChooser<Command> chooser = new SendableChooser<>();

    public RobotContainer() {
        configureSubsystems();
        configureBindings();
        configureAuto();
    }
    private void configureSubsystems() {
        if (RobotBase.isReal() && !RobotConstants.ALLOW_REAL_HARDWARE) {
            throw new IllegalStateException("请先核对CAN、方向、限流，再由教师放行实车");
        }
        m_tankSubsystem = new TankSubsystem(
                RobotBase.isReal() ? new TankIOReal() : new TankIOSim());
        intake = new RollerSubsystem("Intake", RobotBase.isReal()
                ? new RollerIOReal(RobotConstants.INTAKE_ID) : new RollerIOSim());
        shooter = new RollerSubsystem("Shooter", RobotBase.isReal()
                ? new RollerIOReal(RobotConstants.SHOOTER_ID) : new RollerIOSim());
    }
    private void configureBindings() {
        // LB 同时启用底盘驾驶与吸取滚轮；A 控制发射滚轮。
        m_tankSubsystem.setDefaultCommand(m_tankSubsystem.runEnd(() -> {
            var pad = mainController.getHID();
            if (DriverStation.isTeleopEnabled() && pad.isConnected() && pad.getLeftBumperButton()) {
                double forward = MathUtil.applyDeadband(-mainController.getLeftY(), RobotConstants.DEADBAND);
                double turn = MathUtil.applyDeadband(mainController.getRightX(), RobotConstants.DEADBAND);
                m_tankSubsystem.setArcadeOutput(forward, turn);
            } else {
                m_tankSubsystem.stop();
            }
        }, m_tankSubsystem::stop));
        intake.setDefaultCommand(intake.runEnd(() -> {
            var pad = mainController.getHID();
            if (DriverStation.isTeleopEnabled() && pad.isConnected() && pad.getLeftBumperButton())
                intake.setOutput(RobotConstants.INTAKE_OUTPUT);
            else intake.stop();
        }, intake::stop));
        shooter.setDefaultCommand(shooter.runEnd(() -> {
            var pad = mainController.getHID();
            if (DriverStation.isTeleopEnabled() && pad.isConnected() && pad.getAButton())
                shooter.setOutput(RobotConstants.SHOOTER_OUTPUT);
            else shooter.stop();
        }, shooter::stop));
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
    public Command getAutonomousCommand() { return chooser.getSelected(); }
    public void stopAll() {
        m_tankSubsystem.stop();
        intake.stop();
        shooter.stop();
    }
}
