package frc.robot;

/** 综合程序参数表。实车部署前必须按机器人接线和机构重新核对。 */
public final class RobotConstants {
    private RobotConstants() {}
    // 新工程默认不允许实车输出；完成CAN、方向、限流与机构核验后再由教师放行。
    public static final boolean ALLOW_REAL_HARDWARE = false;
    public static final int DRIVER_PORT = 0;
    public static final double DEADBAND = 0.08;
    public static final int INTAKE_ID = 4;
    public static final int SHOOTER_ID = 7;
    public static final double INTAKE_OUTPUT = 0.20;
    public static final double SHOOTER_OUTPUT = 0.20;
    public static final double ROLLER_LIMIT = 0.25;
    public static final double AUTO_OUTPUT = 0.15;
    public static final double AUTO_SECONDS = 1.0;
    public static final double STATOR_LIMIT_AMPS = 20.0;

    public static final class TankConstants {
        // 示例 CAN ID：必须按实际接线核对。
        public static final int LEFT_ID = 3;
        public static final int RIGHT_ID = 1;
        public static final int LEFT_SECOND_ID = -1;
        public static final int RIGHT_SECOND_ID = -1;
        public static final boolean LEFT_INVERTED = false;
        public static final boolean RIGHT_INVERTED = true;
        public static final boolean LEFT_SECOND_INVERTED = false;
        public static final boolean RIGHT_SECOND_INVERTED = true;
        public static final double OUTPUT_LIMIT = 0.15;
        public static final double SINGLE_TEST_OUTPUT = 0.06;
        public static final double TEST_SECONDS = 1.0;
    }
}
