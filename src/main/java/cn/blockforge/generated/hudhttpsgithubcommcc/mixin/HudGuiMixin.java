package cn.blockforge.generated.hudhttpsgithubcommcc.mixin;

import cn.blockforge.generated.hudhttpsgithubcommcc.HudVanilla;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
abstract class HudGuiMixin {
    @Inject(method = "renderVignette", at = @At("HEAD"), cancellable = true)
    private void betterHud$hideVignette(GuiGraphics graphics, Entity camera, CallbackInfo ci) {
        if (HudVanilla.hideVignette()) ci.cancel();
    }

    @ModifyVariable(method = "renderVignette", at = @At("HEAD"), argsOnly = true)
    private Entity betterHud$vignetteCamera(Entity camera) {
        // Vanilla omits border tint for a null camera, but still draws the ambient vignette.
        return HudVanilla.hideBorderWarning() ? null : camera;
    }

    @Inject(method = "renderPortalOverlay", at = @At("HEAD"), cancellable = true)
    private void betterHud$hidePortal(GuiGraphics graphics, float intensity, CallbackInfo ci) {
        if (HudVanilla.hidePortal()) ci.cancel();
    }

    @Inject(method = "renderTextureOverlay", at = @At("HEAD"), cancellable = true)
    private void betterHud$hidePumpkin(GuiGraphics graphics, ResourceLocation texture, float alpha, CallbackInfo ci) {
        if (texture.equals(ResourceLocation.withDefaultNamespace("textures/misc/pumpkinblur.png"))
                && HudVanilla.hideHelmet()) ci.cancel();
    }

    @WrapWithCondition(method = "renderCameraOverlays", at = @At(value = "INVOKE", target =
            "Lnet/neoforged/neoforge/client/extensions/common/IClientItemExtensions;renderHelmetOverlay(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V"))
    private boolean betterHud$showModHelmet(IClientItemExtensions extension, ItemStack stack, Player player,
            GuiGraphics graphics, DeltaTracker partial) {
        return !HudVanilla.hideHelmet();
    }

    @ModifyExpressionValue(method = "renderFoodLevel", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/Gui;getVehicleMaxHearts(Lnet/minecraft/world/entity/LivingEntity;)I"))
    private int betterHud$foodWhileRiding(int hearts) {
        return HudVanilla.showFoodWhileRiding() ? 0 : hearts;
    }

    @ModifyExpressionValue(method = {"maybeRenderExperienceBar", "isExperienceBarVisible"}, at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/player/LocalPlayer;jumpableVehicle()Lnet/minecraft/world/entity/PlayerRideableJumping;"))
    private PlayerRideableJumping betterHud$experienceWhileRiding(PlayerRideableJumping vehicle) {
        return HudVanilla.showExperienceWhileRiding() ? null : vehicle;
    }
}
