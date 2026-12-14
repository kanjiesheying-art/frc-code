# 综合 FRC 机器人程序（2026）

本项目把手动与自动两部分放在一个独立 WPILib Java 工程中。代码源自本目录下的 Tank-Student-2026、FRC-Lesson3-2026 与 FRC-Level1-2026。

## 控制

- 手动（Teleop）：USB 0 号 Xbox 手柄，按住左肩键启用底盘；左摇杆 Y 前进/后退，右摇杆 X 转向。松开左肩键即停车。
- Intake：按住左肩键运行吸取滚轮。
- Shooter：按住 A 运行发射滚轮。
- 自动（Autonomous）：通过 SmartDashboard 的 AutoChooser 选择 Stop、定时前进或单侧短时测试。自动命令结束或切换到 Teleop 时停止机构。
- 输出由底盘与滚轮 Subsystem 限幅，所有机构在 Disabled 时归零。

## 构建与实车配置

使用 WPILib 2026 / Java 17 打开本目录。Windows 可运行 `gradlew.bat build`。

当前 `ALLOW_REAL_HARDWARE=false`，真实 roboRIO 启动会拒绝使能程序的硬件初始化；桌面模拟可用。CAN ID（底盘 3/1、吸取 4、发射 7）和方向只是源文件示例，实车部署前必须按设备表核对 CAN 地址、接线、机械方向、限流、滚轮方向、手柄映射和紧急停车策略，再由负责教师放行。此程序不是对未知机器人接线的即插即用保证。

底盘 TankIO 与 TankSubsystem、滚轮 RollerIO 与 RollerSubsystem/Real/Sim、定时 DriveForTime 均保留了来源工程已实现代码及注释；综合装配通过 RobotContainer 和 RobotConstants 接入这些模块。
