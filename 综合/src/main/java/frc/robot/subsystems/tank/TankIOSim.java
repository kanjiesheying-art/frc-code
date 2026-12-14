package frc.robot.subsystems.tank;
import edu.wpi.first.wpilibj.DriverStation;
/** 简单教学模型：只能检查逻辑与数据流，不能证明实车方向、转速或电流正确。 */
public class TankIOSim implements TankIO {
    private double left, right, lv, rv;
    @Override public void setOutputs(double l,double r) { left=l; right=r; }
    @Override public void updateInputs(TankIOInputs inputs) {
        if (!DriverStation.isEnabled()) {
            stop(); lv=0; rv=0; // 为课堂方便禁用时立即清零；真实车有惯性
        } else {
            lv += (left*80-lv)*0.02/0.25;
            rv += (right*80-rv)*0.02/0.25;
        }
        inputs.leftRequest=left; inputs.rightRequest=right;
        inputs.leftMotorRps=lv; inputs.rightMotorRps=rv;
        inputs.feedbackOK=true;
    }
}
