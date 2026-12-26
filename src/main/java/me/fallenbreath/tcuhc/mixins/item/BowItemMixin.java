package me.fallenbreath.tcuhc.mixins.item;

import me.fallenbreath.tcuhc.ProBow;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.item.BowItem;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(BowItem.class)
public abstract class BowItemMixin {
	@ModifyArg(method = "onStoppedUsing", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/World;spawnEntity(Lnet/minecraft/entity/Entity;)Z"), index = 0)
	private Entity markTunnelArrow(Entity arrow) {
		if (!(arrow instanceof PersistentProjectileEntity)) return arrow;
		Entity shooter = ((PersistentProjectileEntity) arrow).getOwner();
		if (shooter instanceof ServerPlayerEntity) {
			ServerPlayerEntity player = (ServerPlayerEntity) shooter;
			ProBow.fire(player.getActiveItem(), (PersistentProjectileEntity) arrow, player);
		}
		return arrow;
	}
}
