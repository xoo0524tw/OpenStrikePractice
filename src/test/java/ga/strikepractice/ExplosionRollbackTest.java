package ga.strikepractice;

import ga.strikepractice.arena.Arena;
import ga.strikepractice.arena.DefaultCachedBlockChange;
import ga.strikepractice.arena.reset.RollbackListener;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.fights.Fight;

import org.bukkit.block.Block;
import org.junit.Test;
import org.mockito.MockedConstruction;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class ExplosionRollbackTest {
    private final Fight fight = mock(Fight.class);
    private final Arena arena = mock(Arena.class);
    private final BattleKit kit = mock(BattleKit.class);
    private final Block protectedBlock = mock(Block.class);
    private final Block breakable = mock(Block.class);
    private final List<Block> blocks = new ArrayList<>(Arrays.asList(protectedBlock, breakable));

    private boolean handle() throws Exception {
        RollbackListener listener = new RollbackListener(mock(StrikePractice.class));
        Method method = RollbackListener.class.getDeclaredMethod("handleExplosionBlocks", Arena.class, List.class);
        method.setAccessible(true);
        return (boolean) method.invoke(listener, arena, blocks);
    }

    @Test
    public void onlyBreakableBlocksReachRollback() throws Exception {
        when(arena.getCurrentFight()).thenReturn(fight);
        when(arena.isBuild()).thenReturn(true);
        when(fight.getKit()).thenReturn(kit);
        when(kit.canBreakBlock(breakable)).thenReturn(true);
        when(fight.addBlockChange(any())).thenReturn(true);

        try (MockedConstruction<DefaultCachedBlockChange> changes = mockConstruction(DefaultCachedBlockChange.class)) {
            assertFalse(handle());
            assertEquals(Arrays.asList(breakable), blocks);
            verify(kit).canBreakBlock(protectedBlock);
            verify(kit).canBreakBlock(breakable);
            assertEquals(1, changes.constructed().size());
            verify(fight).addBlockChange(changes.constructed().get(0));
        }
    }

    @Test
    public void endedFightClearsExplosionWithoutReadingKit() throws Exception {
        when(arena.getCurrentFight()).thenReturn(fight);
        when(fight.hasEnded()).thenReturn(true);
        assertTrue(handle());
        assertTrue(blocks.isEmpty());
        verify(fight, never()).getKit();
        verify(fight, never()).addBlockChange(any());
    }

    @Test
    public void failedChangeStopsBeforeTheNextBlock() throws Exception {
        when(arena.getCurrentFight()).thenReturn(fight);
        when(arena.isBuild()).thenReturn(true);
        when(fight.getKit()).thenReturn(kit);
        when(kit.canBreakBlock(any())).thenReturn(true);
        try (MockedConstruction<DefaultCachedBlockChange> changes = mockConstruction(DefaultCachedBlockChange.class)) {
            assertTrue(handle());
            assertEquals(1, changes.constructed().size());
            verify(fight).addBlockChange(changes.constructed().get(0));
        }
    }
}
