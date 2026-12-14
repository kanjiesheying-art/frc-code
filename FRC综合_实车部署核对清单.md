# FRC「综合」项目实车部署核对清单（最新版）

> 对象：`~/Desktop/上海平和/社团/机器人/代码/综合/`
> WPILib 2026.2.1 · Phoenix6 26.3.0 · Java 17 · Gradle 8.11
> 同步仓库：https://github.com/kanjiesheying-art/frc-code/tree/main/综合
> 上次核对：2026-12-14（编译已验证通过）
> 配套文档：`FRC综合_零基础交接手册.md`（给不写代码的队员看）

---

## 0. 当前状态（一句话）

**代码已能编译通过**（`./gradlew compileJava` → BUILD SUCCESSFUL，提交 `c7aaa14`）。
但 `ALLOW_REAL_HARDWARE = false`、CAN ID / 方向 / 队号仍是占位值 —— **实车启动会抛异常，必须按下面逐项填完**。

本次已做的修复（原有 6 个编译错误）：

| 文件 | 行 | 改前 | 改后 |
|---|---|---|---|
| `commands/DriveForTime.java` | 4 | `import frc.robot.subsystems.drive.DriveSubsystem;` | `import frc.robot.subsystems.tank.TankSubsystem;` |
| 同上 | 7 | `private final DriveSubsystem drive;` | `private final TankSubsystem drive;` |
| 同上 | 10 | `DriveForTime(DriveSubsystem drive, ...)` | `DriveForTime(TankSubsystem drive, ...)` |
| `subsystems/tank/TankIOReal.java` | 9 | 无此行 | 新增 `import frc.robot.RobotConstants;` |
| 同上 | 38 | `= STATOR_LIMIT_AMPS;` | `= RobotConstants.STATOR_LIMIT_AMPS;` |
| `subsystems/roller/RollerIOReal.java` | 4 | `import frc.robot.Constants;` | `import frc.robot.RobotConstants;` |
| 同上 | 13 | `Constants.STATOR_LIMIT_AMPS` | `RobotConstants.STATOR_LIMIT_AMPS` |

> ⚠️ 因为 `TankIOReal.java` 插了一行 import，**该文件第 9 行以下的行号比旧版全部 +1**（例如反馈检查从 49–55 变成 50–56）。

---

## 1. 必须修改的代码数值

全部在 `src/main/java/frc/robot/RobotConstants.java`（33 行）。

| 行 | 常量 | 现值 | 实车应填 | 怎么获得 |
|---|---|---|---|---|
| 7 | `ALLOW_REAL_HARDWARE` | `false` | **`true`**（核对完 CAN + 方向之后再改） | 教师/队长放行；`RobotContainer.java:29-31` 在此为 false 时抛异常 |
| 8 | `DRIVER_PORT` | `0` | 0 或 1 | Driver Station → USB 图标看手柄排序 |
| 10 | `INTAKE_ID` | `4` | 吸球电机真实 CAN ID | Phoenix Tuner X 扫描 + Blink |
| 11 | `SHOOTER_ID` | `7` | 发射电机真实 CAN ID | 同上 |
| 17 | `STATOR_LIMIT_AMPS` | `20.0` | 按电机型号定（Kraken X60 常见 40–60） | 查规格书 |
| 21 | `LEFT_ID` | `3` | 左主电机 CAN ID | Tuner X Blink |
| 22 | `RIGHT_ID` | `1` | 右主电机 CAN ID | 同上 |
| 23 | `LEFT_SECOND_ID` | `-1` | 左从机 ID，**没有就保持 -1** | 看每侧几台电机 |
| 24 | `RIGHT_SECOND_ID` | `-1` | 同上 | 同上 |
| 25 | `LEFT_INVERTED` | `false` | 按实车方向 | 见 §2.2 |
| 26 | `RIGHT_INVERTED` | `true` | 按实车方向 | 同上 |
| 27 | `LEFT_SECOND_INVERTED` | `false` | 从机方向（通常同主机） | 同上 |
| 28 | `RIGHT_SECOND_INVERTED` | `true` | 同上 | 同上 |

**项目文件外还有一个必改项**

| 文件 | 现值 | 应填 |
|---|---|---|
| `.wpilib/wpilib_preferences.json` → `"teamNumber"` | `1945`（模板默认，不是你们的） | **你们队伍的队号** |

```bash
cd ~/Desktop/上海平和/社团/机器人/代码/综合
sed -i '' 's/"teamNumber": 1945/"teamNumber": <你的队号>/' .wpilib/wpilib_preferences.json
```

---

## 2. 必须从实车获得的信息

### 2.1 CAN ID 扫描表（空白待填）

工具：**Phoenix Tuner X**（手机 App 或 Windows 版），连 roboRIO 扫 CAN 总线。

| 位置 | 常量（`RobotConstants.java`） | 实车 ID | 确认方式 |
|---|---|---|---|
| 左主 | 第 21 行 | ___ | Tuner X 点 Blink，看哪个轮子亮 |
| 右主 | 第 22 行 | ___ | 同上 |
| 左从 | 第 23 行 | ___（或 -1） | 同上 |
| 右从 | 第 24 行 | ___（或 -1） | 同上 |
| 吸球 | 第 10 行 | ___ | 点 Blink 看滚轮转 |
| 发射 | 第 11 行 | ___ | 同上 |

代码自带保护（`TankIOReal.java:19-24`）：
- 左右主 ID 必须 ≥ 0，否则抛「左右主电机必须有CAN ID」
- ID 必须 ≤ 62，否则抛「CAN ID范围不正确」
- 不能重复，否则抛「TalonFX CAN ID重复: x」

### 2.2 方向测试（空载，逐台）

1. 底盘**架空**
2. `ALLOW_REAL_HARDWARE = true` 并 deploy
3. Driver Station → Teleop → **按住 LB**（`RobotContainer.java:43`）
4. 推左摇杆向前 → 两侧轮子都该**向前**
5. 哪侧反了 → 翻 `RobotConstants.java:25-28` 对应的 boolean
6. 单轮验证：Auto 模式选 `2 Left only` / `3 Right only`（每次只 0.06 输出、1.0 秒）

### 2.3 手柄端口

Driver Station 右下角 USB 图标 → 看 `CommandXboxController` 在第几个槽。
代码在 `RobotContainer.java:16-17` 用 `RobotConstants.DRIVER_PORT`。

### 2.4 固件与版本

| 项 | 要求 | 怎么查 |
|---|---|---|
| WPILib | 2026.2.1（`build.gradle:3`） | roboRIO 需刷 2026 镜像 |
| Phoenix6 | 26.3.0（`vendordeps/Phoenix6.json`） | Tuner X 看 TalonFX 固件 |
| Java | 17 | 本机用 `~/wpilib/2026/jdk` |
| Gradle | 8.11 | 无需手改 |

### 2.5 供电（代码完全没管）

| 项 | 现状 |
|---|---|
| 电池电压 | **没有电压补偿**，也没读电压 |
| PDH/PDP 通道 | **代码未引用** |
| 断电器规格 | 未涉及 |
| 电机型号 | 未区分 Kraken / Falcon（只靠 `STATOR_LIMIT_AMPS` 一刀切） |

---

## 3. 建议修改（安全 + 可驾驶）

| 文件 | 行 | 现状 | 建议 | 理由 |
|---|---|---|---|---|
| `RobotConstants.java` | 29 | `OUTPUT_LIMIT = 0.15` | 首测保持 0.15；方向确认后升 0.3 → 0.5 → 0.7 | 15% 比赛开不动，但第一次上电必须这么低 |
| `RobotConstants.java` | 12-13 | `INTAKE_OUTPUT` / `SHOOTER_OUTPUT` = 0.20 | 按机构调到能吸/能射 | 20% 大概率吸不动 |
| `RobotConstants.java` | 14 | `ROLLER_LIMIT = 0.25` | 至少 0.6–1.0 | 滚轮硬上限（`RollerSubsystem.java:13`），会把上面 12/13 行夹死 |
| `RobotConstants.java` | 30 | `SINGLE_TEST_OUTPUT = 0.06` | **保持不动** | 单轮测试专用 |
| `subsystems/roller/RollerIOReal.java` | 10-15 | 只配了 Stator 限流 | 补 `MotorOutput.Inverted`、`NeutralMode`、`SupplyCurrentLimit` | 滚轮装反只能改接线；Stator 管不到电池侧电流 |
| `subsystems/tank/TankIOReal.java` | 50-56 | 反馈读失败直接 `throw` | 改成「停机 + 报错」不抛异常 | CAN 抖一下就整程序崩，比赛会直接失能 |
| `subsystems/tank/TankIOReal.java` | 32 | `new TalonFX(id)` 默认 onboard CAN | 用 CANivore 时改成 `new TalonFX(id, "canivore")` | 目前只支持 roboRIO CAN |
| `RobotContainer.java` | 43 | 驾驶必须按住 LB | 比赛前可改成不用按 | 现在是教学保险，不是比赛操作 |

### 3.1 必须知道的交互：LB 一个键干两件事

```java
// RobotContainer.java:43  底盘输出
if (DriverStation.isTeleopEnabled() && pad.isConnected() && pad.getLeftBumperButton()) { ... }
// RobotContainer.java:53  吸球输出
if (DriverStation.isTeleopEnabled() && pad.isConnected() && pad.getLeftBumperButton())
    intake.setOutput(RobotConstants.INTAKE_OUTPUT);
```

**按住 LB 同时开车 + 吸球；松开 LB 全停。** 这是把 Tank-Student 的「LB 安全阀」和 Lesson1 的「LB 吸球」叠在一起的结果。要拆开（比如吸球改 RB）改第 53 行即可。

---

## 4. 不需要改的（代码里没有这些功能）

| 常见实车参数 | 需要吗 | 说明 |
|---|---|---|
| 轮径 | ❌ | 开环，无里程计 |
| 减速比 | ❌ | 同上（`TankSubsystem.java:8` 注释已写明） |
| PID kP/kI/kD | ❌ | 无闭环；`TankIOReal.java:45` 注释：`set` 是占空比，不保证转速 |
| 编码器 | ❌ | 只读速度（`lv/rv`，`TankIOReal.java:29`），不读位置 |
| 陀螺仪/IMU | ❌ | 未引用 |
| 路径规划 | ❌ | 自动只有「开 1 秒」 |

要加闭环/里程计需要**新增**常量并改 `TankSubsystem`。

---

## 5. 实车联调顺序

| 步 | 做什么 | 改哪里 | 验证标准 |
|---|---|---|---|
| 1 | 编译 | — | `./gradlew compileJava` 无报错（已通过） |
| 2 | 填队号 | `.wpilib/wpilib_preferences.json` | `./gradlew deploy` 连上 roboRIO |
| 3 | 仿真 | 不改代码 | 模拟器 LB+摇杆，`Tank/LeftMotorRps` 有变化 |
| 4 | 扫 CAN、填 ID | `RobotConstants.java:10,11,21,22` | Tuner X 无缺设备；DS 无 CAN 报错 |
| 5 | 架空 + 放行 + 测方向 | `:7, :25-28` | 推杆向前两侧同向；单轮测试 1 秒自停 |
| 6 | 逐级提上限 | `:29`（0.15→0.3→0.5） | 落地直线跑偏小 |
| 7 | 调滚轮 | `:12,13,14` | 能吸/能射，电流不超 `:17` |
| 8 | 测自动 | `:15,16` | 「1 Drive forward」走 1 秒、15% 输出 |

---

## 6. 部署命令

```bash
cd ~/Desktop/上海平和/社团/机器人/代码/综合
export JAVA_HOME="$HOME/wpilib/2026/jdk"
export PATH="$JAVA_HOME/bin:$PATH"

./gradlew compileJava      # 检查编译（约 1 秒）
./gradlew simulateJava     # 桌面仿真
./gradlew deploy           # 刷到 roboRIO
```

或用 **WPILib VS Code**（`~/wpilib/2026/vscode/Visual Studio Code.app`）打开 `综合`，右侧 WPILib 面板点 Deploy。

> 仓库每 30 分钟自动 push 到 `frc-code`。调试时改动会直接上 GitHub，想留旧值先手动 commit。

---

## 7. 全部数值速查表（`RobotConstants.java`）

| 行 | 常量 | 值 | 状态 |
|---|---|---|---|
| 7 | `ALLOW_REAL_HARDWARE` | `false` | 🔴 必改 |
| 8 | `DRIVER_PORT` | `0` | 🟡 核对 |
| 9 | `DEADBAND` | `0.08` | 🟢 可用 |
| 10 | `INTAKE_ID` | `4` | 🔴 必改 |
| 11 | `SHOOTER_ID` | `7` | 🔴 必改 |
| 12 | `INTAKE_OUTPUT` | `0.20` | 🟡 调 |
| 13 | `SHOOTER_OUTPUT` | `0.20` | 🟡 调 |
| 14 | `ROLLER_LIMIT` | `0.25` | 🟡 上调 |
| 15 | `AUTO_OUTPUT` | `0.15` | 🟢 首测保持 |
| 16 | `AUTO_SECONDS` | `1.0` | 🟢 |
| 17 | `STATOR_LIMIT_AMPS` | `20.0` | 🟡 按电机定 |
| 21 | `LEFT_ID` | `3` | 🔴 必改 |
| 22 | `RIGHT_ID` | `1` | 🔴 必改 |
| 23 | `LEFT_SECOND_ID` | `-1` | 🟡 看机构 |
| 24 | `RIGHT_SECOND_ID` | `-1` | 🟡 看机构 |
| 25 | `LEFT_INVERTED` | `false` | 🔴 必测 |
| 26 | `RIGHT_INVERTED` | `true` | 🔴 必测 |
| 27 | `LEFT_SECOND_INVERTED` | `false` | 🔴 必测 |
| 28 | `RIGHT_SECOND_INVERTED` | `true` | 🔴 必测 |
| 29 | `OUTPUT_LIMIT` | `0.15` | 🟡 首测后升 |
| 30 | `SINGLE_TEST_OUTPUT` | `0.06` | 🟢 保持 |
| 31 | `TEST_SECONDS` | `1.0` | 🟢 保持 |

### 其他位置

| 文件 | 行 | 值 | 说明 |
|---|---|---|---|
| `.wpilib/wpilib_preferences.json` | — | `"teamNumber": 1945` | 🔴 改成你们的队号 |
| `build.gradle` | 3 | `2026.2.1` | WPILib 版本 |
| `build.gradle` | 7-8 | Java 17 | 编译器版本 |
| `RobotContainer.java` | 17 | `DRIVER_PORT` | 手柄端口引用 |
| `RobotContainer.java` | 29-31 | `ALLOW_REAL_HARDWARE` 检查 | 放行开关生效处 |
| `RobotContainer.java` | 43 | `getLeftBumperButton()` | 底盘（+第 53 行吸球） |
| `RobotContainer.java` | 59 | `getAButton()` | 发射滚轮 |
| `RobotContainer.java` | 67 | `new DriveForTime(m_tankSubsystem, ...)` | 自动直行 |
| `TankIOReal.java` | 9 | `import frc.robot.RobotConstants;` | 本次新增 |
| `TankIOReal.java` | 32 | `new TalonFX(id)` | 默认 roboRIO CAN |
| `TankIOReal.java` | 36 | `NeutralModeValue.Brake` | 底盘刹车（已设） |
| `TankIOReal.java` | 38 | `RobotConstants.STATOR_LIMIT_AMPS` | 本次修复 |
| `TankIOReal.java` | 21 | `ids[i] > 62` | CAN ID 上界检查 |
| `TankIOReal.java` | 50-56 | 反馈失败 `throw` | 已知风险，建议改 |
| `RollerIOReal.java` | 10-15 | 仅 Stator 限流 | 缺方向 / NeutralMode / Supply 限流 |
| `RollerSubsystem.java` | 13 | `ROLLER_LIMIT` 夹取 | 滚轮硬上限 |
| `DriveForTime.java` | 4,7,10 | `TankSubsystem` | 本次修复 |

---

*本文档为 2026-12-14 最新核对版本；编译错误已修复并推送（`c7aaa14`）。*
