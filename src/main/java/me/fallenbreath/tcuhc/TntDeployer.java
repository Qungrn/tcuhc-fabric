package me.fallenbreath.tcuhc;

import net.minecraft.block.Blocks;
import net.minecraft.entity.TntEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class TntDeployer {
	private static final String MARKER = "TcUhcTntDeployer";
	private static final int RANGE = 30;
	private static final int FUSE = 80;

	private TntDeployer() {}

	public static ItemStack create() {
		ItemStack stack = new ItemStack(Items.PRISMARINE_SHARD);
		stack.setCustomName(new LiteralText("TNT 快速铺设器"));
		stack.getOrCreateNbt().putBoolean(MARKER, true);
		NbtList lore = new NbtList();
		for (String line : new String[]{"右键向前铺设两列 TNT，每隔一格一排", "射程 30 格，最远一排 4 秒后爆炸", "一次性，内含 30 个 TNT，使用后请撤退"}) {
			lore.add(NbtString.of(Text.Serializer.toJson(new LiteralText(line))));
		}
		stack.getOrCreateSubNbt("display").put("Lore", lore);
		return stack;
	}

	public static ActionResult use(ItemStack stack, PlayerEntity player) {
		if (!stack.isOf(Items.PRISMARINE_SHARD) || !stack.hasNbt() || !stack.getNbt().getBoolean(MARKER)
				|| !(player instanceof ServerPlayerEntity) || !UndergroundMode.active()) return ActionResult.PASS;
		if (!player.canModifyBlocks() || player.isSpectator() || player.getItemCooldownManager().isCoolingDown(stack.getItem())) {
			return ActionResult.FAIL;
		}
		ServerWorld world = (ServerWorld) player.getWorld();
		BlockPos origin = player.getBlockPos();
		Direction forward = player.getHorizontalFacing();
		if (!deploy(world, origin, forward, player)) {
			player.sendMessage(new LiteralText("前方需要 30 格空间，请避开边界、容器、液体、红石信号和受保护方块。"), true);
			return ActionResult.FAIL;
		}
		player.getItemCooldownManager().set(stack.getItem(), FUSE);
		if (!player.isCreative()) stack.decrement(1);
		player.sendMessage(new LiteralText("最远一排已点燃，4 秒后爆炸，立即撤退！"), true);
		return ActionResult.SUCCESS;
	}

	static boolean deploy(ServerWorld world, BlockPos origin, Direction forward, PlayerEntity player) {
		Direction right = forward.rotateYClockwise();
		// Check both lanes before writing. Never shorten the fuse distance near a border or obstacle.
		for (int d = 2; d <= RANGE; d++) {
			for (int lane = 0; lane < 2; lane++) {
				BlockPos pos = origin.offset(forward, d).offset(right, lane);
				if (!world.getWorldBorder().contains(pos) || !world.isChunkLoaded(pos)
						|| !UndergroundMode.canExcavate(world, pos) || world.isReceivingRedstonePower(pos)) return false;
			}
		}

		for (int d = 2; d <= RANGE; d++) {
			for (int lane = 0; lane < 2; lane++) {
				BlockPos pos = origin.offset(forward, d).offset(right, lane);
				// Clear the intervening rock so the blast can reach the next pair.
				if (d < RANGE && d % 2 == 0) world.setBlockState(pos, Blocks.TNT.getDefaultState());
				else world.setBlockState(pos, Blocks.AIR.getDefaultState());
			}
		}
		BlockPos tip = origin.offset(forward, RANGE);
		for (int lane = 0; lane < 2; lane++) {
			BlockPos pos = tip.offset(right, lane);
			TntEntity primed = new TntEntity(world, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, player);
			// Keep the ignition point on the line even when it ends over an open cave.
			primed.setVelocity(Vec3d.ZERO);
			primed.setNoGravity(true);
			primed.setFuse(FUSE);
			world.spawnEntity(primed);
		}
		world.playSound(null, tip, SoundEvents.ENTITY_TNT_PRIMED, SoundCategory.BLOCKS, 2.0F, 1.0F);
		return true;
	}
}
