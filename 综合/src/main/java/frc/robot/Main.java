package frc.robot;
import edu.wpi.first.wpilibj.RobotBase;
/** Java入口：把Robot交给WPILib启动，学生通常无需修改。 */
public final class Main {
    private Main() {}
    public static void main(String... args) { RobotBase.startRobot(Robot::new); }
}
