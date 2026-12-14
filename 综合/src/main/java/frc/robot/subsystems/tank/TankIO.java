package frc.robot.subsystems.tank;
/** 硬件接口：约定“能设输出、能读状态”，不在这里写具体品牌控制代码。 */
public interface TankIO {
    class TankIOInputs {
        public double leftRequest, rightRequest; // 程序请求，不是实测电压
        public double leftMotorRps, rightMotorRps; // 电机轴圈/秒，不是车速
        public boolean feedbackOK; // 本轮反馈读取是否有效
    }
    void setOutputs(double left, double right);
    void updateInputs(TankIOInputs inputs);
    default void stop() { setOutputs(0, 0); }
}
