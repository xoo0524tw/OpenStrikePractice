package ga.strikepractice;

import ga.strikepractice.utils.Teleporter;

import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.junit.Test;
import org.mockito.InOrder;

import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.mockito.Mockito.*;

public class TeleportCleanupTest {
    @Test
    public void selectsAllMarkedItemsBeforeRemovingAny() throws Exception {
        Location location = mock(Location.class);
        Chunk chunk = mock(Chunk.class);
        Item first = mock(Item.class);
        Item second = mock(Item.class);
        Item unmarked = mock(Item.class);
        Entity other = mock(Entity.class);
        when(location.getChunk()).thenReturn(chunk);
        when(chunk.getEntities()).thenReturn(new Entity[] {first, unmarked, other, second});
        AtomicBoolean marked = new AtomicBoolean(true);
        when(first.hasMetadata("StrikePracticeItemDrop")).thenReturn(true);
        when(second.hasMetadata("StrikePracticeItemDrop")).thenAnswer(call -> marked.get());
        doAnswer(call -> {
            marked.set(false);
            return null;
        }).when(first).remove();

        Method cleanup = Teleporter.class.getDeclaredMethod("removeDroppedItems", Location.class);
        cleanup.setAccessible(true);
        cleanup.invoke(null, location);

        InOrder order = inOrder(first, second);
        order.verify(first).hasMetadata("StrikePracticeItemDrop");
        order.verify(second).hasMetadata("StrikePracticeItemDrop");
        order.verify(first).remove();
        order.verify(second).remove();
        verify(unmarked, never()).remove();
        verifyNoInteractions(other);
    }
}
