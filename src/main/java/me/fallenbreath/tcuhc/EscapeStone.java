package me.fallenbreath.tcuhc;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.border.WorldBorder;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class EscapeStone {
	private static final String MARKER = "TcUhcEscapeStone";
	private static final int MIN = 15, MAX = 25;

	private EscapeStone() {}

	public static ItemStack create() {
		ItemStack stack = new ItemStack(Items.HEART_OF_THE_SEA);
		stack.getOrCreateNbt().putBoolean(MARKER, true);
		stack.setCustomName(new LiteralText("遁影石"));
		NbtList lore = new NbtList();
		for (String line : new String[]{"右键随机瞬移至周围 15～25 格", "仅传送自己，成功后消耗一枚"}) {
			lore.add(NbtString.of(Text.Serializer.toJson(new LiteralText(line))));
		}
		stack.getOrCreateSubNbt("display").put("Lore", lore);
		return stack;
	}

	public static ActionResult use(ItemStack stack, PlayerEntity user) {
		if (!stack.isOf(Items.HEART_OF_THE_SEA) || !stack.hasNbt() || !stack.getNbt().getBoolean(MARKER)
				|| !(user instanceof ServerPlayerEntity) || !UndergroundMode.active()) return ActionResult.PASS;
		ServerPlayerEntity player = (ServerPlayerEntity) user;
		ServerWorld world = player.getWorld();
		if (world.getRegistryKey() != World.OVERWORLD || !player.isAlive() || player.isSpectator()
				|| player.getItemCooldownManager().isCoolingDown(stack.getItem())) return ActionResult.FAIL;

		BlockPos target = destination(world, player.getPos(), UhcGameManager.instance.getUndergroundCeiling());
		if (target == null) {
			player.getItemCooldownManager().set(stack.getItem(), 5);
			player.sendMessage(new LiteralText("周围 15～25 格内没有安全落点，遁影石已保留。"), true);
			return ActionResult.FAIL;
		}
		player.requestTeleportAndDismount(target.getX() + 0.5, target.getY(), target.getZ() + 0.5);
		player.setVelocity(Vec3d.ZERO);
		player.velocityModified = true;
		player.fallDistance = 0;
		// A vanilla client can send both block and air interactions for one click.
		player.getItemCooldownManager().set(stack.getItem(), 20);
		if (!player.isCreative()) stack.decrement(1);
		return ActionResult.SUCCESS;
	}

	@Nullable
	static BlockPos destination(ServerWorld world, Vec3d origin, int ceiling) {
		WorldBorder border = world.getWorldBorder();
		List<BlockPos> columns = new ArrayList<>();
		BlockPos start = new BlockPos(origin);
		for (int dx = -MAX; dx <= MAX; dx++) {
			for (int dz = -MAX; dz <= MAX; dz++) {
				int x = start.getX() + dx, z = start.getZ() + dz;
				double horizontal = origin.squaredDistanceTo(x + 0.5, origin.y, z + 0.5);
				if (horizontal < MIN * MIN || horizontal > MAX * MAX) continue;
				if (border.getDistanceInsideBorder(x + 0.5, z + 0.5) < 0.5) continue;
				columns.add(new BlockPos(x, start.getY(), z));
			}
		}
		Collections.shuffle(columns, world.getRandom());
		int bottom = Math.max(world.getBottomY(), UndergroundMode.FINAL_MIN_Y) + 1;
		int top = ceiling - 1;
		BlockPos.Mutable feet = new BlockPos.Mutable();
		for (BlockPos column : columns) {
			if (!world.isChunkLoaded(column)) continue;
			double horizontal = origin.squaredDistanceTo(column.getX() + 0.5, origin.y, column.getZ() + 0.5);
			double reach = Math.sqrt(MAX * MAX - horizontal);
			int low = Math.max(bottom, MathHelper.ceil(origin.y - reach));
			int high = Math.min(top, MathHelper.floor(origin.y + reach));
			if (low > high) continue;
			int middle = MathHelper.clamp(start.getY(), low, high);
			// Prefer the same level, then search above and below it in this column.
			for (int i = 0; i <= 2 * Math.max(high - middle, middle - low); i++) {
				int y = middle + (i % 2 == 0 ? i / 2 : -(i + 1) / 2);
				if (y < low || y > high) continue;
				feet.set(column.getX(), y, column.getZ());
				if (!world.isAir(feet) || !world.isAir(feet.up())) continue;
				BlockPos below = feet.down();
				BlockState floor = world.getBlockState(below);
				if (!floor.isOpaqueFullCube(world, below) || floor.isOf(Blocks.MAGMA_BLOCK)
						|| !floor.getFluidState().isEmpty() || world.isSkyVisible(feet)) continue;
				if (!world.isPlayerInRange(feet.getX() + 0.5, y, feet.getZ() + 0.5, 3)) return feet.toImmutable();
			}
		}
		return null;
	}
}
