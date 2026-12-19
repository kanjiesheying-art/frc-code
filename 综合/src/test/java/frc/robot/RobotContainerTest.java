package frc.robot;

import static frc.robot.RobotConstants.*;
import static frc.robot.RobotConstants.TankConstants.OUTPUT_LIMIT;
import static org.junit.jupiter.api.Assertions.assertEquals;

import edu.wpi.first.hal.HAL;
import edu.wpi.first.wpilibj.simulation.DriverStationSim;
import edu.wpi.first.wpilibj.simulation.XboxControllerSim;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
import edu.wpi.first.wpilibj2.command.CommandScheduler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RobotContainerTest {
    private static final double LIMITED_SHOOTER_OUTPUT = Math.min(SHOOTER_OUTPUT, ROLLER_LIMIT);

    private CommandScheduler scheduler;
    private XboxControllerSim pad;

    @BeforeEach
    void setUp() {
        HAL.initialize(500, 0);
        DriverStationSim.resetData();
        pad = new XboxControllerSim(DRIVER_PORT);
        DriverStationSim.setEnabled(true);
        DriverStationSim.notifyNewData();
        scheduler = CommandScheduler.getInstance();
        new RobotContainer();
    }

    @AfterEach
    void tearDown() {
        scheduler.cancelAll();
        scheduler.getActiveButtonLoop().clear();
        scheduler.unregisterAllSubsystems();
        scheduler.clearComposedCommands();
        DriverStationSim.resetData();
        DriverStationSim.notifyNewData();
    }

    @Test
    void joystickDrivesWithoutBumperAndStopsAtCenter() {
        checkOutputs(0, 0, 0, 0, 0);
        pad.setLeftY(-1);
        checkOutputs(OUTPUT_LIMIT, OUTPUT_LIMIT, 0, 0, 0);
        pad.setLeftY(1);
        checkOutputs(-OUTPUT_LIMIT, -OUTPUT_LIMIT, 0, 0, 0);
        pad.setLeftY(0);
        checkOutputs(0, 0, 0, 0, 0);
        pad.setRightX(1);
        checkOutputs(OUTPUT_LIMIT, -OUTPUT_LIMIT, 0, 0, 0);
        pad.setRightX(-1);
        checkOutputs(-OUTPUT_LIMIT, OUTPUT_LIMIT, 0, 0, 0);
        pad.setRightX(0);
        checkOutputs(0, 0, 0, 0, 0);
    }

    @Test
    void driveIgnoresDriftAndLimitsCombinedForwardAndTurn() {
        pad.setLeftY(-DEADBAND / 2);
        pad.setRightX(DEADBAND / 2);
        checkOutputs(0, 0, 0, 0, 0);
        pad.setLeftY(-1);
        pad.setRightX(1);
        checkOutputs(OUTPUT_LIMIT, 0, 0, 0, 0);
        pad.setLeftY(DEADBAND / 2);
        pad.setRightX(-DEADBAND / 2);
        checkOutputs(0, 0, 0, 0, 0);
    }

    @Test
    void intakeReversesOnlyRightRollerAndShootingTakesPriority() {
        pad.setRightBumperButton(true);
        checkOutputs(0, 0, INTAKE_LEFT_OUTPUT, -INTAKE_RIGHT_OUTPUT, 0);
        pad.setAButton(true);
        checkOutputs(0, 0, INTAKE_LEFT_OUTPUT, INTAKE_RIGHT_OUTPUT, LIMITED_SHOOTER_OUTPUT);
        pad.setAButton(false);
        checkOutputs(0, 0, INTAKE_LEFT_OUTPUT, -INTAKE_RIGHT_OUTPUT, 0);
        pad.setRightBumperButton(false);
        checkOutputs(0, 0, 0, 0, 0);
    }

    @Test
    void shootingAndDrivingAreIndependent() {
        pad.setAButton(true);
        pad.setLeftY(-1);
        checkOutputs(OUTPUT_LIMIT, OUTPUT_LIMIT, INTAKE_LEFT_OUTPUT, INTAKE_RIGHT_OUTPUT, LIMITED_SHOOTER_OUTPUT);
        pad.setAButton(false);
        checkOutputs(OUTPUT_LIMIT, OUTPUT_LIMIT, 0, 0, 0);
    }

    @Test
    void disablingStopsDriveAndIntake() {
        pad.setLeftY(-1);
        pad.setRightBumperButton(true);
        checkOutputs(OUTPUT_LIMIT, OUTPUT_LIMIT, INTAKE_LEFT_OUTPUT, -INTAKE_RIGHT_OUTPUT, 0);
        DriverStationSim.setEnabled(false);
        checkOutputs(0, 0, 0, 0, 0);
    }

    @Test
    void controlsRequireTeleopAndConnectedController() {
        pad.setLeftY(-1);
        pad.setAButton(true);
        checkOutputs(OUTPUT_LIMIT, OUTPUT_LIMIT, INTAKE_LEFT_OUTPUT, INTAKE_RIGHT_OUTPUT, LIMITED_SHOOTER_OUTPUT);
        DriverStationSim.setAutonomous(true);
        checkOutputs(0, 0, 0, 0, 0);
        DriverStationSim.setAutonomous(false);
        checkOutputs(OUTPUT_LIMIT, OUTPUT_LIMIT, INTAKE_LEFT_OUTPUT, INTAKE_RIGHT_OUTPUT, LIMITED_SHOOTER_OUTPUT);
        pad.setButtonCount(0);
        pad.setAxisCount(0);
        pad.setPOVCount(0);
        checkOutputs(0, 0, 0, 0, 0);
    }

    private void checkOutputs(double left, double right, double leftIntake, double rightIntake, double shooter) {
        DriverStationSim.notifyNewData();
        scheduler.run();
        // Subsystem.periodic() publishes the previous cycle's motor requests.
        scheduler.run();
        checkOutput("Tank/LeftRequest", left);
        checkOutput("Tank/RightRequest", right);
        checkOutput("IntakeLeft/Output", leftIntake);
        checkOutput("IntakeRight/Output", rightIntake);
        checkOutput("Shooter/Output", shooter);
    }

    private void checkOutput(String key, double expected) {
        assertEquals(expected, SmartDashboard.getNumber(key, Double.NaN), 1e-6, key);
    }
}
