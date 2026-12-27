package me.fallenbreath.tcuhc.gen.feature;

import me.fallenbreath.tcuhc.UhcGameManager;
import me.fallenbreath.tcuhc.options.Options;
import net.minecraft.Bootstrap;
import net.minecraft.SharedConstants;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.BuiltinRegistries;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BonusChestFeatureTest {
	@BeforeAll
	static void bootstrap() {
		SharedConstants.createGameVersion();
		Bootstrap.initialize();
	}

	@AfterEach
	void tearDown() {
		UhcGameManager.instance = null;
	}

	@Test
	void structureTablesUseThe121RegistryPath() {
		for (String path : List.of("ender_pyramid/chest", "greenhouse/chest_desert", "greenhouse/chest_snow",
				"honey_workshop/chest", "plain_cottage/chest", "villain_house/chest")) {
			assertNotNull(getClass().getResource("/data/tcuhc/loot_table/" + path + ".json"), path);
		}
	}

	@Test
	@SuppressWarnings("unchecked")
	void multiplierScalesOptionalLootAndKeepsFixedItemsAndBookLimit() {
		UhcGameManager.instance = mock(UhcGameManager.class);
		Options options = mock(Options.class);
		when(UhcGameManager.instance.getOptions()).thenReturn(options);
		when(options.getOptionValue("battleType")).thenReturn(UhcGameManager.EnumBattleType.NORMAL);
		ServerWorld world = mock(ServerWorld.class);
		DynamicRegistryManager manager = mock(DynamicRegistryManager.class);
		Registry<Enchantment> registry = mock(Registry.class);
		var enchantments = BuiltinRegistries.createWrapperLookup().getWrapperOrThrow(RegistryKeys.ENCHANTMENT);
		when(world.getRegistryManager()).thenReturn(manager);
		when(manager.get(RegistryKeys.ENCHANTMENT)).thenReturn(registry);
		when(registry.entryOf(any())).thenAnswer(call -> enchantments.getOrThrow(call.<RegistryKey<Enchantment>>getArgument(0)));

		int baseline = optionalItems(world, 1);
		assertTrue(baseline > 0);
		assertEquals(0, optionalItems(world, 0));
		for (float frequency : new float[]{0.5f, 1.5f, 2, 10}) {
			assertEquals(baseline * frequency, optionalItems(world, frequency), baseline * frequency * 0.15);
		}
	}

	private static int optionalItems(ServerWorld world, float frequency) {
		Random random = Random.create(54321L);
		int items = 0;
		for (int i = 0; i < 512; i++) {
			ChestBlockEntity chest = new ChestBlockEntity(BlockPos.ORIGIN, Blocks.CHEST.getDefaultState());
			BonusChestFeature.fillBonusChest(chest, world, random, frequency);
			assertEquals(1, chest.count(Items.STICK));
			assertEquals(2, chest.count(Items.BONE));
			assertTrue(chest.count(Items.ENCHANTED_BOOK) <= 1);
			for (int slot = 0; slot < chest.size(); slot++) {
				ItemStack stack = chest.getStack(slot);
				assertTrue(stack.getCount() <= stack.getMaxCount());
				if (!stack.isOf(Items.STICK) && !stack.isOf(Items.BONE)) items += stack.getCount();
			}
		}
		return items;
	}
}
