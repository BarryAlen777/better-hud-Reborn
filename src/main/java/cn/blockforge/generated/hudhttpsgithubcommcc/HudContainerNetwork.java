package cn.blockforge.generated.hudhttpsgithubcommcc;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Nameable;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

final class HudContainerNetwork {
    private static final String PROTOCOL = "1";
    static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation(GeneratedMod.MOD_ID,"container_name"),
            () -> PROTOCOL,NetworkRegistry.acceptMissingOr(PROTOCOL),NetworkRegistry.acceptMissingOr(PROTOCOL));
    private static final Map<ServerPlayer,Integer> LAST_REQUEST = new WeakHashMap<>();
    record Query(BlockPos pos) {}
    record Name(BlockPos pos,Component value) {}

    static void register() {
        CHANNEL.messageBuilder(Query.class,0,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,buf) -> buf.writeBlockPos(p.pos())).decoder(buf -> new Query(buf.readBlockPos()))
                .consumerMainThread((p,context) -> respond(p,context.get())).add();
        CHANNEL.messageBuilder(Name.class,1,NetworkDirection.PLAY_TO_CLIENT)
                .encoder((p,buf) -> { buf.writeBlockPos(p.pos()); buf.writeComponent(p.value()); })
                .decoder(HudContainerNetwork::readName)
                .consumerMainThread((p,context) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,() -> () -> HudTarget.receiveName(p))).add();
    }
    private static Name readName(FriendlyByteBuf buf) { return new Name(buf.readBlockPos(),buf.readComponent()); }
    private static void respond(Query query,NetworkEvent.Context context) {
        var player = context.getSender();
        if (player == null || !player.isAlive() || player.isSpectator() || !CHANNEL.isRemotePresent(context.getNetworkManager())) return;
        int now = player.tickCount;
        Integer last = LAST_REQUEST.get(player);
        if (last != null && now - last < 8) return;
        LAST_REQUEST.put(player,now);
        var level = player.serverLevel();
        var pos = query.pos();
        Vec3 center = Vec3.atCenterOf(pos);
        if (player.getEyePosition().distanceToSqr(center) > 36 || !level.hasChunkAt(pos) || !player.mayInteract(level,pos)) return;
        var hit = level.clip(new ClipContext(player.getEyePosition(),center,ClipContext.Block.OUTLINE,ClipContext.Fluid.NONE,player));
        if (hit.getType() != HitResult.Type.BLOCK || !hit.getBlockPos().equals(pos)) return;
        if (level.getBlockEntity(pos) instanceof Nameable named) {
            Component title = named.hasCustomName() ? Component.literal(named.getDisplayName().getString()) : Component.empty();
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),new Name(pos,title));
        }
    }
    private HudContainerNetwork() {}
}
