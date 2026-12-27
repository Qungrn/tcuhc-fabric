package me.fallenbreath.tcuhc;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

final class UndergroundItems {
	private UndergroundItems() {}

	static void mark(ItemStack stack, String marker) {
		NbtComponent.set(DataComponentTypes.CUSTOM_DATA, stack, tag -> tag.putBoolean(marker, true));
	}

	static boolean marked(ItemStack stack, String marker) {
		NbtComponent data = stack.get(DataComponentTypes.CUSTOM_DATA);
		return data != null && data.contains(marker) && data.copyNbt().getBoolean(marker);
	}

	static void describe(ItemStack stack, String name, String... lines) {
		stack.set(DataComponentTypes.CUSTOM_NAME, Text.literal(name));
		if (lines.length == 0) return;
		LoreComponent lore = stack.getOrDefault(DataComponentTypes.LORE, LoreComponent.DEFAULT);
		for (String line : lines) lore = lore.with(Text.literal(line));
		stack.set(DataComponentTypes.LORE, lore);
	}
}
