package me.fallenbreath.tcuhc.mixins.entity;

import me.fallenbreath.tcuhc.UndergroundMode;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.util.hit.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ProjectileEntity.class)
public abstract class ProjectileEntityMixin {
	@Inject(method = "onCollision", at = @At("HEAD"), cancellable = true)
	private void explodeTunnelArrow(HitResult hit, CallbackInfo ci) {
		if (UndergroundMode.detonate((ProjectileEntity) (Object) this, hit)) ci.cancel();
	}
}
