package me.fallenbreath.tcuhc.mixins.item;

import me.fallenbreath.tcuhc.ProBow;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.BowItem;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BowItem.class)
public abstract class BowItemMixin {
	// Vanilla has assigned the initial velocity but has not damaged the bow yet.
	@Inject(method = "shoot", at = @At("TAIL"))
	private void markTunnelArrow(LivingEntity shooter, ProjectileEntity arrow, int index, float speed,
			float divergence, float yaw, LivingEntity target, CallbackInfo ci) {
		if (shooter instanceof ServerPlayerEntity player && arrow instanceof PersistentProjectileEntity projectile) {
			ProBow.fire(player.getActiveItem(), projectile, player);
		}
	}
}
