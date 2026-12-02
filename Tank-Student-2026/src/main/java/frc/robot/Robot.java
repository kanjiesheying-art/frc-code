package frc.robot;
import edu.wpi.first.wpilibj.TimedRobot;
import edu.wpi.first.wpilibj2.command.Command;
import edu.wpi.first.wpilibj2.command.CommandScheduler;

/** 模式入口。具体电机算法放Subsystem，手柄绑定放RobotContainer。 */
public class Robot extends TimedRobot {
    private RobotContainer container;
    private Command autonomous;
    @Override public void robotInit() { container = new RobotContainer(); }
    // 默认约20ms调用一次；调度器更新子系统并执行正在运行的命令。
    @Override public void robotPeriodic() { CommandScheduler.getInstance().run(); }
    @Override public void autonomousInit() {
        autonomous = container.getAutonomousCommand();
        if (autonomous != null) CommandScheduler.getInstance().schedule(autonomous);
    }
    @Override public void teleopInit() {
        CommandScheduler.getInstance().cancelAll();
        container.stopAll();
    }
    @Override public void disabledInit() {
        CommandScheduler.getInstance().cancelAll();
        if (container != null) container.stopAll();
    }
    @Override public void testInit() {
        CommandScheduler.getInstance().cancelAll();
        container.stopAll();
    }
}

