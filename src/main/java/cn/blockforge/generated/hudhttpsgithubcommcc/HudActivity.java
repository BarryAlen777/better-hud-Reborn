package cn.blockforge.generated.hudhttpsgithubcommcc;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import org.lwjgl.glfw.GLFW;
import static cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Widget.*;

@EventBusSubscriber(modid = GeneratedMod.MOD_ID, value = Dist.CLIENT)
public final class HudActivity {
    private static final ArrayDeque<Long> LEFT = new ArrayDeque<>(), RIGHT = new ArrayDeque<>();
    private static final List<Pickup> PICKUPS = new ArrayList<>();
    private static LocalPlayer previousPlayer;
    private static float lastHealth;
    private static boolean wasWet;
    private static int burstCount;
    private static long hitAt, wetAt, firstClick, lastClick;
    record Pickup(ItemStack stack, int count, long at) {}

    @SubscribeEvent public static void click(InputEvent.MouseButton.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null || event.getAction() != GLFW.GLFW_PRESS || !CPS.on()) return;
        resetForPlayer(mc.player);
        ArrayDeque<Long> clicks = event.getButton() == GLFW.GLFW_MOUSE_BUTTON_LEFT ? LEFT
                : event.getButton() == GLFW.GLFW_MOUSE_BUTTON_RIGHT ? RIGHT : null;
        if (clicks == null) return;
        long now = Util.getMillis();
        clicks.addLast(now);
        if (burstCount == 0 || now - lastClick >= HudOptions.CPS_TIMEOUT.get() * 1000L) { firstClick = now; burstCount = 0; }
        lastClick = now;
        burstCount++;
    }

    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        HudInventory.endTick();
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (!mc.isPaused() || p == null) {
            HudSpeed.tick(p == null || !SPEED.on() ? null : p.getRootVehicle());
            HudLunarCompatibility.tick(p == null || !MOON_PHASE.on() ? null : mc.level);
            HudEnvironment.tick(p);
        }
        resetForPlayer(p);
        long now = Util.getMillis();
        if (p == null) return;
        while (ClientHud.SETTINGS.consumeClick()) if (mc.screen == null) mc.setScreen(new HudScreen(null));
        while (ClientHud.TOGGLE.consumeClick()) {
            HudOptions.MASTER.set(!ClientHud.active());
            HudSettings.spec().save();
        }
        prune(LEFT,now); prune(RIGHT,now);
        if (!PICKUPS.isEmpty()) {
            long lifetime = HudOptions.PICKUP_TIME.get() * 1000L;
            int limit = HudOptions.PICKUP_COUNT.get();
            // Newest first, so only the tail can be expired or beyond the limit.
            while (!PICKUPS.isEmpty()) {
                int last = PICKUPS.size() - 1;
                if (last < limit && now - PICKUPS.get(last).at() < lifetime) break;
                PICKUPS.remove(last);
            }
        }
        float health = p.getHealth() + p.getAbsorptionAmount();
        if (health < lastHealth) hitAt = now;
        lastHealth = health;
        boolean wet = p.isInWater();
        if ((!wet && p.isInWaterRainOrBubble()) || (wasWet && !wet)) wetAt = now;
        wasWet = wet;
    }

    private static void resetForPlayer(LocalPlayer player) {
        if (player == previousPlayer) return;
        previousPlayer = player;
        LEFT.clear(); RIGHT.clear(); PICKUPS.clear(); burstCount = 0;
        hitAt = wetAt = 0;
        lastHealth = player == null ? 0 : player.getHealth() + player.getAbsorptionAmount();
        wasWet = player != null && player.isInWater();
    }

    // The original pickup notice is handled on the client thread, before the stack changes.
    public static void recordPickup(ClientboundTakeItemEntityPacket packet, ItemEntity item) {
        var player = Minecraft.getInstance().player;
        if (player == null || player.getId() != packet.getPlayerId() || !PICKUP.on()
                || packet.getAmount() <= 0 || item.getItem().isEmpty()) return;
        resetForPlayer(player);
        add(item.getItem(), packet.getAmount(), Util.getMillis());
    }

    private static void add(ItemStack stack,int count,long now) {
        for (int i = 0; i < PICKUPS.size(); i++) {
            Pickup entry = PICKUPS.get(i);
            if (!ItemStack.isSameItemSameComponents(entry.stack(),stack)) continue;
            count = (int)Math.min(Integer.MAX_VALUE,(long)count + entry.count());
            PICKUPS.remove(i); break;
        }
        PICKUPS.add(0,new Pickup(stack.copyWithCount(1),count,now));
    }
    private static void prune(ArrayDeque<Long> clicks,long now) {
        while (!clicks.isEmpty() && now - clicks.getFirst() >= 1000) clicks.removeFirst();
    }
    static int left() { prune(LEFT,Util.getMillis()); return LEFT.size(); }
    static int right() { prune(RIGHT,Util.getMillis()); return RIGHT.size(); }
    static String burst() {
        if (burstCount == 0 || !HudOptions.CPS_BURST.get() || (!HudOptions.CPS_REMEMBER.get() &&
                Util.getMillis() - lastClick >= HudOptions.CPS_TIMEOUT.get() * 1000L)) return null;
        return HudCanvas.text("click_burst",burstCount,ClientHud.decimal((lastClick - firstClick) / 1000D));
    }
    static List<Pickup> pickups() { return PICKUPS; }
    static float hit() { return fade(hitAt,850); }
    static float wet() { return fade(wetAt,2200); }
    private static float fade(long at,int duration) {
        return at == 0 ? 0 : Math.max(0,1F - (Util.getMillis() - at) / (float)duration);
    }
}
