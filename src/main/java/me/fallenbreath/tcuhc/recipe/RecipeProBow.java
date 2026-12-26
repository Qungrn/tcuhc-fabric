package me.fallenbreath.tcuhc.recipe;

import me.fallenbreath.tcuhc.ProBow;
import me.fallenbreath.tcuhc.UndergroundMode;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.SpecialCraftingRecipe;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

public class RecipeProBow extends SpecialCraftingRecipe {
	public RecipeProBow(Identifier id) {
		super(id);
	}

	private ProBow.Branch branch(CraftingInventory inv) {
		if (!UndergroundMode.active() || !fits(inv.getWidth(), inv.getHeight()) || !ProBow.canUpgrade(inv.getStack(4))) return null;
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

	@Override
	public boolean matches(CraftingInventory inv, World world) {
		return branch(inv) != null;
	}

	@Override
	public ItemStack craft(CraftingInventory inv) {
		ProBow.Branch branch = branch(inv);
		return branch == null ? ItemStack.EMPTY : ProBow.upgrade(inv.getStack(4), branch);
	}

	@Override
	public boolean fits(int width, int height) {
		return width == 3 && height == 3;
	}

	@Override
	public RecipeSerializer<?> getSerializer() {
		return UhcRecipeSerializer.PRO_BOW;
	}
}
