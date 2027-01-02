package cn.blockforge.generated.hudhttpsgithubcommcc;

import java.util.concurrent.TimeUnit;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = GeneratedMod.MOD_ID)
public final class HudTps {
    static final float MAX_TPS = 20F;
    private static final long WINDOW_NS = TimeUnit.SECONDS.toNanos(5);
    private static final long STALE_NS = 3 * WINDOW_NS;
    private static volatile Tracker tracker;

    private record MetricsUpdate(float tps, float mspt) implements CustomPacketPayload {
        static final Type<MetricsUpdate> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(GeneratedMod.MOD_ID, "tick_metrics"));
        static final StreamCodec<RegistryFriendlyByteBuf, MetricsUpdate> CODEC = StreamCodec.composite(
                ByteBufCodecs.FLOAT, MetricsUpdate::tps, ByteBufCodecs.FLOAT, MetricsUpdate::mspt, MetricsUpdate::new);
        @Override public Type<MetricsUpdate> type() { return TYPE; }
    }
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

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToClient(MetricsUpdate.TYPE, MetricsUpdate.CODEC, (packet, context) -> {
            if (FMLEnvironment.dist.isClient()) HudTpsClient.receive(context.connection(), packet.tps(), packet.mspt());
        });
    }

    @SubscribeEvent public static void tick(ServerTickEvent.Post event) {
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
        float mspt = server.getAverageTickTimeNanos() / 1_000_000F;
        current.latest = new Reading(tps, mspt, now);
        current.windowStart = now;
        current.completedTicks = 0;

        var metrics = new MetricsUpdate(tps, mspt);
        for (var player : server.getPlayerList().getPlayers()) {
            var connection = player.connection.getConnection();
            // Local players read the sample directly; remote players only receive negotiated payloads.
            if (!connection.isMemoryConnection() && connection.isConnected() && player.connection.hasChannel(MetricsUpdate.TYPE)) {
                PacketDistributor.sendToPlayer(player, metrics);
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
