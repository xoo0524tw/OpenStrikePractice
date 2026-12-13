package ga.strikepractice;

import ga.strikepractice.battlekit.BattleKitType;
import ga.strikepractice.fights.duel.BestOf;
import ga.strikepractice.fights.elo.EloCalculator;
import ga.strikepractice.fights.elo.EloChanges;
import ga.strikepractice.menu.api.StrikeAction;
import ga.strikepractice.menu.api.StrikeButton;
import ga.strikepractice.utils.MapUtil;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.SerializableLocation;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.Test;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.junit.Assert.*;

public class GameplayTest {
    @Test
    public void eloUsesOriginalThresholdsAndNeverDropsBelowZero() {
        int[] differences = {-201, -200, -151, -150, -101, -100, -51, -50, -1, 0, 1, 50, 51, 100, 101, 200, 201};
        int[] expected = {21, 17, 17, 15, 15, 13, 13, 10, 10, 8, 7, 7, 6, 6, 4, 4, 3};
        EloCalculator calculator = new EloCalculator.DefaultEloCalculator();
        for (int i = 0; i < differences.length; i++) {
            EloChanges result = new EloChanges(1000 + differences[i], 1000, 0, 0);
            calculator.calculateElo(result);
            assertEquals("difference " + differences[i], expected[i], result.getWinnerChange());
            assertEquals(-expected[i], result.getLoserChange());
        }
        EloChanges low = new EloChanges(2, 2, 0, 0);
        calculator.calculateElo(low);
        assertEquals(0, low.getLoserNewElo());
    }

    @Test
    public void eloModifierScalesSignedChangesWithTruncation() {
        EloChanges result = new EloChanges(1001, 1000, 0, 0);
        EloCalculator.withModifier(new EloCalculator.DefaultEloCalculator(), 0.5).calculateElo(result);
        assertEquals(3, result.getWinnerChange());
        assertEquals(-3, result.getLoserChange());
    }

    @Test
    public void bestOfTracksBothPlayersAndStopsAtMajority() {
        BestOf match = new BestOf(3);
        UUID first = new UUID(0, 1);
        UUID second = new UUID(0, 2);
        assertFalse(match.endsNow(first));
        assertFalse(match.handleWin(first));
        assertTrue(match.endsNow(second));
        assertFalse(match.handleWin(second));
        assertTrue(match.handleWin(first));
        assertEquals(2, match.getWins(first));
        assertEquals(1, match.getWins(second));
        assertEquals(4, match.getCurrentRound());
        assertTrue(match.toString().endsWith("}"));
        assertTrue(new BestOf(1).endsNow(first));
    }

    @Test
    public void kitTypesPreferExactNamesBeforeAliases() {
        for (BattleKitType type : BattleKitType.values()) {
            assertSame(type, BattleKitType.byName(type.name().toLowerCase(java.util.Locale.ROOT)));
        }
        assertSame(BattleKitType.PARTY_QUEUE, BattleKitType.byName("2v2"));
        assertSame(BattleKitType.PARTY_FFA, BattleKitType.byName("ffa"));
        assertNull(BattleKitType.byName("unknown"));
    }

    @Test
    public void locationPreservesWorldRotationAndNegativeCoordinates() {
        SerializableLocation location = new SerializableLocation(-2.5, 64, 5.125, 90F, -30F, "arena_7");
        assertEquals(location.serialize(), new SerializableLocation(location.serialize()).serialize());
        assertEquals(location.serialize(), SerializableLocation.fromString(location.toString()).serialize());
    }

    @Test
    public void buttonChecksItemBeforeReadingTheActionArray() {
        NullPointerException first = assertThrows(NullPointerException.class,
                () -> new StrikeButton(null, (StrikeAction[]) null));
        assertTrue(first.getMessage().endsWith("parameter item"));
        NullPointerException second = assertThrows(NullPointerException.class,
                () -> new StrikeButton(new ItemStack(Material.STONE), (StrikeAction[]) null));
        assertTrue(second.getMessage().endsWith("parameter action"));
    }

    @Test
    public void emptyActionsRejectEvenNoOpMutations() {
        StrikeButton button = new StrikeButton(new ItemStack(Material.STONE), new StrikeAction[0]);
        List<StrikeAction> actions = button.getActions();
        assertThrows(UnsupportedOperationException.class, actions::clear);
        assertThrows(UnsupportedOperationException.class, () -> actions.remove(null));
        assertThrows(UnsupportedOperationException.class, () -> actions.removeAll(Collections.emptyList()));
    }

    @Test
    public void mapUsesLastValueAndRejectsIncompletePairs() {
        assertEquals(2, MapUtil.mapOf("key", 1, "key", 2).get("key"));
        assertThrows(IllegalArgumentException.class, () -> MapUtil.mapOf("key"));
    }

    @Test
    public void disabledLoggingDoesNotRecurseOrInvokeSuppliers() {
        assertFalse(SPDebugger.getDEBUG());
        assertFalse(SPDebugger.getTRACE());
        SPDebugger.trace("trace");
        SPDebugger.debug("debug");
        SPDebugger.trace(() -> { throw new AssertionError(); });
        SPDebugger.debug(() -> { throw new AssertionError(); });
        assertThrows(NullPointerException.class, () -> SPDebugger.debug((String) null));
    }
}
