package frc.robot;

/** 全车参数表。学生先填这里，不要把CAN ID散写到每个文件。 */
public final class RobotConstants {
    private RobotConstants() {}
    // TODO：自己的车核对完成后由教师放行。false时实车启动会明确报错，模拟仍可运行。
    public static final boolean ALLOW_REAL_HARDWARE = false;
    public static final int DRIVER_PORT = 0; // DS USB Devices槽号，不是电脑USB插口编号
    public static final double DEADBAND = 0.08; // 小于该幅度的摇杆输入当作0

    public static final class TankConstants {
        // TODO：先用Tuner核对。这里3、1只是老师示例，不是你们未来车的接线答案。
        public static final int LEFT_ID = 3;
        public static final int RIGHT_ID = 1;
        // 左右各一台：保持-1，不创建额外控制器。左右各两台：填第二台真实CAN ID。
        public static final int LEFT_SECOND_ID = -1;
        public static final int RIGHT_SECOND_ID = -1;
        // TODO：每台电机独立验证。true/false都不能凭变量名推断机械正方向。
        public static final boolean LEFT_INVERTED = false;
        public static final boolean RIGHT_INVERTED = true;
        public static final boolean LEFT_SECOND_INVERTED = false;
        public static final boolean RIGHT_SECOND_INVERTED = true;
        // 课堂起始示例：输出上限不是最大速度比例，限流也必须按实际机构确认。
        public static final double OUTPUT_LIMIT = 0.15;
        public static final double STATOR_LIMIT_AMPS = 20;
        public static final double SINGLE_TEST_OUTPUT = 0.06;
        public static final double TEST_SECONDS = 1;
        // 本模板使用roboRIO自带CAN。换CANivore时需同时修改IO设备构造方式。
    }
}
