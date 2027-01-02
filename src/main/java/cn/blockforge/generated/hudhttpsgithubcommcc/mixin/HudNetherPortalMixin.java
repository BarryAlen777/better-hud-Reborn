package cn.blockforge.generated.hudhttpsgithubcommcc.mixin;

import cn.blockforge.generated.hudhttpsgithubcommcc.HudVanilla;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.NetherPortalBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(NetherPortalBlock.class)
abstract class HudNetherPortalMixin {
    // Skip only the Nether portal block's ambient particle call, not its ambient sound.
    @WrapWithCondition(method = "animateTick", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"))
    private boolean betterHud$showAmbientParticles(Level level, ParticleOptions particle,
            double x, double y, double z, double vx, double vy, double vz) {
        return particle != ParticleTypes.PORTAL || !HudVanilla.hidePortalParticles();
    }
}
