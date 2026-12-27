package cn.blockforge.generated.hudhttpsgithubcommcc;

import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Lazy queries for the local player's HUD. Hand checks still use live stacks. */
final class HudInventory {
    private static final HudInventory CACHE = new HudInventory();
    private final Map<Item, Boolean> present = new IdentityHashMap<>();
    private Inventory inventory;
    private int changes, arrows, rockets;
    private Boolean full;

    static void endTick() {
        // Packet updates can replace stacks without incrementing getTimesChanged().
        CACHE.inventory = null;
    }

    static HudInventory of(Player player) {
        var inventory = player.getInventory();
        int changes = inventory.getTimesChanged();
        if (inventory != CACHE.inventory || changes != CACHE.changes) {
            CACHE.inventory = inventory;
            CACHE.changes = changes;
            CACHE.arrows = -1;
            CACHE.rockets = -1;
            CACHE.full = null;
            if (!CACHE.present.isEmpty()) CACHE.present.clear();
        }
        return CACHE;
    }

    boolean contains(Item item) {
        Boolean found = present.get(item);
        if (found == null) {
            found = inventory.contains(new ItemStack(item));
            present.put(item,found);
        }
        return found;
    }

    boolean full() {
        if (full == null) full = inventory.getFreeSlot() == -1;
        return full;
    }

    int arrows() {
        if (arrows < 0) {
            arrows = 0;
            int size = inventory.getContainerSize();
            for (int i = 0; i < size; i++) {
                var stack = inventory.getItem(i);
                if (stack.is(ItemTags.ARROWS)) arrows += stack.getCount();
            }
        }
        return arrows;
    }

    int rockets() {
        if (rockets < 0) {
            rockets = 0;
            for (var stack : inventory.items) {
                if (stack.is(Items.FIREWORK_ROCKET)) rockets += stack.getCount();
            }
            for (var stack : inventory.offhand) {
                if (stack.is(Items.FIREWORK_ROCKET)) rockets += stack.getCount();
            }
        }
        return rockets;
    }
}
