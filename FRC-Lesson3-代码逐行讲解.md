# FRC-Lesson3-2026 逐行讲解

> 目录：`代码/FRC-Lesson3-2026/src/main/java/frc/robot`
> 共 13 个 Java 文件，276 行。讲解顺序按"程序是怎么跑起来的"排列，而不是按文件夹字母序。

---

## 先看整体结构（30 秒版）

```
Main.main()                  ← JVM 入口
  └─ RobotBase.startRobot(Robot::new)
       └─ Robot extends TimedRobot      ← 生命周期（init/periodic）
            ├─ robotInit()   → new RobotContainer()
            ├─ robotPeriodic() → CommandScheduler.run() 每 20ms 一次
            └─ autonomousInit() → 执行 chooser 选中的 Command
                 └─ RobotContainer
                      ├─ DriveSubsystem( new DriveIOSim() )   ← 桌面跑仿真
                      │    └─ DriveIO 接口：DriveIOReal / DriveIOSim
                      └─ SendableChooser：4 个实验选项
```

三个核心概念：
1. **IO 分层**：`Subsystem` 只调用 `IO` 接口，不知道底下是 TalonFX 还是仿真。
2. **Command 生命周期**：`initialize → execute（反复）→ isFinished → end`。
3. **periodic 是心跳**：每个 Subsystem 每 20ms 被调用一次，用来更新状态、发布数据、检查安全。

---

## 1. Constants.java（15 行）—— 参数总表

```java
1  package frc.robot;
```
声明包名，对应目录 `frc/robot`。

```java
2  /** 集中保存端口和教学参数。示例 CAN ID 不代表你们当前实车接线。 */
```
文件级注释，同时是一个警告：下面的 ID 是示例，不是真车答案。

```java
3  public final class Constants {
```
- `public`：其他包（如 subsystems）能访问
- `final`：不能被继承
- 这个名字+`final` 的组合是 Java 里"只放常量"的经典写法

```java
4    private Constants() {}
```
私有构造器，阻止 `new Constants()`。这个类只用来装常量，不需要实例。

```java
5    public static final int DRIVER_PORT = 0;
```
- `static`：属于类而非对象，直接用 `Constants.DRIVER_PORT` 访问
- `final`：一旦赋值不能再改
- 值 0 = Driver Station 里"USB Devices"的第 0 槽，**不是电脑 USB 口编号**

```java
6    public static final double DEADBAND = 0.08;
```
摇杆死区：手柄输入绝对值小于 0.08 视为 0，抵消摇杆不回中导致的"自己慢慢跑"。

```java
7    public static final double DRIVE_LIMIT = 0.25;
```
输出上限（占空比 -1~1），本课只允许 25% 输出，属于教学保险。

```java
8    public static final double LOOP_SECONDS = 0.02;
```
主循环周期 20ms（50Hz），WPILib 默认就是 20ms，这里写出来是为了让仿真代码能引用。

```java
9    // 默认只允许桌面模拟。改为 true 前必须核对实车 ID、方向和限流。
```
注释与第 10 行**矛盾**（这里实际是 `true`），说明这份是教师演示版；学生版（Level1）才是 `false`。

```java
10   public static final boolean ALLOW_REAL_HARDWARE = true;
```
总开关：`false` 时实车启动应直接抛异常，防止没核对接线就上电。

```java
11   public static final int LEFT_LEADER = 3, LEFT_FOLLOWER = 2;
12   public static final int RIGHT_LEADER = 1, RIGHT_FOLLOWER = 0;
```
四个 TalonFX 的 CAN ID。`leader` = 主电机，`follower` = 同侧第二台。**一行声明两个变量**是 Java 允许的简写。

```java
13   public static final int INTAKE_ID = 4, SHOOTER_ID = 7;
```
两个滚轮电机的 CAN ID（进料 4、发射 7）。

```java
14   public static final double STATOR_LIMIT_AMPS = 30.0;
```
定子电流上限 30A，防止堵转烧电机；注释说明这是"教学起始值"，需按机构评审。

```java
15 }
```
类结束。

**要点**：这个文件里没有一个方法，全部是常量；改硬件先改这里。

---

## 2. Main.java（7 行）—— 程序入口

```java
1  package frc.robot;
2  import edu.wpi.first.wpilibj.RobotBase;
```
引入 `RobotBase`，它负责启动机器人主循环。

```java
3  /** 程序入口：启动 WPILib 管理的 Robot 生命周期，通常不修改。 */
```

```java
4  public final class Main {
5    private Main() {}
```
同上：纯入口类，不需要实例。

```java
6    public static void main(String... args) { RobotBase.startRobot(Robot::new); }
```
- `static void main`：JVM 规定的入口签名
- `String... args`：可变参数，等价于 `String[] args`
- `Robot::new`：**方法引用**，等价于 `() -> new Robot()`，把"怎么造 Robot"交给框架，由它决定何时实例化
- `startRobot` 之后永不返回，它接管了 20ms 循环

```java
7  }
```

**要点**：这个文件几乎永远不需要改，除非换框架。

---

## 3. Robot.java（37 行）—— 生命周期总控

```java
1  package frc.robot;
2  import edu.wpi.first.wpilibj.TimedRobot;
3  import edu.wpi.first.wpilibj.DataLogManager;
4  import edu.wpi.first.wpilibj.DriverStation;
5  import edu.wpi.first.wpilibj2.command.Command;
6  import edu.wpi.first.wpilibj2.command.CommandScheduler;
```
- `TimedRobot`：WPILib 基类，自带 20ms 定时循环
- `DataLogManager`：把数据写成 `.wpilog` 文件
- `CommandScheduler`：命令调度器，所有 Command 由它统一调度

```java
8  public class Robot extends TimedRobot {
9    private RobotContainer container;
10   private Command autonomousCommand;
```
`container` 是"机器人的全部接线"（子系统+手柄+选择器）；`autonomousCommand` 暂存本局自动命令，方便在 teleop 开始时取消。

```java
11   @Override public void robotInit() {
```
机器人启动时**只执行一次**。`@Override` 表示重写父类方法。

```java
13     DataLogManager.start();
14     DriverStation.startDataLog(DataLogManager.getLog());
```
启动日志 + 把 Driver Station 的赛况数据一起写进同一个日志文件。之后可用 AdvantageScope 打开。

```java
15     container = new RobotContainer();
```
这一步会构造所有子系统（以及可能抛异常的实车检查）。

```java
16   }
17   @Override public void robotPeriodic() {
19     CommandScheduler.getInstance().run();
20   }
```
**每 20ms 一次、所有模式都执行**。`run()` 会：执行所有已调度 Command、调用每个 Subsystem 的 `periodic()`、处理按钮绑定。

```java
21   @Override public void autonomousInit() {
22     autonomousCommand = container.getAutonomousCommand();
23     if (autonomousCommand != null) CommandScheduler.getInstance().schedule(autonomousCommand);
24   }
```
进入自动模式时取一次选择器里的命令并调度。`null` 判断是因为选择器默认项可能为空。

```java
25   @Override public void teleopInit() {
26     if (autonomousCommand != null) autonomousCommand.cancel();
27     container.stopAll();
28   }
```
进入手动时：**先取消自动命令**（否则它会继续跑，这是新手最常见的 bug），再强制全停一次。

```java
29   @Override public void disabledInit() {
30     CommandScheduler.getInstance().cancelAll();
31     container.stopAll();
32   }
33   @Override public void testInit() {
34     CommandScheduler.getInstance().cancelAll();
35     container.stopAll();
36   }
```
禁用/测试模式：取消所有命令 + 全停，保证电机不动。

```java
37 }
```

**要点**：安全停机的三处（teleop/disabled/test 的 init）是刻意重复的，不要删。

---

## 4. RobotContainer.java（21 行）—— 接线 + 实验选择器

```java
1  package frc.robot;
2  import edu.wpi.first.wpilibj.RobotBase;
3  import edu.wpi.first.wpilibj.smartdashboard.*;
4  import edu.wpi.first.wpilibj2.command.*;
5  import frc.robot.subsystems.drive.*;
```
`*` 是通配导入，少写几行但看不出用了什么（Level1 版本改成了逐个导入）。

```java
6  /** 第三课：在 Disabled 时选择实验，再在模拟 GUI 点击 Autonomous。 */
7  public class RobotContainer {
8   private final DriveSubsystem drive;
9   private final SendableChooser<Command> chooser=new SendableChooser<>();
```
- `SendableChooser<Command>`：泛型容器，装的是"命令"
- 意图用法：实在 Disabled 状态下选，切到 Autonomous 才执行

```java
10  public RobotContainer(){
11   if(RobotBase.isReal()) throw new IllegalStateException("第三课为桌面实验，实车需单独适配反馈方向");
```
**硬性安全阀**：检测到实车环境就直接抛异常，程序起不来。因为第三课的仿真反馈和实车方向不一致。

```java
12   drive=new DriveSubsystem(new DriveIOSim());
```
关键一行：`DriveSubsystem` 拿到的是**仿真 IO**。同一套 Subsystem 换 `new DriveIOReal()` 就能上实车。

```java
13   chooser.setDefaultOption("0 Stop",Commands.none());
```
默认项：什么都不做。

```java
14   chooser.addOption("1 Open loop 0.15",drive.runEnd(()->drive.setOutputs(0.15,0.15),drive::stop).withTimeout(6));
```
- `runEnd(执行体, 结束时动作)`：每轮执行体，结束/被打断时调用 `drive::stop`
- 开环 15% 输出，跑 6 秒
- `withTimeout(6)`：装饰器，6 秒后把命令标为结束

```java
15   chooser.addOption("2 Arcade forward and turn",drive.runEnd(()->drive.arcade(0.5,0.2),drive::stop).withTimeout(6));
```
前进 0.5、转向 0.2 的 arcade 混控，6 秒。

```java
16   chooser.addOption("3 Closed loop 12 motor RPS",Commands.runOnce(drive::resetPID,drive).andThen(drive.runEnd(()->drive.velocity(12,12),drive::stop).withTimeout(6)));
```
- `runOnce(resetPID)`：只执行一次，清零 PID 积分项——否则上一次实验的累积会让这次输出突变
- `andThen(...)`：顺序执行，"先复位，再闭环"
- 目标 12 RPS（电机转/秒），**不是轮速 m/s**

```java
17   SmartDashboard.putData("AutoChooser",chooser);
```
把选择器放到 SmartDashboard/模拟 GUI 上显示。不发布就看不到下拉框。

```java
18  }
19  public Command getAutonomousCommand(){return chooser.getSelected();}
20  public void stopAll(){drive.stop();}
21 }
```

**要点**：这个类只做三件事——选 IO、建命令、发布到面板，不含控制逻辑。

---

## 5. commands/DriveForTime.java（18 行）—— 一个手写的 Command

```java
1  package frc.robot.commands;
2  import edu.wpi.first.wpilibj.Timer;
3  import edu.wpi.first.wpilibj2.command.Command;
4  import frc.robot.subsystems.drive.DriveSubsystem;
```
自己 import 了 `Timer`——用来测时间，比用帧计数更准。

```java
5  /** 展示命令四个阶段：开始、反复执行、判定结束、清理。不是精确距离自动。 */
6  public class DriveForTime extends Command {
```
继承 `Command`（旧式写法；现在是 `Command` + 组合式 API）。教学目的是让四个阶段都显式可见。

```java
7    private final DriveSubsystem drive;
8    private final double output, seconds;
9    private final Timer timer=new Timer();
```
- 构造函数传入"开多大、开多久"
- `Timer` 在字段上 new 一次，反复使用（不要在 `execute` 里 new）

```java
10   public DriveForTime(DriveSubsystem drive,double output,double seconds) {
11     this.drive=drive; this.output=output; this.seconds=seconds;
```
`this.x = x` 解决"形参和字段同名"的遮蔽问题。

```java
12     addRequirements(drive); // 告诉调度器：此命令执行期间占用底盘。
```
**互斥声明**：同一时刻两个命令不能同时要求同一个 Subsystem，后调度的会取消先调度的。

```java
13   }
14   @Override public void initialize() { timer.restart(); }
```
阶段 1：开始时把计时器归零并启动。

```java
15   @Override public void execute() { drive.setOutputs(output,output); }
```
阶段 2：每 20ms 重复一次，把输出写下去（不是写一次就够，电机需要持续请求）。

```java
16   @Override public boolean isFinished() { return timer.hasElapsed(seconds); }
```
阶段 3：返回 true 就结束。**必须在这里判结束**，否则命令永远占着底盘。

```java
17   @Override public void end(boolean interrupted) { drive.stop(); timer.stop(); }
```
阶段 4：`interrupted=true` 表示被别的命令抢走或比赛阶段切换；无论何种原因都要停车。

```java
18 }
```

**要点**：`initialize/execute/isFinished/end` 四件套，任何 Command 都绕不开。

---

## 6. subsystems/drive/DriveIO.java（11 行）—— 硬件契约

```java
1  package frc.robot.subsystems.drive;
2  /** IO 是硬件契约：读取状态与设置输出。Subsystem 无需知道电机品牌。 */
3  public interface DriveIO {
```
`interface`：只有方法签名、没有实现（`default` 除外）。这是"依赖倒置"——上层依赖抽象，不依赖具体电机。

```java
4    class Inputs {
5      public double leftOutput, rightOutput; // 归一化请求值，不是实测电压
6      public double leftMotorRps, rightMotorRps; // 电机转每秒，不是轮速 m/s
7    }
```
嵌套类，装"一次读取得到的全部状态"。**为什么不用返回值**：一次要返回 4 个数，用对象比返回数组可读。

```java
8    void updateInputs(Inputs inputs);
```
把最新状态**写进**传入的对象（而不是返回新对象），避免每 20ms 分配内存。

```java
9    void setOutputs(double left, double right);
```
设置左右输出（占空比）。

```java
10   default void stop() { setOutputs(0, 0); }
```
`default` 方法：接口自带默认实现，实现类不用重复写"停车"。

```java
11 }
```

**要点**：接口里没有任何 `TalonFX` 字样——这就是分层的意义。

---

## 7. subsystems/drive/DriveIOReal.java（37 行）—— 实车实现

```java
1  package frc.robot.subsystems.drive;
2  import com.ctre.phoenix6.hardware.TalonFX;
3  import com.ctre.phoenix6.configs.TalonFXConfiguration;
4  import com.ctre.phoenix6.signals.InvertedValue;
5  import frc.robot.Constants;
```
Phoenix6 是 CTRE 的电机库。

```java
6  /** 四个 TalonFX 的开环示例。构造一次，运行时仅设置输出和读取状态。 */
7  public class DriveIOReal implements DriveIO {
```
`implements DriveIO`：兑现第 6 个文件定义的契约。

```java
8    private final TalonFX left = new TalonFX(Constants.LEFT_LEADER);
9    private final TalonFX leftFollower = new TalonFX(Constants.LEFT_FOLLOWER);
10   private final TalonFX right = new TalonFX(Constants.RIGHT_LEADER);
11   private final TalonFX rightFollower = new TalonFX(Constants.RIGHT_FOLLOWER);
```
**在字段初始化时构造**——意味着 IO 对象一创建，四台电机就被"认领"了。CAN ID 从 Constants 来。

```java
12   private double leftRequest, rightRequest;
```
记录"我请求了多少"，用于仪表盘对比"请求 vs 实测"。

```java
13   public DriveIOReal() {
14     // 左右镜像装配的常见配置，必须架空逐侧验证；具体车不一定适用。
15     configure(left, false); configure(leftFollower, false);
16     configure(right, true); configure(rightFollower, true);
17   }
```
左侧不反向、右侧反向——这是"两侧电机面对面安装"的常见约定。注释强调必须架空验证。

```java
18   private static void configure(TalonFX motor, boolean inverted) {
```
`static` 工具方法：不依赖对象状态，只做配置。

```java
19     var config = new TalonFXConfiguration();
```
`var` 让编译器推断类型，这里等价于 `TalonFXConfiguration config = ...`。

```java
20     config.MotorOutput.Inverted = inverted ? InvertedValue.Clockwise_Positive
21         : InvertedValue.CounterClockwise_Positive;
```
三元表达式：`inverted` 为真用顺时针为正，否则逆时针为正。**注意**：不要靠变量名猜机械方向。

```java
22     config.CurrentLimits.StatorCurrentLimitEnable = true;
23     config.CurrentLimits.StatorCurrentLimit = Constants.STATOR_LIMIT_AMPS;
```
开电流限制并设 30A。定子电流是电机内部电流，能防堵转。

```java
24     var result = motor.getConfigurator().apply(config);
25     if (!result.isOK()) throw new IllegalStateException("TalonFX 配置失败: "+result);
```
**检查返回值**：配置可能失败（ID 不存在、总线问题），失败就抛异常，避免"程序没报错但电机没配好"。

```java
26   }
27   @Override public void setOutputs(double l, double r) {
28     leftRequest=l; rightRequest=r;
30     left.set(l); leftFollower.set(l); right.set(r); rightFollower.set(r);
31   }
```
第 29 行注释点明关键：**`follower` 只是变量名**，这里没有启用 CTRE 的 Follower 控制模式，而是给同侧两台发相同请求。若真用 Follower，从机应 `setControl(new Follower(leaderId, false))`。

```java
32   @Override public void updateInputs(Inputs inputs) {
33     inputs.leftOutput=leftRequest; inputs.rightOutput=rightRequest;
34     inputs.leftMotorRps=left.getVelocity().getValueAsDouble();
35     inputs.rightMotorRps=right.getVelocity().getValueAsDouble();
36   }
```
只读**主电机**转速，从机不读——注释在 Level1/2.3 版本里明确说过"不代表已监控可选第二台的所有故障"。

```java
37 }
```

---

## 8. subsystems/drive/DriveIOSim.java（22 行）—— 仿真实现

```java
1  package frc.robot.subsystems.drive;
2  import edu.wpi.first.wpilibj.DriverStation;
3  /** 一阶教学模型：有惯性；第 2-4 秒模拟负载，开环与闭环可比较。不是实车参数。 */
4  public class DriveIOSim implements DriveIO {
```
同一个接口的第二个实现——这就是"换 IO 不改 Subsystem"的证明。

```java
5   private double left,right,lv,rv,elapsed;
6   private boolean wasEnabled;
```
`left/right` = 当前请求；`lv/rv` = 虚拟转速；`elapsed` = 使能后经过的秒数；`wasEnabled` 用来检测"从禁用变成使能"的瞬间。

```java
7   public void setOutputs(double l,double r){left=l;right=r;}
```
仿真里"设输出"只是记住请求，不涉及硬件。

```java
8   public void updateInputs(Inputs inputs){
9    boolean enabled=DriverStation.isEnabled();
10   if(enabled&&!wasEnabled){elapsed=0;lv=0;rv=0;}
11   wasEnabled=enabled;
```
9-11 行：检测**上升沿**（上次没使能、这次使能）→ 复位时间与转速。这样每次点 Autonomous 都从零开始，实验可重复。

```java
12   if(!enabled){stop();elapsed=0;lv=0;rv=0;}else{
```
禁用时立刻归零——仿真也遵守"禁用不动"的安全约定。

```java
13    elapsed+=0.02;
```
每轮加 20ms，累计时间。

```java
14    double gain=(elapsed>=2&&elapsed<4)?50:80;
```
第 2-4 秒把增益从 80 降到 50，模拟"上坡/阻力变大"。这是给学生观察"开环会掉速、闭环能补回来"用的。

```java
15    lv+=(left*gain-lv)*0.02/0.25;
16    rv+=(right*gain-rv)*0.02/0.25;
```
一阶惯性方程：`v += (目标 - v) * dt / τ`，τ=0.25s。所以输出变化后转速是"渐近"变化，不会瞬移。

```java
17   }
18   inputs.leftOutput=left;inputs.rightOutput=right;
19   inputs.leftMotorRps=lv;inputs.rightMotorRps=rv;
20   edu.wpi.first.wpilibj.smartdashboard.SmartDashboard.putBoolean("Drive/SimLoad",elapsed>=2&&elapsed<4);
```
把"是否处于负载期"发到面板，方便对照曲线。

```java
21  }
22 }
```

---

## 9. subsystems/drive/DriveSubsystem.java（45 行）—— 底盘能力层

```java
1  package frc.robot.subsystems.drive;
2  import edu.wpi.first.math.MathUtil;
3  import edu.wpi.first.wpilibj.DriverStation;
4  import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
5  import edu.wpi.first.wpilibj2.command.SubsystemBase;
6  import frc.robot.Constants;
7  /** 底盘能力层。Command 说要做什么，Subsystem 决定怎样调用 IO。 */
8  public class DriveSubsystem extends SubsystemBase {
```
继承 `SubsystemBase` 才会被调度器每 20ms 调 `periodic()`。

```java
10   private final edu.wpi.first.math.controller.PIDController leftPID = new ...PIDController(0.04,0,0,0.02);
11   private final edu.wpi.first.math.controller.PIDController rightPID = new ...PIDController(0.04,0,0,0.02);
```
- 参数顺序：`kP, kI, kD, 周期秒`
- 用全限定名（写全包路径）而不是 import，说明这份代码是快速改的
- 09 行注释提醒：单位是**电机 RPS**，不是 m/s

```java
12   private final DriveIO io;
13   private final DriveIO.Inputs inputs = new DriveIO.Inputs();
14   public DriveSubsystem(DriveIO io) { this.io=io; }
```
**构造器注入**：谁来 new 都行（真车/仿真），Subsystem 不关心。`inputs` 复用同一个对象，避免垃圾回收压力。

```java
15   public void arcade(double forward, double turn) {
16     double l=forward+turn, r=forward-turn;
17     double scale=Math.max(1.0, Math.max(Math.abs(l),Math.abs(r)));
18     setOutputs(l/scale*Constants.DRIVE_LIMIT, r/scale*Constants.DRIVE_LIMIT);
19   }
```
- 16 行：arcade 混控，转向时左加右减
- 17 行：归一化系数，保证 |l|、|r| 不会因为相加超过 1（例如 0.8+0.6=1.4 → 整体除 1.4）
- 18 行：再乘 0.25 上限

```java
20   public void setOutputs(double left, double right) {
21     io.setOutputs(MathUtil.clamp(left,-Constants.DRIVE_LIMIT,Constants.DRIVE_LIMIT),
22                   MathUtil.clamp(right,-Constants.DRIVE_LIMIT,Constants.DRIVE_LIMIT));
23   }
```
**最后一道限幅**：所有路径都要经过这里，任何命令都绕不过 0.25 上限。

```java
24   public void resetPID(){leftPID.reset();rightPID.reset();}
```
清空 PID 内部状态（主要是积分项和上次误差）。

```java
26   public void velocity(double leftRps,double rightRps){
27     leftPID.setPID(0.04,0,0); rightPID.setPID(0.04,0,0);
```
每轮重设 PID 参数，且 **ki=0**——所以构造时写的 0.02 周期在这里被覆盖成默认值。属于代码瑕疵（不影响运行，但会让人困惑）。

```java
28     SmartDashboard.putNumber("Drive/TargetLeftRps",leftRps);
29     SmartDashboard.putNumber("Drive/TargetRightRps",rightRps);
```
把"目标值"发到面板，和目标对比才看得出闭环效果。

```java
30     setOutputs(leftPID.calculate(inputs.leftMotorRps,leftRps),rightPID.calculate(inputs.rightMotorRps,rightRps));
31   }
```
闭环：用**上一轮**读到的实测转速算误差 → 输出。注意顺序依赖 `periodic()` 里先 `updateInputs`。

```java
32   public void stop() { io.stop(); resetPID();
33     SmartDashboard.putNumber("Drive/TargetLeftRps",0);
34     SmartDashboard.putNumber("Drive/TargetRightRps",0);
35   }
```
停车 = IO 归零 + PID 复位 + 目标清零，三者缺一不可（否则下次使能会有残量）。

```java
36   @Override public void periodic() {
37     if (!DriverStation.isEnabled()) stop();
38     io.updateInputs(inputs);
39-42  SmartDashboard.putNumber(...) ×4
43     SmartDashboard.putBoolean("Robot/Enabled",DriverStation.isEnabled());
44   }
```
- 37 行：禁用时无条件停（第二道安全网）
- 38 行：**先读状态**，闭环才有数据可用
- 39-43 行：发布 4 个遥测值，用于对比"请求 vs 实测"

```java
45 }
```

---

## 10. subsystems/roller/RollerIO.java（7 行）—— 单滚轮契约

```java
1  package frc.robot.subsystems.roller;
2  /** Intake 与 Shooter 共用的单滚轮硬件契约。每个实例持有各自的状态。 */
3  public interface RollerIO {
4    class Inputs { public double output, motorRps; }
```
只有两个字段：请求值 + 实测转速（单电机，没有左右之分）。

```java
5    void setOutput(double output);
6    void updateInputs(Inputs inputs);
7  }
```
没有 `default stop()`——因为滚轮的"停"就是 `setOutput(0)`，Subsystem 里直接写。

---

## 11. subsystems/roller/RollerIOReal.java（21 行）—— 实车滚轮

```java
1  package frc.robot.subsystems.roller;
2-4  import TalonFX / TalonFXConfiguration / Constants
6  /** 实车滚轮示例。方向、限流应按实际机构重新核对。 */
7  public class RollerIOReal implements RollerIO {
8    private final TalonFX motor;
9    private double request;
```
**没有在字段初始化时 new 电机**，而是在构造器里——因为 CAN ID 是参数传进来的。

```java
10   public RollerIOReal(int canId) {
11     motor=new TalonFX(canId);
```
同一个类可以建两个实例（Intake 4 号、Shooter 7 号），各自持有自己的电机。

```java
12     var config=new TalonFXConfiguration();
13     config.CurrentLimits.StatorCurrentLimitEnable=true;
14     config.CurrentLimits.StatorCurrentLimit=Constants.STATOR_LIMIT_AMPS;
15     var result=motor.getConfigurator().apply(config);
16     if (!result.isOK()) throw new IllegalStateException("滚轮配置失败: "+result);
```
只配了限流，没配方向——注释说要用实际机构核对。

```java
17   @Override public void setOutput(double output) { request=output; motor.set(output); }
18   @Override public void updateInputs(Inputs inputs) {
19     inputs.output=request; inputs.motorRps=motor.getVelocity().getValueAsDouble();
20   }
21 }
```

---

## 12. subsystems/roller/RollerIOSim.java（11 行）—— 仿真滚轮

```java
3  /** 无硬件的线性教学模型，不能用来整定实车 PID。 */
4  public class RollerIOSim implements RollerIO {
5    private double output;
6    @Override public void setOutput(double output) { this.output=output; }
7    @Override public void updateInputs(Inputs inputs) {
8      if (!DriverStation.isEnabled()) output=0;
9      inputs.output=output; inputs.motorRps=output*80;
10   }
11 }
```
**线性模型**：转速 = 输出 × 80，没有惯性。所以它和 DriveIOSim（一阶惯性）刻意不同，用来对比"有无惯性时闭环的差别"。

---

## 13. subsystems/roller/RollerSubsystem.java（24 行）—— 一码两用

```java
1  package frc.robot.subsystems.roller;
2-6  import MathUtil / DriverStation / SmartDashboard / Command / SubsystemBase
7  /** 一个类，两个实例：Intake 和 Shooter 分别拥有硬件和命令占用权。 */
8  public class RollerSubsystem extends SubsystemBase {
9    private final String label;
10   private final RollerIO io;
11   private final RollerIO.Inputs inputs=new RollerIO.Inputs();
12   public RollerSubsystem(String label, RollerIO io) { this.label=label; this.io=io; setName(label); }
```
- `label` 用来区分两个实例在面板上的键名
- `setName(label)`：设置 Subsystem 名字，调度器报错时能看出是哪个
- **两个实例 = 两个独立的"占用权"**：Intake 跑的时候 Shooter 仍可被别的命令要求

```java
13   public void stop() { io.setOutput(0); }
14   public Command runAt(double output) {
16     return runEnd(() -> io.setOutput(MathUtil.clamp(output,-0.25,0.25)),this::stop);
17   }
```
- `runEnd(执行体, 结束动作)`：自动 `addRequirements(this)`，所以不需要手写占用声明
- 输出限幅 ±0.25，和底盘同一个教学上限
- 返回 `Command` 而不是直接执行——由调用方决定什么时候调度

```java
18   @Override public void periodic() {
19     if (!DriverStation.isEnabled()) stop();
20     io.updateInputs(inputs);
21     SmartDashboard.putNumber(label+"/Output",inputs.output);
22     SmartDashboard.putNumber(label+"/MotorRps",inputs.motorRps);
23   }
24 }
```
面板键名带 `label` 前缀，所以两个实例的数据不会互相覆盖。

---

## 三份代码之间最关键的三条约定

1. **单位**：所有 `*Rps` 都是**电机转/秒**，不是车轮 m/s；所有 output 都是**占空比 -1~1**，不是电压、不是速度。
2. **上限**：`DriveSubsystem.setOutputs` 和 `RollerSubsystem.runAt` 各有一层 clamp，任何命令都绕不过。
3. **安全网**：`periodic()` 里 `if (!isEnabled()) stop()`，加上 `Robot` 里三个 init 的 `cancelAll + stopAll`，一共五处。

## 建议的阅读顺序

`Main → Robot → RobotContainer → DriveSubsystem → DriveIO → DriveIOReal/DriveIOSim → DriveForTime → Roller*`

先理解"谁调用谁"，再看"每层怎么实现"，最后看两个 Roller 文件就会发现它们只是同一模式的复制。
