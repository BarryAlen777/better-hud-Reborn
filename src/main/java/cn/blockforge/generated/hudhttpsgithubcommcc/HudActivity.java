package cn.blockforge.generated.hudhttpsgithubcommcc;

import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;
import static cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Widget.*;

@Mod.EventBusSubscriber(modid = GeneratedMod.MOD_ID, value = Dist.CLIENT)
public final class HudActivity {
    private static final String PICKUP_HANDLER = "better_hud_reborn_pickup";
    private static final ArrayDeque<Long> LEFT = new ArrayDeque<>(), RIGHT = new ArrayDeque<>();
    private static final List<Pickup> PICKUPS = new ArrayList<>();
    private static LocalPlayer previousPlayer;
    private static Channel previousChannel;
    // The network thread can ignore pickup packets before scheduling work on the client.
    private static volatile boolean trackPickups;
    private static float lastHealth;
    private static boolean wasWet;
    private static int burstCount;
    private static long hitAt, wetAt, firstClick, lastClick;
    record Pickup(ItemStack stack, int count, long at) {}

    @SubscribeEvent public static void click(InputEvent.MouseButton.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!CPS.on() || mc.player == null || mc.screen != null || event.getAction() != GLFW.GLFW_PRESS) return;
        ArrayDeque<Long> clicks = event.getButton() == GLFW.GLFW_MOUSE_BUTTON_LEFT ? LEFT
                : event.getButton() == GLFW.GLFW_MOUSE_BUTTON_RIGHT ? RIGHT : null;
        if (clicks == null) return;
        long now = Util.getMillis();
        clicks.addLast(now);
        if (burstCount == 0 || now - lastClick >= HudOptions.CPS_TIMEOUT.get() * 1000L) { firstClick = now; burstCount = 0; }
        lastClick = now;
        burstCount++;
    }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        HudInventory.endTick();
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (!mc.isPaused() || p == null) {
            HudSpeed.tick(p == null || !SPEED.on() ? null : p.getRootVehicle());
            HudLunarCompatibility.tick(p == null || !MOON_PHASE.on() ? null : mc.level);
            HudEnvironment.tick(p);
        }
        trackPickups = p != null && PICKUP.on();
        var listener = mc.getConnection();
        Channel channel = listener == null ? null : listener.getConnection().channel();
        boolean newConnection = channel != previousChannel;
        if (newConnection) {
            previousChannel = channel;
            if (channel != null) watch(channel);
        }
        long now = Util.getMillis();
        if (p != previousPlayer || newConnection) {
            previousPlayer = p;
            LEFT.clear(); RIGHT.clear(); PICKUPS.clear(); burstCount = 0;
            hitAt = wetAt = 0;
            lastHealth = p == null ? 0 : p.getHealth() + p.getAbsorptionAmount();
            wasWet = p != null && p.isInWater();
        }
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

    // Read the vanilla pickup notification before Minecraft removes the item entity. No custom server packet is needed.
    private static void watch(Channel channel) {
        channel.eventLoop().execute(() -> {
            var pipeline = channel.pipeline();
            if (!channel.isActive() || pipeline.get("packet_handler") == null || pipeline.get(PICKUP_HANDLER) != null) return;
            pipeline.addBefore("packet_handler",PICKUP_HANDLER,new ChannelInboundHandlerAdapter() {
                @Override public void channelRead(ChannelHandlerContext ctx,Object msg) throws Exception {
                    if (msg instanceof ClientboundTakeItemEntityPacket take && trackPickups) {
                        Minecraft mc = Minecraft.getInstance();
                        mc.execute(() -> {
                            var connection = mc.getConnection();
                            if (connection == null || connection.getConnection().channel() != channel || mc.player == null || mc.level == null
                                    || !PICKUP.on() || mc.player.getId() != take.getPlayerId() || take.getAmount() <= 0) return;
                            if (mc.level.getEntity(take.getItemId()) instanceof ItemEntity entity && !entity.getItem().isEmpty())
                                add(entity.getItem(),take.getAmount(),Util.getMillis());
                        });
                    }
                    ctx.fireChannelRead(msg);
                }
            });
        });
    }

    private static void add(ItemStack stack,int count,long now) {
        for (int i = 0; i < PICKUPS.size(); i++) {
            Pickup entry = PICKUPS.get(i);
            if (!ItemStack.isSameItemSameTags(entry.stack(),stack)) continue;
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
