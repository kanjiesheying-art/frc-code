# FRC「综合」项目 · 零基础交接手册

> 给**没写过代码的队员**看：比赛日如果负责编程的人不在，靠这份就能看懂程序、改参数、修常见故障。
> 项目位置：`桌面/上海平和/社团/机器人/代码/综合`（GitHub 同步：`kanjiesheying-art/frc-code` 的 `综合` 目录）
> 环境：WPILib 2026.2.1 · Phoenix6 26.3.0 · Java 17
> 代码状态：**已修复编译错误，`compileJava` 可通过**（2026-12-14）

---

## 目录

1. [3 分钟看懂这台机器人](#一3-分钟看懂这台机器人)
2. [上场前 10 分钟检查清单](#二上场前-10-分钟检查清单)
3. [代码地图（每个文件干什么）](#三代码地图每个文件干什么)
4. [三个核心概念（必须懂）](#四三个核心概念必须懂)
5. [一条完整的执行链](#五一条完整的执行链)
6. [想改东西，改哪里](#六想改东西改哪里)
7. [怎么编译 / 仿真 / 部署](#七怎么编译--仿真--部署)
8. [比赛日流程](#八比赛日流程)
9. [故障排查表（症状 → 原因 → 处理）](#九故障排查表症状--原因--处理)
10. [想提高成绩，调什么](#十想提高成绩调什么)
11. [禁止操作](#十一禁止操作)
12. [找谁求助](#十二找谁求助)

---

## 一、3 分钟看懂这台机器人

### 它有什么

| 部分 | 电机 | CAN ID（代码默认） | 控制方式 |
|---|---|---|---|
| 底盘 | 左主 + 右主（可选左右各一台从机） | 左 3 / 右 1 | 手柄左摇杆前后、右摇杆左右 |
| 吸球滚轮 | 1 台 | 4 | 按住 **LB** |
| 发射滚轮 | 1 台 | 7 | 按住 **A** |

### 手柄怎么用（Teleop 手动模式）

| 操作 | 效果 |
|---|---|
| **按住 LB** + 左摇杆前后 | 底盘前进/后退（同时吸球滚轮转起来） |
| **按住 LB** + 右摇杆左右 | 底盘转向 |
| **松开 LB** | 底盘停、吸球停（**安全阀**，这是设计意图不是 bug） |
| **按住 A** | 发射滚轮转 |
| 不按任何键 | 全停 |

### 自动模式（Autonomous，开局前 15 秒）

Driver Station 的自动模式，程序从 SmartDashboard 的下拉框 **AutoChooser** 里选一个：

| 选项 | 做什么 |
|---|---|
| `0 Stop` | 什么都不做 |
| `1 Drive forward for time` | 15% 输出直行 1 秒 |
| `2 Left only` | 只左轮 6% 输出 1 秒（测方向用） |
| `3 Right only` | 只右轮 6% 输出 1 秒（测方向用） |

### 底层特性

- **纯开环**：输出是"占比"（0.15 = 15% 电机的最大扭矩），不是速度。没有编码器/PID/路径。
- **限幅**：所有输出都要过 `OUTPUT_LIMIT`（当前 0.15），命令绕不过去。
- **安全**：禁用状态下每个 20ms 强制停一次；进 Teleop 先取消自动命令再全停。

---

## 二、上场前 10 分钟检查清单

照顺序做，做完打勾：

- [ ] **Driver Station 已连**：控制台显示 "RoboRIO 已连接"，电压 > 12V
- [ ] **电池电压**：12.5V 以上；低于 11.5V 建议换
- [ ] **手柄已识别**：DS 右下角 USB 图标是绿色，手柄在端口 0（代码 `RobotConstants.java:8`）
- [ ] **CAN 总线无报错**：DS 的 Messages 里没有 "CAN" 红色错误
- [ ] **ALLOW_REAL_HARDWARE = true**（`RobotConstants.java:7`）—— 否则程序启动即崩
- [ ] **代码已部署**：DS 显示 "[program 名称] 已启动"（不是旧版本）
- [ ] **架空试一次**：进 Teleop 按 LB 确认轮子向前
- [ ] **自动选项**：切到 Auto 前先确认 AutoChooser 选的是 `0 Stop` 或你想跑的那项

---

## 三、代码地图（每个文件干什么）

全部在 `综合/src/main/java/frc/robot/` 下：

```
Main.java                    程序入口（7 行，永远不用改）
Robot.java                  模式切换（Teleop/Auto/Disabled 的开关，29 行）
RobotConstants.java          ★ 所有数值参数（33 行）—— 你 90% 的改动在这里
RobotContainer.java          ★ 装配中心：手柄绑定 + 自动选项（82 行）

commands/
  DriveForTime.java          自动直行命令（18 行）

subsystems/tank/             ---- 底盘 ----
  TankIO.java                硬件接口（"能设输出、能读状态"的约定）
  TankIOReal.java            真电机（TalonFX）实现
  TankIOSim.java             仿真实现（桌面电脑上用）
  TankSubsystem.java         底盘逻辑：加减速、混控、限幅

subsystems/roller/           ---- 滚轮（吸球 + 发射）----
  RollerIO.java              接口
  RollerIOReal.java          真电机实现
  RollerIOSim.java           仿真实现
  RollerSubsystem.java       滚轮逻辑（限幅 + 日志）
```

**先看哪三个**：`RobotConstants.java` → `RobotContainer.java` → `TankIOReal.java`。看完这三个你就懂 80%。

---

## 四、三个核心概念（必须懂）

### 1. Subsystem（子系统）= "一个能独立干活的东西"

`TankSubsystem` 是底盘，`RollerSubsystem` 是滚轮。
一个 Subsystem 只能被**一个命令**同时控制（`addRequirements` 保证），避免两处抢同一个电机。

### 2. Command（命令）= "动作 + 结束条件"

简单命令用 `runEnd(...)` 现场造，不需要写类：

```java
// RobotContainer.java:41-50 的写法
m_tankSubsystem.runEnd(
    () -> { /* 每 20ms 执行一次：设置输出 */ },
    m_tankSubsystem::stop            // 结束/被打断时：停车
);
```

生命周期：`initialize`（开始）→ `execute`（每 20ms）→ `isFinished`（判定结束）→ `end`（清理）。
`withTimeout(1.0)` 就是"1 秒后强制结束"。

### 3. IO 分层 = "同一套逻辑，换一根线就能仿真"

```
TankSubsystem  ← 只认 TankIO 接口，不知道底下是电机还是仿真
   ├─ TankIOReal  → 真的 TalonFX 电机
   └─ TankIOSim   → 虚拟的（桌面电脑调试用）
```

`RobotContainer.java:32-33` 里这一行决定用哪个：

```java
m_tankSubsystem = new TankSubsystem(
        RobotBase.isReal() ? new TankIOReal() : new TankIOSim());
```

好处：**在电脑上就能测逻辑**，不用把车搬来。

---

## 五、一条完整的执行链

以"按住 LB 推前进杆"为例，从手柄到电机：

```
1. 你按下 LB + 推左摇杆
       ↓  Driver Station 把这个输入传到 roboRIO
2. RobotContainer.java:41-50 的默认命令每 20ms 读一次
       ↓  RobotContainer.java:43  检查三件事
          DriverStation.isTeleopEnabled()  ← 必须在 Teleop 模式
       && pad.isConnected()                ← 手柄必须插着
       && pad.getLeftBumperButton()        ← 必须按住 LB
       ↓  RobotContainer.java:44-45
   forward = applyDeadband(-左摇杆Y, 0.08)     ← 死区 0.08，小于它当 0
   turn    = applyDeadband(右摇杆X, 0.08)
       ↓  RobotContainer.java:46
3. m_tankSubsystem.setArcadeOutput(forward, turn)
       ↓  TankSubsystem.java:14-20
   left  = forward + turn
   right = forward - turn
   scale = max(1, max(|left|, |right|))        ← 归一化，不超出 ±1
   setOutputs(left/scale*0.15, right/scale*0.15)   ← 乘课堂上限
       ↓  TankSubsystem.java:22-26
   clamp 到 ±OUTPUT_LIMIT                      ← 最后一道限幅
       ↓
4. TankIOReal.setOutputs(l, r)   (TankIOReal.java:43-47)
   left.set(l); right.set(r);                  ← 真正的 TalonFX 输出
   （如果有从机，从机也 set 同样的值）
       ↓
5. 电机转 → 车轮动
```

**任何一步不满足都会停下**：不在 Teleop、手柄没插、没按 LB → 走 `else` 分支 `m_tankSubsystem.stop()`。

---

## 六、想改东西，改哪里

### ① 改数值（最常见）

**只改 `RobotConstants.java` 一个文件**，改完编译再部署。

| 想干什么 | 改哪一行 | 注意 |
|---|---|---|
| 让车跑更快 | 第 29 行 `OUTPUT_LIMIT` 0.15 → 0.3 / 0.5 | 逐级加，别一次拉满；先确认方向对 |
| 让吸球更有力 | 第 12 行 `INTAKE_OUTPUT`；第 14 行 `ROLLER_LIMIT` 必须 ≥ 它 | `ROLLER_LIMIT` 是硬上限（0.25） |
| 让发射更有力 | 第 13 行 `SHOOTER_OUTPUT` | 同上 |
| 摇杆太敏感/太钝 | 第 9 行 `DEADBAND`（0.08） | 调小更灵敏，调大更稳 |
| 手柄没反应 | 第 8 行 `DRIVER_PORT` 改 0 或 1 | 看 DS 的 USB 槽位 |
| 自动直行更久 | 第 16 行 `AUTO_SECONDS` | 单位秒 |
| 自动直行更快 | 第 15 行 `AUTO_OUTPUT` | 0–1，建议 ≤ 0.3 |
| 吸球/发射的 CAN ID | 第 10 / 11 行 | 用 Tuner X 的 Blink 确认 |
| 底盘左右 CAN ID | 第 21 / 22 行 | 同上 |
| 每侧加第二台电机 | 第 23 / 24 行，填 ID；`-1` = 没有 | 填了才会创建第二台 |
| 某个轮子转反了 | 第 25–28 行 的 `*_INVERTED` | 只翻转反的那一个 |
| 电流限制 | 第 17 行 `STATOR_LIMIT_AMPS` | 20A 偏保守，Kraken 可到 40–60 |

**`ALLOW_REAL_HARDWARE`（第 7 行）**：`false` 时实车一启动就抛异常，这是**故意**的安全锁。
改了它 = 允许电机通电，**必须先把 CAN ID 和方向都核对完**。

### ② 改按键绑定

在 `RobotContainer.java:39-62` 的 `configureBindings()`：

```java
double forward = MathUtil.applyDeadband(-mainController.getLeftY(), RobotConstants.DEADBAND);
double turn    = MathUtil.applyDeadband(mainController.getRightX(), RobotConstants.DEADBAND);
```

- 想换成左摇杆的 X 轴控制转向 → `getRightX()` 改 `getLeftX()`
- 想不按 LB 也能开 → 把第 43 行 `&& pad.getLeftBumperButton()` 删掉（**风险自负**）
- 想把吸球改成 RB → 第 53 行 `getLeftBumperButton()` 改 `getRightBumperButton()`
- 想按 **B** 发射 → 第 59 行 `getAButton()` 改 `getBButton()`

### ③ 改方向（哪个轮子反了）

```java
// RobotConstants.java:25-28
public static final boolean LEFT_INVERTED  = false;
public static final boolean RIGHT_INVERTED = true;
public static final boolean LEFT_SECOND_INVERTED  = false;
public static final boolean RIGHT_SECOND_INVERTED = true;
```

- **一侧反了** → 翻那一侧的 boolean（false↔true）
- 换电机型号 / 换接线之后必须重测
- 用自动模式 `2 Left only` / `3 Right only` 单独验证（只跑 6%，很安全）

### ④ 改自动行为

`RobotContainer.java:64-75` 的 `configureAuto()` 里那 4 个选项：

```java
chooser.addOption("1 Drive forward for time",
        new DriveForTime(m_tankSubsystem, RobotConstants.AUTO_OUTPUT, RobotConstants.AUTO_SECONDS));
```

- 改时长/速度：改 `RobotConstants.java` 的 `AUTO_OUTPUT` / `AUTO_SECONDS`
- 想加"前进再停一会"：复制一行改成 `AUTO_SECONDS = 2.0`
- 想加新动作：在 `DriveForTime.java` 的 `execute()` 里改（现在是 `drive.setOutputs(output, output)`）

### ⑤ 加新电机 / 新机构

1. 在 `RobotConstants.java` 加一个 CAN ID 常量
2. `RollerSubsystem` 可以直接复用：`new RollerSubsystem("Climber", new RollerIOReal(RobotConstants.CLIMBER_ID))`
3. 在 `RobotContainer.configureSubsystems()` 里创建它、`configureBindings()` 里绑按键、`stopAll()` 里加一行 `climber.stop();`

---

## 七、怎么编译 / 仿真 / 部署

### 终端命令（本机）

**必须设 JAVA_HOME**，否则报 "Unable to locate a Java Runtime"：

```bash
cd ~/Desktop/上海平和/社团/机器人/代码/综合
export JAVA_HOME="$HOME/wpilib/2026/jdk"
export PATH="$JAVA_HOME/bin:$PATH"

./gradlew compileJava      # 只检查能不能编译（最快，几秒）
./gradlew simulateJava     # 桌面仿真，不开真车
./gradlew deploy           # 部署到 roboRIO（要接网络/USB）
```

### 用 VS Code（更直观）

1. 打开 `~/wpilib/2026/vscode/Visual Studio Code.app`
2. File → Open Folder → 选 `桌面/.../代码/综合`
3. 右侧 WPILib 面板 → **Build Robot Code** / **Simulate Robot Code** / **Deploy Robot Code**
4. 改完代码保存（Cmd+S）→ 再点 Deploy

### 部署成功的标志

- Driver Station 的弹窗显示 "[综合] 已启动" 或控制台无报错
- 或者终端出现 `BUILD SUCCESSFUL`
- DS 左下角显示 "程序已启动"，且版本时间是你刚部署的时间

---

## 八、比赛日流程

### 赛前（在 pits）

1. **接好电池**，电压 > 12.5V
2. **开机**：roboRIO 灯闪、DS 连接
3. **验证代码**：DS 里看是否显示最新版本；怀疑没刷就重新 `./gradlew deploy`
4. **手柄检查**：DS 右下角 USB 图标，端口要对
5. **架空测试**：手推车轮确认没被卡住；进 Teleop 按 LB，确认轮子**向前**转
6. **自动选项设为 0 Stop**（除非已经确认过自动路径）

### 上场时

1. 队员把车放上场 → 开 roboRIO → 等 DS 连接（绿灯）
2. 裁判报 "Enable Autonomous" → 事前确认 AutoChooser 选项
3. 自动 15 秒后进 Teleop → 按 **LB** 才能动
4. 比赛结束回基地 → 关电池、检查有无异常（异味/发烫/松线）

### 出问题时的第一反应

| 现象 | 立刻做什么 |
|---|---|
| 车不动 | 先松开 LB 再按住；看 DS 是否 Teleop；手柄是否插着 |
| 只有一个轮转 | 别慌，多半是指向/接线问题，先停，叫机械组查线 |
| DS 报红 "CAN" | 停车，别按任何键，等维修 |
| DS 报 "程序已失能"/"RoboRIO 无响应" | 拔电池重插、重启 roboRIO |
| 程序启动就崩 | 看 DS 的红色报错文字，拍照发群里 |

---

## 九、故障排查表（症状 → 原因 → 处理）

| 症状 | 可能原因 | 怎么处理 |
|---|---|---|
| 启动即崩，报 "请先核对CAN、方向、限流…" | `ALLOW_REAL_HARDWARE` 是 false | 改 `RobotConstants.java:7` 为 true（先确认 CAN 和方向） |
| 启动即崩，报 "左右主电机必须有CAN ID" | `LEFT_ID` 或 `RIGHT_ID` 为负 | 填 `RobotConstants.java:21-22` |
| 启动即崩，报 "TalonFX CAN ID重复" | 两个常量填了同一个 ID | 查 `:10,11,21,22`，改成不同值 |
| 启动即崩，报 "TalonFX配置失败 ID=x" | 那个 ID 上没设备 / CAN 断 | 用 Tuner X 扫一下有没有这个 ID |
| 启动即崩，报 "底盘反馈失效" | 电机离线 / 总线断 | 查 CAN 线、端子；**这也是代码会整个崩的已知问题**，见 §4 改进建议 |
| 车完全不动但 DS 正常 | 没按 LB、手柄没插、不在 Teleop | 逐项查 §五 的三个条件 |
| 轮子转反了 | 方向 boolean 错 | 翻 `:25-28` 对应的那个 |
| 只有一个轮转 | 另一个电机 ID 错 / 线断 / 从机 ID 是 -1 | Tuner X 扫 ID，架空空转确认 |
| 吸球不转 | `INTAKE_ID` 错 / `ROLLER_LIMIT` 太小 / `INTAKE_OUTPUT` 太小 | 看 `:10,12,14` |
| 车能开但很慢 | `OUTPUT_LIMIT` 只有 0.15 | 逐级加到 0.3 → 0.5（先用架空确认方向） |
| 编译报错 | 少了 import / 拼写 / 改了别人引用过的名字 | 看报错第一行"找不到符号"的类名，检查是不是拼错或没 import |
| `./gradlew` 报 Unable to locate a Java Runtime | 没设 JAVA_HOME | 见 §七 的两行 export |
| `deploy` 找不到 roboRIO | 队号不对 / IP 不同网段 | 改 `.wpilib/wpilib_preferences.json` 的 teamNumber；确认电脑和机器人同网 |

---

## 十、想提高成绩，调什么

**按性价比排序**。这些都在 `RobotConstants.java` 里改。

### 1. 速度（最直接）

```java
OUTPUT_LIMIT = 0.15;   // → 0.3 → 0.5 → 0.7
```

- 每次只加一档，**改成新值就编译部署**
- 每次都要架空确认方向、落地确认直线度
- 到 0.7 以上要注意电流、电池电压掉得多不多

### 2. 吸球效率

```java
INTAKE_OUTPUT = 0.20;   // → 0.4 / 0.6
ROLLER_LIMIT  = 0.25;   // 必须 ≥ INTAKE_OUTPUT，否则被硬夹
```

滚轮本身有 0.25 的硬上限（`RollerSubsystem.java:13`），不改它，`INTAKE_OUTPUT` 超过 0.25 也没用。

### 3. 发射力度

```java
SHOOTER_OUTPUT = 0.20;  // 按实际需要调
```

### 4. 手感

```java
DEADBAND = 0.08;        // 摇杆漂移多 → 调大；不灵敏 → 调小
```

### 5. 自动阶段

```java
AUTO_OUTPUT  = 0.15;    // 自动直行速度
AUTO_SECONDS = 1.0;     // 自动直行时长
```

- 15 秒自动阶段里，先能稳稳走出 1 秒直行比瞎冲强
- 想更稳 → 降 `AUTO_OUTPUT` 到 0.1

### 6. 不要把这几项一次全改

一次只改一个，改完记录、测一次 → 才知道哪项生效。

---

## 十一、禁止操作

- ❌ **不架空就按 LB / 进 Teleop**（轮子一动就撞人）
- ❌ `ALLOW_REAL_HARDWARE = true` 但没核对 CAN ID（会驱动错电机）
- ❌ 一次把 `OUTPUT_LIMIT` 拉到 1.0
- ❌ 把 `RIGHT_INVERTED` / `LEFT_INVERTED` 两个同时翻（两个都反反而看不出）
- ❌ 在 DS 上按 "Restart Robot Code" 的时候手放在车上
- ❌ 比赛时把 `AutoChooser` 选到没测过的选项
- ❌ 改 `RollerIOReal` 的 `StatorCurrentLimit` 到 0（等于没保护）
- ❌ 改代码不保存就 deploy（Deploy 用的是磁盘上的版本）

---

## 十二、找谁求助

| 事 | 找 |
|---|---|
| 代码/参数 改不懂 | 编程组（本手册作者：华其灼） |
| 接线/CAN 扫描/电池 | 机械+电气组 |
| 教师放行/安全审批 | 指导老师 |
| 不知道去哪看文档 | 桌面：`FRC综合_实车部署核对清单.md`（详细版） |

**两个文档的分工**
- 这份：给零基础看，讲"能做什么、怎么操作、坏了怎么办"
- `FRC综合_实车部署核对清单.md`：给要动手改代码的人看，带**文件:行号**和推荐数值

---

*最后更新：2026-12-14 · 基于当前 `综合` 项目（已修复编译错误）。*
