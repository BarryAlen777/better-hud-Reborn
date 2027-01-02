package cn.blockforge.generated.hudhttpsgithubcommcc.mixin;

import cn.blockforge.generated.hudhttpsgithubcommcc.HudActivity;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ClientPacketListener.class)
abstract class HudPickupMixin {
    @ModifyExpressionValue(method = "handleTakeItemEntity", at = @At(value = "INVOKE", ordinal = 0, target =
            "Lnet/minecraft/client/multiplayer/ClientLevel;getEntity(I)Lnet/minecraft/world/entity/Entity;"))
    private Entity betterHud$recordPickup(Entity entity, ClientboundTakeItemEntityPacket packet) {
        if (entity instanceof ItemEntity item) HudActivity.recordPickup(packet, item);
        return entity;
    }
}
