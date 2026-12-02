package frc.robot;
import edu.wpi.first.math.MathUtil;
import edu.wpi.first.wpilibj.DriverStation;
import edu.wpi.first.wpilibj.RobotBase;
import edu.wpi.first.wpilibj.smartdashboard.SendableChooser;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
import edu.wpi.first.wpilibj2.command.Command;
import edu.wpi.first.wpilibj2.command.Commands;
import edu.wpi.first.wpilibj2.command.button.CommandXboxController;
import frc.robot.subsystems.tank.*;
import static frc.robot.RobotConstants.TankConstants.*;

/** 沿用25 Tank：configureSubsystems创建机构，configureBindings连接手柄和命令。 */
public class RobotContainer {
    private final CommandXboxController mainController =
            new CommandXboxController(RobotConstants.DRIVER_PORT);
    private TankSubsystem m_tankSubsystem;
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
        // 相同TankSubsystem连接不同IO：桌面用模型，机器人用真实控制器。
        m_tankSubsystem = new TankSubsystem(
                RobotBase.isReal() ? new TankIOReal() : new TankIOSim());
    }
    private void configureBindings() {
        // 默认命令：底盘没被其他命令占用时重复执行。仅Teleop+连接+LB才响应。
        m_tankSubsystem.setDefaultCommand(m_tankSubsystem.runEnd(() -> {
            var pad = mainController.getHID();
            if (DriverStation.isTeleopEnabled() && pad.isConnected() && pad.getLeftBumperButton()) {
                // 左Y前推通常是负数，取反后前推得到正forward。
                double forward = MathUtil.applyDeadband(-mainController.getLeftY(), RobotConstants.DEADBAND);
                double turn = MathUtil.applyDeadband(mainController.getRightX(), RobotConstants.DEADBAND);
                m_tankSubsystem.setArcadeOutput(forward, turn);
            } else {
                m_tankSubsystem.stop(); // 松LB、断开或不是Teleop时输出归零
            }
        }, m_tankSubsystem::stop)); // 任务被打断时也停车
    }
    private void configureAuto() {
        chooser.setDefaultOption("0 Stop", Commands.none());
        // 选择只准备动作；进入Autonomous才取出并执行，结束由runEnd调用stop。
        chooser.addOption("1 Left only", m_tankSubsystem.runEnd(
                () -> m_tankSubsystem.setOutputs(SINGLE_TEST_OUTPUT, 0),
                m_tankSubsystem::stop).withTimeout(TEST_SECONDS));
        chooser.addOption("2 Right only", m_tankSubsystem.runEnd(
                () -> m_tankSubsystem.setOutputs(0, SINGLE_TEST_OUTPUT),
                m_tankSubsystem::stop).withTimeout(TEST_SECONDS));
        chooser.addOption("3 Both", m_tankSubsystem.runEnd(
                () -> m_tankSubsystem.setOutputs(SINGLE_TEST_OUTPUT, SINGLE_TEST_OUTPUT),
                m_tankSubsystem::stop).withTimeout(TEST_SECONDS));
        SmartDashboard.putData("AutoChooser", chooser);
    }
    public Command getAutonomousCommand() { return chooser.getSelected(); }
    public void stopAll() { m_tankSubsystem.stop(); }
}
