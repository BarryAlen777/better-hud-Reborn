package cn.blockforge.generated.hudhttpsgithubcommcc;

import java.util.concurrent.TimeUnit;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

@Mod.EventBusSubscriber(modid = GeneratedMod.MOD_ID)
public final class HudTps {
    static final float MAX_TPS = 20F;
    private static final long WINDOW_NS = TimeUnit.SECONDS.toNanos(5);
    private static final long STALE_NS = 3 * WINDOW_NS;
    private static final String PROTOCOL = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(GeneratedMod.MOD_ID, "tps"), () -> PROTOCOL,
            NetworkRegistry.acceptMissingOr(PROTOCOL), NetworkRegistry.acceptMissingOr(PROTOCOL));
    // Keep the original channel and packet intact for TPS-only versions.
    private static final SimpleChannel METRICS_CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(GeneratedMod.MOD_ID, "tick_metrics"), () -> PROTOCOL,
            NetworkRegistry.acceptMissingOr(PROTOCOL), NetworkRegistry.acceptMissingOr(PROTOCOL));
    private static volatile Tracker tracker;

    private record Update(float tps) {}
    private record MetricsUpdate(float tps, float mspt) {}
    record Reading(float tps, float mspt, long time) {
        boolean fresh() { return System.nanoTime() - time < STALE_NS; }
    }

    private static final class Tracker {
        final MinecraftServer server;
        long windowStart;
        int completedTicks;
        volatile boolean restartWindow;
        volatile Reading latest;

        Tracker(MinecraftServer server, long now) {
            this.server = server;
            windowStart = now;
        }
    }

    static void register() {
        CHANNEL.messageBuilder(Update.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((packet, buf) -> buf.writeFloat(packet.tps()))
                .decoder(buf -> new Update(buf.readFloat()))
                .consumerMainThread((packet, context) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> HudTpsClient.receive(context.get().getNetworkManager(), packet.tps(), Float.NaN)))
                .add();
        METRICS_CHANNEL.messageBuilder(MetricsUpdate.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((packet, buf) -> buf.writeFloat(packet.tps()).writeFloat(packet.mspt()))
                .decoder(buf -> new MetricsUpdate(buf.readFloat(), buf.readFloat()))
                .consumerMainThread((packet, context) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> HudTpsClient.receive(context.get().getNetworkManager(), packet.tps(), packet.mspt())))
                .add();
    }

    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        long now = System.nanoTime();
        Tracker current = tracker;
        if (current == null || current.server != server) {
            tracker = new Tracker(server, now);
            return;
        }
        if (current.restartWindow) {
            current.restartWindow = false;
            current.windowStart = now;
            current.completedTicks = 0;
            return;
        }
        ++current.completedTicks;
        long elapsed = now - current.windowStart;
        if (elapsed < WINDOW_NS) return;
        // Measure tick throughput, including waits and stalls, not the CPU time per tick.
        float tps = (float) Math.min(MAX_TPS, current.completedTicks * 1_000_000_000.0 / elapsed);
        // Use Minecraft's smoothed tick cost in milliseconds, excluding the wait between ticks.
        float mspt = server.getAverageTickTime();
        current.latest = new Reading(tps, mspt, now);
        current.windowStart = now;
        current.completedTicks = 0;

        var update = new Update(tps);
        var metrics = new MetricsUpdate(tps, mspt);
        for (var player : server.getPlayerList().getPlayers()) {
            var connection = player.connection.connection;
            // Local players read the sample directly; remote players only receive supported packets.
            if (connection.isMemoryConnection() || !connection.isConnected()) continue;
            if (METRICS_CHANNEL.isRemotePresent(connection)) {
                METRICS_CHANNEL.sendTo(metrics, connection, NetworkDirection.PLAY_TO_CLIENT);
            } else if (CHANNEL.isRemotePresent(connection)) {
                CHANNEL.sendTo(update, connection, NetworkDirection.PLAY_TO_CLIENT);
            }
        }
    }

    @SubscribeEvent public static void stopped(ServerStoppedEvent event) {
        Tracker current = tracker;
        if (current != null && current.server == event.getServer()) tracker = null;
    }

    static Reading local(MinecraftServer server) {
        Tracker current = tracker;
        return current != null && current.server == server ? current.latest : null;
    }

    static void localPaused(MinecraftServer server) {
        Tracker current = tracker;
        if (current != null && current.server == server) current.restartWindow = true;
    }

    private HudTps() {}
}
