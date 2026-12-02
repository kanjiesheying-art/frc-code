# FRC Level 1 2026 教学项目

面向 Java 入门新生的项目结构示例。配套教案为一小时教师讲解，不要求现场实操。

## 版本与启动

- WPILib / GradleRIO 2026.2.1，Java 17，Gradle 8.11。
- Phoenix 6 26.3.0；JSON 来自 CTRE 官方 2026 vendordep，内容已固定到包内。
- 用当年 WPILib VS Code 打开此根目录，先 Build Robot Code。
- 首次下载 Gradle 与厂商依赖需要联网；以后有完整缓存才可离线。
- Windows 终端使用 `.\gradlew.bat build`，建议用 WPILib 终端/JDK。
- `WPILib: Simulate Robot Code` 启动桌面模拟；Elastic / Glass 用 localhost，AdvantageScope 用 Connect to Simulator → NetworkTables 4。
- 没有手柄也能查看结构、遥测、自动选择器；默认自动 Do nothing。模拟 GUI 设置 Autonomous Enabled 前，通过 chooser 选 Drive 1 second，可看到左右输出约 0.15 持续一秒。

## 课堂先看

Main → Robot → RobotContainer → DriveForTime / DriveSubsystem → DriveIO → Real 或 Sim。
`docs/FILE_GUIDE.txt` 解释每个文件；`docs/GIT_DEMO.txt` 是练习仓库演示脚本。

## 控制与遥测

手柄第 0 槽：左 Y 前后、右 X 转向；A 按住发射滚轮，左肩按住吸取滚轮，X 按住临时停车。
默认命令仅在 Teleop 允许手柄驾驶；自动结束后不会继续用手柄输出。
NT 路径在 /SmartDashboard 下：Drive/LeftOutput、RightOutput、LeftMotorRps、RightMotorRps；Intake/Output、MotorRps；Shooter/Output、MotorRps；Robot/Enabled；AutoChooser。
Output 是归一化请求，MotorRps 是电机转每秒；不是轮速 m/s，也不是实测电机端电压。
普通 WPILib DataLog 保存 .wpilog，具体路径看启动控制台。本项目不使用 AdvantageKit Replay。

## 与旧工程的关系

保留 Command-based 与 Real/Sim IO；Tank 改名 Drive；滚轮逻辑复用为 Intake 和 Shooter 两实例。
第一课删去 Pivot、PID、里程计、视觉与 AdvantageKit 注解生成，避免结构介绍被算法细节淹没。
本例开环控制不是旧速度闭环的等价迁移；Sim 是线性教学模型，没有完整物理仿真或场地位置。

## 实车适配边界

默认 ALLOW_REAL_HARDWARE=false，teamNumber=0。实车启动会明确拒绝；本课只阅读真实硬件代码。
示例 CAN ID 左 0/2、右 1/3、吸取 4、发射 7。硬件放行前必须核对实际设备表、方向、限流、模式切换及停车。
IOReal 中 follower 是变量名，同侧两电机分别接收同一请求，没有启用 CTRE Follower 模式。

## 本次验证

2026-10-20 在本机 WPILib JDK 17 和 2026.2.1 Maven 依赖环境执行 clean build，通过；UTF-8 中文注释已检查。
另以真实 WPILib HAL/调度器执行了独立验证：自动期间输出 0.15、超时后停车、中断后停车，均通过；无界面桌面启动持续 5 秒正常并开启 NT4 监听。无手柄警告属于预期。
项目没有 JUnit 测试用例，构建中的 test 为 NO-SOURCE，不能把该任务表述成单元测试通过。未做实车、手柄与全套工具 UI 验收。
包内不含 build、.gradle、运行日志或原项目 Git 历史。保留原 WPILib 许可证；厂商库按各自许可使用。
