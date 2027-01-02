package cn.blockforge.generated.hudhttpsgithubcommcc.mixin;

import cn.blockforge.generated.hudhttpsgithubcommcc.HudVanilla;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.NetherPortalBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(NetherPortalBlock.class)
abstract class HudNetherPortalMixin {
    // Only this block's particle call is redirected; the ambient sound and other emitters stay untouched.
    @Redirect(method = "animateTick", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"))
    private void betterHud$ambientParticle(Level level, ParticleOptions particle,
            double x, double y, double z, double vx, double vy, double vz) {
        if (particle != ParticleTypes.PORTAL || !HudVanilla.hidePortalParticles())
            level.addParticle(particle, x, y, z, vx, vy, vz);
    }
}
