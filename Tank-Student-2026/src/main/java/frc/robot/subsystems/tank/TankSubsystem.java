package frc.robot.subsystems.tank;
import edu.wpi.first.math.MathUtil;
import edu.wpi.first.wpilibj.DriverStation;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
import edu.wpi.first.wpilibj2.command.SubsystemBase;
import static frc.robot.RobotConstants.TankConstants.*;

/** 底盘能力层：把前进/转向要求算成左右输出。当前只做开环，没有PID或里程计。 */
public class TankSubsystem extends SubsystemBase {
    private final TankIO io;
    private final TankIO.TankIOInputs inputs = new TankIO.TankIOInputs();
    public TankSubsystem(TankIO io) { this.io = io; }

    public void setArcadeOutput(double forward, double turn) {
        double left = forward + turn; // 转向时左增、右减；两边正向须先核对
        double right = forward - turn;
        // 例如左1.5右0.5：共同除1.5变左1右0.333，保留请求比例。
        double scale = Math.max(1, Math.max(Math.abs(left), Math.abs(right)));
        // 乘课堂上限。注意这里是占空比要求，不是m/s或目标RPS。
        setOutputs(left / scale * OUTPUT_LIMIT, right / scale * OUTPUT_LIMIT);
    }
    public void setOutputs(double left, double right) {
        // 单侧测试和手柄最终都经过此处限幅；不允许命令绕过它直接操作IO。
        io.setOutputs(MathUtil.clamp(left, -OUTPUT_LIMIT, OUTPUT_LIMIT),
                      MathUtil.clamp(right, -OUTPUT_LIMIT, OUTPUT_LIMIT));
    }
    public void stop() { io.stop(); }
    @Override public void periodic() {
        if (!DriverStation.isEnabled()) stop();
        io.updateInputs(inputs); // 先更新记录，再发布；读速度不等于使用速度闭环
        SmartDashboard.putNumber("Tank/LeftRequest", inputs.leftRequest);
        SmartDashboard.putNumber("Tank/RightRequest", inputs.rightRequest);
        SmartDashboard.putNumber("Tank/LeftMotorRps", inputs.leftMotorRps);
        SmartDashboard.putNumber("Tank/RightMotorRps", inputs.rightMotorRps);
        SmartDashboard.putBoolean("Tank/FeedbackOK", inputs.feedbackOK);
    }
}
