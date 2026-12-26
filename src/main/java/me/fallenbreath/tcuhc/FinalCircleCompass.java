package me.fallenbreath.tcuhc;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LodestoneTrackerComponent;
import net.minecraft.util.math.GlobalPos;
import java.util.Optional;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

public final class FinalCircleCompass {
	private static final String MARKER = "TcUhcFinalCompass";

	private FinalCircleCompass() {}

	static ItemStack create(BlockPos target) {
		ItemStack stack = new ItemStack(Items.COMPASS);
		UndergroundItems.mark(stack, MARKER);
		bind(stack, target);
		return stack;
	}

	public static boolean matches(ItemStack stack) {
		return stack.isOf(Items.COMPASS) && UndergroundItems.marked(stack, MARKER);
	}

	private static void bind(ItemStack stack, BlockPos target) {
		// Virtual lodestone, independent of the enemy compass and of any real block.
		LodestoneTrackerComponent tracker = new LodestoneTrackerComponent(Optional.of(GlobalPos.create(World.OVERWORLD, target)), false);
		if (!tracker.equals(stack.get(DataComponentTypes.LODESTONE_TRACKER))) {
			stack.set(DataComponentTypes.LODESTONE_TRACKER, tracker);
			UndergroundItems.describe(stack, "终圈指南针");
		}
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
		bind(held, target);
		int distance = (int) Math.round(Math.hypot(player.getX() - target.getX(), player.getZ() - target.getZ()));
		int descent = MathHelper.ceil(player.getY() - UndergroundMode.FINAL_MAX_Y);
		String height = descent > 0 ? "还需下降 " + descent + " 格" : "已到终圈高度";
		player.sendMessage(Text.literal("距终圈中心 " + distance + " 格  |  " + height), true);
	}
}
