package me.fallenbreath.tcuhc;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FireworksComponent;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOfferList;
import net.minecraft.village.TradedItem;

import java.util.List;

final class UndergroundMerchant {
	private UndergroundMerchant() {}

	static TradeOfferList offers() {
		ItemStack rockets = new ItemStack(Items.FIREWORK_ROCKET, 3);
		rockets.set(DataComponentTypes.FIREWORKS, new FireworksComponent(1, List.of()));
		TradeOfferList offers = new TradeOfferList();
		offers.add(new TradeOffer(new TradedItem(Items.COBBLESTONE, 24), new ItemStack(Items.OAK_LOG), 10000, 0, 0.0F));
		offers.add(new TradeOffer(new TradedItem(Items.DIAMOND, 32), new ItemStack(Items.ELYTRA), 10000, 0, 0.0F));
		offers.add(new TradeOffer(new TradedItem(Items.COBBLESTONE, 64), rockets, 10000, 0, 0.0F));
		offers.add(new TradeOffer(new TradedItem(Items.DIAMOND, 10), new ItemStack(Items.TRIDENT), 10000, 0, 0.0F));
		return offers;
	}

	static boolean build(ServerWorld world, BlockPos center) {
		VillagerEntity merchant = new VillagerEntity(EntityType.VILLAGER, world);
		merchant.setCustomName(Text.literal("地下商人"));
		merchant.addCommandTag("tcuhc.underground_merchant");
		merchant.setPersistent();
		merchant.setAiDisabled(true);
		merchant.setInvulnerable(true);
		merchant.refreshPositionAndAngles(center.getX() + 0.5, center.getY(), center.getZ() + 0.5, 0, 0);
		merchant.setOffers(offers());
		// If the server rejects the entity, leave the site intact for another attempt.
		if (!world.spawnEntity(merchant)) return false;

		for (BlockPos pos : BlockPos.iterate(center.add(-2, -1, -2), center.add(2, 3, 2))) {
			int x = Math.abs(pos.getX() - center.getX());
			int y = pos.getY() - center.getY();
			int z = Math.abs(pos.getZ() - center.getZ());
			Block block;
			if (y == -1) block = Blocks.POLISHED_BLACKSTONE_BRICKS;
			else if (y == 3 && x == 0 && z == 0) block = Blocks.SEA_LANTERN;
			else if (y == 3 || (y == 2 && (x == 2 || z == 2))) block = x == 1 ? Blocks.WHITE_CONCRETE : Blocks.RED_CONCRETE;
			else if (x == 2 && z == 2) block = Blocks.RED_CONCRETE;
			else if (y == 0 && Math.max(x, z) == 1) block = Blocks.POLISHED_BLACKSTONE_BRICKS;
			else block = Blocks.AIR;
			world.setBlockState(pos.toImmutable(), block.getDefaultState(), Block.NOTIFY_LISTENERS);
		}
		return true;
	}
}
