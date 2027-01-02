package cn.blockforge.generated.hudhttpsgithubcommcc;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Nameable;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

final class HudContainerNetwork {
    private static final Map<ServerPlayer,Integer> LAST_REQUEST = new WeakHashMap<>();

    record Query(BlockPos pos) implements CustomPacketPayload {
        static final Type<Query> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(GeneratedMod.MOD_ID, "container_query"));
        static final StreamCodec<RegistryFriendlyByteBuf, Query> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Query::pos, Query::new);
        @Override public Type<Query> type() { return TYPE; }
    }

    record Name(BlockPos pos, Component value) implements CustomPacketPayload {
        static final Type<Name> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(GeneratedMod.MOD_ID, "container_name"));
        static final StreamCodec<RegistryFriendlyByteBuf, Name> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, Name::pos, ComponentSerialization.STREAM_CODEC, Name::value, Name::new);
        @Override public Type<Name> type() { return TYPE; }
    }

    static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1").optional();
        registrar.playToServer(Query.TYPE, Query.CODEC, HudContainerNetwork::respond);
        registrar.playToClient(Name.TYPE, Name.CODEC, (name, context) -> {
            if (FMLEnvironment.dist.isClient()) HudTarget.receiveName(context.connection(), name);
        });
    }

    private static void respond(Query query, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()
                || !context.listener().hasChannel(Name.TYPE)) return;
        int now = player.tickCount;
        Integer last = LAST_REQUEST.get(player);
        if (last != null && now - last < 8) return;
        LAST_REQUEST.put(player, now);
        var level = player.serverLevel();
        var pos = query.pos();
        Vec3 center = Vec3.atCenterOf(pos);
        if (player.getEyePosition().distanceToSqr(center) > 36 || !level.hasChunkAt(pos) || !player.mayInteract(level, pos)) return;
        var hit = level.clip(new ClipContext(player.getEyePosition(), center, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK || !hit.getBlockPos().equals(pos)) return;
        if (level.getBlockEntity(pos) instanceof Nameable named) {
            Component title = named.hasCustomName() ? Component.literal(named.getDisplayName().getString()) : Component.empty();
            context.reply(new Name(pos, title));
        }
    }

    private HudContainerNetwork() {}
}
