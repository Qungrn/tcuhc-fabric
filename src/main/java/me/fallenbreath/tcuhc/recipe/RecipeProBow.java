package me.fallenbreath.tcuhc.recipe;

import me.fallenbreath.tcuhc.ProBow;
import me.fallenbreath.tcuhc.UndergroundMode;
import net.minecraft.inventory.RecipeInputInventory;
import net.minecraft.item.ItemStack;

// Read the full grid. Vanilla 1.21.1 trims empty edges from CraftingRecipeInput,
// which would lose the difference between an outer row and a shifted pattern.
public final class RecipeProBow {
	private RecipeProBow() {}

	private static ProBow.Branch branch(RecipeInputInventory inv) {
		if (!UndergroundMode.active() || inv.getWidth() != 3 || inv.getHeight() != 3 || !ProBow.canUpgrade(inv.getStack(4))) return null;
		int mask = 0;
		for (int slot = 0; slot < 9; slot++) {
			ItemStack stack = inv.getStack(slot);
			if (slot == 4 || stack.isEmpty()) continue;
			if (!ProBow.isCore(stack)) return null;
			mask |= 1 << slot;
		}
		if (mask == 0b001_001_001 || mask == 0b100_100_100) return ProBow.Branch.BURST;
		if (mask == 0b000_000_111 || mask == 0b111_000_000) return ProBow.Branch.SPREAD;
		return null;
	}

	public static ItemStack craft(RecipeInputInventory inv) {
		ProBow.Branch branch = branch(inv);
		return branch == null ? ItemStack.EMPTY : ProBow.upgrade(inv.getStack(4), branch);
	}
}
