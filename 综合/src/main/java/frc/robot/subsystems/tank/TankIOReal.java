package frc.robot.subsystems.tank;
import com.ctre.phoenix6.BaseStatusSignal;
import com.ctre.phoenix6.configs.TalonFXConfiguration;
import com.ctre.phoenix6.hardware.TalonFX;
import com.ctre.phoenix6.signals.InvertedValue;
import com.ctre.phoenix6.signals.NeutralModeValue;
import edu.wpi.first.wpilibj.DriverStation;
import static frc.robot.RobotConstants.TankConstants.*;
import frc.robot.RobotConstants;

/** TalonFX实车实现。可选同侧第二台，逐台配置方向；不是CTRE Follower模式。 */
public class TankIOReal implements TankIO {
    private final TalonFX left, right, leftSecond, rightSecond;
    private final com.ctre.phoenix6.StatusSignal<edu.wpi.first.units.measure.AngularVelocity> lv, rv;
    private double leftRequest, rightRequest;
    private int consecutiveFeedbackFailures;
    private boolean feedbackFaultReported;
    private boolean feedbackHealthy = false;
    public TankIOReal() {
        // 构造前检查重复地址，避免两个变量误指同一台TalonFX。
        int[] ids = {LEFT_ID, RIGHT_ID, LEFT_SECOND_ID, RIGHT_SECOND_ID};
        for (int i=0; i<ids.length; i++) {
            if (i<2 && ids[i]<0) throw new IllegalArgumentException("左右主电机必须有CAN ID");
            if (ids[i]<-1 || ids[i]>62) throw new IllegalArgumentException("CAN ID范围不正确");
            for (int k=0; k<i; k++) if (ids[i]>=0 && ids[i]==ids[k])
                throw new IllegalArgumentException("TalonFX CAN ID重复: "+ids[i]);
        }
        left = create(LEFT_ID, LEFT_INVERTED);
        right = create(RIGHT_ID, RIGHT_INVERTED);
        leftSecond = LEFT_SECOND_ID<0 ? null : create(LEFT_SECOND_ID, LEFT_SECOND_INVERTED);
        rightSecond = RIGHT_SECOND_ID<0 ? null : create(RIGHT_SECOND_ID, RIGHT_SECOND_INVERTED);
        lv=left.getVelocity(); rv=right.getVelocity();
    }
    private TalonFX create(int id, boolean inverted) {
        TalonFX motor = new TalonFX(id); // 默认roboRIO CAN总线
        var config = new TalonFXConfiguration();
        config.MotorOutput.Inverted = inverted ? InvertedValue.Clockwise_Positive
                                               : InvertedValue.CounterClockwise_Positive;
        config.MotorOutput.NeutralMode = NeutralModeValue.Brake;
        config.CurrentLimits.StatorCurrentLimitEnable = true;
        config.CurrentLimits.StatorCurrentLimit = RobotConstants.STATOR_LIMIT_AMPS;
        var status = motor.getConfigurator().apply(config); // 只初始化时配置，不每20ms重发
        if (!status.isOK()) throw new IllegalStateException("TalonFX配置失败 ID="+id+": "+status);
        return motor;
    }
    @Override public void setOutputs(double l, double r) {
        // 反馈未确认有效时，周期命令也不能重新启动底盘。
        if (!feedbackHealthy) { l=0; r=0; }
        leftRequest=l; rightRequest=r; // 保存请求，用于仪表盘对比
        left.set(l); right.set(r); // set是占空比输出，不保证实际转速
        if (leftSecond!=null) leftSecond.set(l);
        if (rightSecond!=null) rightSecond.set(r);
    }
    @Override public void updateInputs(TankIOInputs inputs) {
        var status = BaseStatusSignal.refreshAll(lv,rv);
        inputs.feedbackOK=status.isOK();
        feedbackHealthy=inputs.feedbackOK;
        if (!inputs.feedbackOK) {
            // 短暂通信错误不应退出 Robot 周期；先停车、保留故障状态并限频报告。
            stop();
            inputs.leftRequest=0; inputs.rightRequest=0;
            inputs.leftMotorRps=0; inputs.rightMotorRps=0;
            consecutiveFeedbackFailures++;
            if (!feedbackFaultReported || consecutiveFeedbackFailures % 50 == 0) {
                DriverStation.reportError("底盘反馈失效，已请求停止输出（连续失败 "+consecutiveFeedbackFailures+" 次）: "+status,false);
                feedbackFaultReported=true;
            }
            return;
        }
        consecutiveFeedbackFailures=0;
        feedbackFaultReported=false;
        inputs.leftRequest=leftRequest; inputs.rightRequest=rightRequest;
        inputs.leftMotorRps=lv.getValueAsDouble(); inputs.rightMotorRps=rv.getValueAsDouble();
        // 这里只读取主电机速度，不代表已监控可选第二台的所有故障。
    }
}
