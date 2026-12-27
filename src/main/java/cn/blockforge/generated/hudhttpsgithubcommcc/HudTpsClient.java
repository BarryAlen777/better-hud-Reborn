package cn.blockforge.generated.hudhttpsgithubcommcc;

import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import static cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Widget.MSPT;
import static cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Widget.TPS;

@Mod.EventBusSubscriber(modid = GeneratedMod.MOD_ID, value = Dist.CLIENT)
public final class HudTpsClient {
    private static Connection source;
    private static HudTps.Reading remote;

    static void receive(Connection connection, float tps, float mspt) {
        var listener = Minecraft.getInstance().getConnection();
        if (listener == null || listener.getConnection() != connection || !Float.isFinite(tps)
                || tps < 0F || tps > HudTps.MAX_TPS) return;
        source = connection;
        remote = new HudTps.Reading(tps, mspt, System.nanoTime());
    }

    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        source = null;
        remote = null;
    }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        var server = mc.getSingleplayerServer();
        // The integrated server does not post normal server ticks while paused.
        if (server != null && mc.isPaused()) HudTps.localPaused(server);
    }

    static void render(HudCanvas hud) {
        boolean showTps = TPS.on(), showMspt = MSPT.on();
        if (!showTps && !showMspt) return;
        var listener = hud.mc.getConnection();
        if (listener == null) return;
        var connection = listener.getConnection();
        HudTps.Reading reading = connection.isMemoryConnection() ? HudTps.local(hud.mc.getSingleplayerServer())
                : connection == source ? remote : null;
        if (reading == null || !reading.fresh()) return;
        if (showTps) {
            hud.badge(TPS, HudCanvas.text("tps_value", ClientHud.decimal(reading.tps())), HudOptions.color(TPS, 0x90E9FF));
        }
        if (showMspt && Float.isFinite(reading.mspt()) && reading.mspt() >= 0F) {
            hud.badge(MSPT, HudCanvas.text("mspt_value", ClientHud.decimal(reading.mspt())), HudOptions.color(MSPT, 0x90E9FF));
        }
    }

    private HudTpsClient() {}
}
