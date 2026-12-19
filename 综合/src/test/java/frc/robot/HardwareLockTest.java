package frc.robot;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.wpi.first.hal.HAL;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
import edu.wpi.first.wpilibj2.command.CommandScheduler;
import org.junit.jupiter.api.Test;

class HardwareLockTest {
    @Test
    void lockedRoboRioStartsAndHandlesModeChangesWithoutMotorSubsystems() {
        HAL.initialize(500, 0);
        var scheduler = CommandScheduler.getInstance();
        // Exercise the roboRIO startup branch even though this test runs on desktop.
        var lockedRobot = new RobotContainer(true, false);

        assertTrue(SmartDashboard.getBoolean("Robot/HardwareLocked", false));
        assertNull(lockedRobot.getAutonomousCommand());
        assertDoesNotThrow(lockedRobot::stopAll);
        assertDoesNotThrow(scheduler::run);
        assertDoesNotThrow(lockedRobot::stopAll);
    }
}
