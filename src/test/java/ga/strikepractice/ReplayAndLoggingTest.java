package ga.strikepractice;

import ga.strikepractice.matchrecorder.RecordedPlayer;
import ga.strikepractice.utils.SPDebugger;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class ReplayAndLoggingTest {
    @Test
    public void replayRetainsValidSwingTicksInOrder() {
        UUID id = new UUID(1, 2);
        Map<String, Object> data = new HashMap<>();
        data.put("name", "replay-test");
        data.put("uuid", id.toString());
        data.put("swung", Arrays.asList(1, "invalid", 5, 7L, 15));
        data.put("death", 19);

        World world = mock(World.class);
        try (MockedStatic<Bukkit> server = mockStatic(Bukkit.class)) {
            server.when(Bukkit::getWorlds).thenReturn(Collections.singletonList(world));
            RecordedPlayer player = RecordedPlayer.deserialize(data);
            assertEquals(Arrays.asList(1, 5, 15), player.getSwung());
            assertEquals(19, player.getDeath());
            RecordedPlayer restored = RecordedPlayer.deserialize(player.serialize());
            assertEquals(id, restored.getUuid());
            assertEquals("replay-test", restored.getName());
            assertEquals(player.getSwung(), restored.getSwung());
            assertEquals(player.getDeath(), restored.getDeath());
        }
    }

    @Test
    public void traceCommandEnablesBothLevelsAndDebugCommandDisablesThem() {
        CommandSender sender = mock(CommandSender.class);
        StrikePracticeCommand command = new StrikePracticeCommand(null);
        boolean debug = SPDebugger.getDEBUG();
        boolean trace = SPDebugger.getTRACE();
        try {
            SPDebugger.setDEBUG(false);
            SPDebugger.setTRACE(false);
            assertTrue(command.onCommand(sender, null, "sp", new String[] {"TrAcE"}));
            assertTrue(SPDebugger.getDEBUG());
            assertTrue(SPDebugger.getTRACE());
            assertTrue(command.onCommand(sender, null, "sp", new String[] {"debug"}));
            assertFalse(SPDebugger.getDEBUG());
            assertFalse(SPDebugger.getTRACE());
        } finally {
            SPDebugger.setDEBUG(debug);
            SPDebugger.setTRACE(trace);
        }
    }

    @Test
    public void debugAndTraceHaveIndependentSwitches() {
        Logger logger = mock(Logger.class);
        boolean debug = SPDebugger.getDEBUG();
        boolean trace = SPDebugger.getTRACE();
        try (MockedStatic<Bukkit> server = mockStatic(Bukkit.class)) {
            server.when(Bukkit::getLogger).thenReturn(logger);
            SPDebugger.setDEBUG(true);
            SPDebugger.setTRACE(false);
            SPDebugger.debug("one");
            SPDebugger.trace("hidden");
            SPDebugger.setDEBUG(false);
            SPDebugger.setTRACE(true);
            SPDebugger.debug("hidden");
            SPDebugger.trace("two");
            verify(logger).info("[SP DEBUG] one");
            verify(logger).info("[SP TRACE] two");
            verifyNoMoreInteractions(logger);
        } finally {
            SPDebugger.setDEBUG(debug);
            SPDebugger.setTRACE(trace);
        }
    }
}
