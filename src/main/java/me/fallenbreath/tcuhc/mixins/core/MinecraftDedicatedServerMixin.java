package me.fallenbreath.tcuhc.mixins.core;

import me.fallenbreath.tcuhc.UhcGameManager;
import me.fallenbreath.tcuhc.UhcGamePlayer;
import me.fallenbreath.tcuhc.UndergroundMode;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.dedicated.MinecraftDedicatedServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftDedicatedServer.class)
public abstract class MinecraftDedicatedServerMixin {
	// Vanilla spawn protection extends down to bedrock at the center of the arena.
	@Inject(method = "isSpawnProtected", at = @At("HEAD"), cancellable = true)
	private void allowUndergroundMining(ServerWorld world, BlockPos pos, PlayerEntity player, CallbackInfoReturnable<Boolean> cir) {
		if (!UndergroundMode.active() || pos.getY() >= 0) return;
		UhcGamePlayer participant = UhcGameManager.instance.getUhcPlayerManager().getGamePlayer(player);
		if (participant != null && participant.isAlive() && participant.getTeam() != null) cir.setReturnValue(false);
	}
}
