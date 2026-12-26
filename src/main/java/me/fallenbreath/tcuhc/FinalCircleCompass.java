package me.fallenbreath.tcuhc;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.CompassItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.LiteralText;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

public final class FinalCircleCompass {
	private static final String MARKER = "TcUhcFinalCompass";

	private FinalCircleCompass() {}

	static ItemStack create(BlockPos target) {
		ItemStack stack = new ItemStack(Items.COMPASS);
		stack.getOrCreateNbt().putBoolean(MARKER, true);
		bind(stack, target);
		return stack;
	}

	private static boolean matches(ItemStack stack) {
		return stack.isOf(Items.COMPASS) && stack.hasNbt() && stack.getNbt().getBoolean(MARKER);
	}

	private static void bind(ItemStack stack, BlockPos target) {
		NbtCompound tag = stack.getOrCreateNbt();
		// A virtual lodestone keeps the needle independent of spawn and enemy tracking.
		tag.put(CompassItem.LODESTONE_POS_KEY, NbtHelper.fromBlockPos(target));
		tag.putString(CompassItem.LODESTONE_DIMENSION_KEY, World.OVERWORLD.getValue().toString());
		tag.putBoolean(CompassItem.LODESTONE_TRACKED_KEY, false);
		stack.setCustomName(new LiteralText("终圈指南针"));
	}

	static void restore(ServerPlayerEntity player, BlockPos target) {
		PlayerInventory inventory = player.getInventory();
		for (int i = 0; i < inventory.size(); i++) {
			if (matches(inventory.getStack(i))) return;
		}
		player.giveItemStack(create(target));
	}

	public static void guide(ServerPlayerEntity player, BlockPos target) {
		ItemStack held = player.getMainHandStack();
		if (!matches(held)) held = player.getOffHandStack();
		if (!matches(held)) return;

		// Also bind test items given by command and repair compasses linked to another lodestone.
		NbtCompound tag = held.getNbt();
		if (!target.equals(NbtHelper.toBlockPos(tag.getCompound(CompassItem.LODESTONE_POS_KEY)))
				|| tag.getBoolean(CompassItem.LODESTONE_TRACKED_KEY)
				|| !World.OVERWORLD.getValue().toString().equals(tag.getString(CompassItem.LODESTONE_DIMENSION_KEY))) {
			bind(held, target);
		}
		int distance = (int) Math.round(Math.hypot(player.getX() - target.getX(), player.getZ() - target.getZ()));
		int descent = MathHelper.ceil(player.getY() - UndergroundMode.FINAL_MAX_Y);
		String height = descent > 0 ? "还需下降 " + descent + " 格" : "已到终圈高度";
		player.sendMessage(new LiteralText("距终圈中心 " + distance + " 格  |  " + height), true);
	}
}
