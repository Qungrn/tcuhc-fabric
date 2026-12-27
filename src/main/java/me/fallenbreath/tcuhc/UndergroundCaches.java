package me.fallenbreath.tcuhc;

import me.fallenbreath.tcuhc.task.Task;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentLevelEntry;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.EnchantedBookItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.potion.Potion;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.component.ComponentChanges;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.potion.Potions;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.world.PersistentState;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

// The arena can be pre-generated before the operator picks a mode. Decorate loaded
// regions at match time instead of adding loot to every world's terrain generator.
public final class UndergroundCaches extends Task.TaskTimer {
	static final String STATE_KEY = "tcuhc_underground_caches_layered";
	private static final int MAX_GOLD = 5;
	private static final int SITE_ATTEMPTS = 8;
	static final int BOOK_SLOT = 22;
	static final PersistentState.Type<Visited> STATE_TYPE =
			new PersistentState.Type<>(Visited::new, (tag, registries) -> Visited.read(tag), DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
	private final ServerWorld world;
	private final Visited visited;
	private final float frequency;
	private final float merchantChance;
	private final Set<Long> checked = new HashSet<>();

	UndergroundCaches(ServerWorld world, float frequency, float merchantFrequency) {
		super(0, 5);
		this.world = world;
		this.frequency = frequency;
		this.merchantChance = merchantFrequency * 0.1F;
		this.visited = world.getPersistentStateManager().getOrCreate(STATE_TYPE, STATE_KEY);
	}

	enum Kind {
		FIRE("抗火", Potions.FIRE_RESISTANCE, Blocks.ORANGE_CONCRETE),
		STEALTH("隐身", Potions.INVISIBILITY, Blocks.PURPLE_CONCRETE),
		SPEED("速度", Potions.SWIFTNESS, Blocks.LIGHT_BLUE_CONCRETE),
		GOLD("金苹果", null, Blocks.YELLOW_CONCRETE),
		CORE("爆破弓升级", null, Blocks.LIME_CONCRETE);

		static final Kind[] POTIONS = {FIRE, STEALTH, SPEED};

		final String label;
		@Nullable final RegistryEntry<Potion> potion;
		final Block marker;

		Kind(String label, @Nullable RegistryEntry<Potion> potion, Block marker) {
			this.label = label;
			this.potion = potion;
			this.marker = marker;
		}

		ItemStack reward() {
			if (this == CORE) return ProBow.core();
			return potion == null ? new ItemStack(Items.GOLDEN_APPLE) : PotionContentsComponent.createStack(Items.POTION, potion);
		}

		void fill(ChestBlockEntity chest, ServerWorld world) {
			nameChest(chest, this);
			if (this == CORE) {
				chest.setStack(13, reward());
				chest.setStack(15, workshopReward(world.getSeed(), chest.getPos()));
			} else {
				chest.setStack(11, reward());
				chest.setStack(13, TntDeployer.create());
			}
			rollBook(chest, world);
			chest.markDirty();
		}
	}

	static void nameChest(ChestBlockEntity chest, Kind kind) {
		// Retain existing inventory and lock components when upgrading a legacy chest.
		chest.readComponents(chest.createComponentMap(), ComponentChanges.builder()
				.add(DataComponentTypes.CUSTOM_NAME, Text.literal(kind.label + "补给箱")).build());
	}

	// A separate roll per chest keeps book drops independent of room placement and other loot.
	static void rollBook(ChestBlockEntity chest, ServerWorld world) {
		Random random = new Random(world.getSeed() ^ MathHelper.hashCode(chest.getPos()) ^ 0x4B01D972E61CL);
		if (random.nextInt(3) != 0 || !chest.getStack(BOOK_SLOT).isEmpty()) return;
		// Enchantments are dynamic registry entries in 1.21.1. Resolve them in the current world.
		var pool = world.getRegistryManager().getWrapperOrThrow(RegistryKeys.ENCHANTMENT).streamEntries()
				.filter(entry -> "minecraft".equals(entry.registryKey().getValue().getNamespace())).toList();
		if (pool.isEmpty()) return;
		RegistryEntry<Enchantment> enchantment = pool.get(random.nextInt(pool.size()));
		chest.setStack(BOOK_SLOT, EnchantedBookItem.forEnchantment(new EnchantmentLevelEntry(enchantment, enchantment.value().getMaxLevel())));
		chest.markDirty();
	}

	// The same workshop gets the same roll during generation and legacy migration.
	static ItemStack workshopReward(long seed, BlockPos center) {
		return new ItemStack(new Random(seed ^ MathHelper.hashCode(center)).nextBoolean() ? Items.CHORUS_FRUIT : Items.ENDER_PEARL);
	}

	// A 32-block region has |x| < 1,000,000 even at the world limit. Give each
	// additional pair a disjoint range while retaining every original save key.
	private static long regionKey(int x, int z, int layer) {
		return ChunkPos.toLong(x + (layer << 21), z);
	}

	@Override
	public void onTimer() {
		if (!UndergroundMode.active()) {
			setCanceled();
			return;
		}
		// Always visit the original layer for legacy upgrades, even with generation off.
		int layers = Math.max(1, (int) Math.ceil(frequency));
		int budget = 3;
		for (ServerPlayerEntity player : world.getPlayers()) {
			int rx = player.getBlockX() >> 5;
			int rz = player.getBlockZ() >> 5;
			for (BlockPos region : BlockPos.iterateOutwards(new BlockPos(rx, 0, rz), 2, 0, 2)) {
				for (int layer = 0; layer < layers; layer++) {
					if (visit(region.getX(), region.getZ(), layer) && --budget == 0) return;
				}
			}
		}
	}

	private boolean visit(int x, int z, int layer) {
		long key = regionKey(x, z, layer);
		if (checked.contains(key)) return false;
		long seed = world.getSeed() ^ (x * 341873128712L + z * 132897987541L + layer * 0x9E3779B97F4A7C15L);
		Random random = new Random(seed);
		BlockPos center = site(x, z, layer, random);
		if (!world.isChunkLoaded(center)) return false;
		checked.add(key);

		if (layer == 0) {
			// The original single-level rooms used the same seed but a different Y roll.
			Random legacy = new Random(seed);
			BlockPos old = new BlockPos(coordinate(x, legacy), -26 + legacy.nextInt(5), coordinate(z, legacy));
			if (world.isChunkLoaded(old)) upgrade(old, visited.shouldGiveGold(legacy));
			if (visited.regions.contains(key) && !old.equals(center)) upgrade(center, visited.shouldGiveGold(random));
		}

		// Fractional layers roll independently for each room. Keep location and loot
		// random streams unchanged at 1x, and never reroll density on a restart.
		Random density = new Random(seed ^ 0x7F4A29D6L);
		float chance = frequency - layer;
		if (density.nextFloat() < chance && !visited.regions.contains(key)) {
			generate(x, z, layer, center, random);
		}
		if (density.nextFloat() < chance || visited.pendingRewards.contains(key) || visited.pendingFruit.contains(key)) {
			prepareWorkshop(x, z, layer, new Random(seed ^ 0x62A3D91FL));
		}
		if (layer == 0) {
			if (!visited.pendingBookChunks.isEmpty()) updateOldBooks(x, z);
			if (merchantChance > 0 && !visited.merchants.contains(key)) {
				prepareMerchant(x, z, key, new Random(seed ^ 0x79BF36A51DL));
			}
		}
		return true;
	}

	// One independent roll per region, even when chest generation is disabled or multiplied.
	private void prepareMerchant(int x, int z, long key, Random random) {
		if (random.nextFloat() >= merchantChance) return;
		for (int attempt = 0; attempt < SITE_ATTEMPTS; attempt++) {
			// The first supply room and workshop use offsets 0 and 2.
			BlockPos center = site(x, z, 1, random);
			if (!world.isChunkLoaded(center) || !canBuild(world, center)) continue;
			if (!UndergroundMerchant.build(world, center)) continue;
			visited.merchants.add(key);
			visited.markDirty();
			return;
		}
	}

	// Old rooms may have used a retry site. Inspect actual chests in the four chunks of this region.
	void updateOldBooks(int x, int z) {
		for (int cx = x * 2; cx <= x * 2 + 1; cx++) {
			for (int cz = z * 2; cz <= z * 2 + 1; cz++) {
				long chunk = ChunkPos.toLong(cx, cz);
				if (!visited.pendingBookChunks.contains(chunk) || !world.isChunkLoaded(cx, cz)) continue;
				for (BlockPos pos : world.getChunk(cx, cz).getBlockEntityPositions()) {
					BlockEntity entity = world.getBlockEntity(pos);
					if (!(entity instanceof ChestBlockEntity)) continue;
					ChestBlockEntity chest = (ChestBlockEntity) entity;
					if (hasOriginalLoot(chest)) rollBook(chest, world);
				}
				visited.pendingBookChunks.remove(chunk);
				visited.markDirty();
			}
		}
	}

	private static boolean hasOriginalLoot(ChestBlockEntity chest) {
		if (chest.getCustomName() == null) return false;
		String name = chest.getCustomName().getString();
		for (Kind kind : Kind.values()) {
			if (!name.equals(kind.label + "补给箱")) continue;
			int first = kind == Kind.CORE ? 13 : 11;
			if (!ItemStack.areEqual(chest.getStack(first), kind.reward())) return false;
			ItemStack other = chest.getStack(first + 2);
			if (kind == Kind.CORE) {
				if (!ItemStack.areEqual(other, new ItemStack(Items.ENDER_PEARL)) && !ItemStack.areEqual(other, new ItemStack(Items.CHORUS_FRUIT))) return false;
			} else if (!ItemStack.areEqual(other, TntDeployer.create())) return false;
			for (int slot = 0; slot < chest.size(); slot++) {
				if (slot != first && slot != first + 2 && !chest.getStack(slot).isEmpty()) return false;
			}
			return true;
		}
		return false;
	}

	// The workshop belongs to a different height band and does not use a potion or apple roll.
	void prepareWorkshop(int x, int z, int layer, Random random) {
		long key = regionKey(x, z, layer);
		boolean existing = visited.workshops.contains(key);
		if (existing && !visited.pendingRewards.contains(key) && !visited.pendingFruit.contains(key)) return;
		for (int attempt = 0; attempt < SITE_ATTEMPTS; attempt++) {
			BlockPos center = site(x, z, layer + 2, random);
			if (!world.isChunkLoaded(center)) continue;
			if (existing) {
				// Replay the original location rolls without rebuilding a looted or destroyed workshop.
				BlockEntity entity = world.getBlockEntity(center);
				if (!(entity instanceof ChestBlockEntity)) continue;
				ChestBlockEntity chest = (ChestBlockEntity) entity;
				if (chest.getCustomName() == null || !chest.getCustomName().getString().equals(Kind.CORE.label + "补给箱")) continue;
				upgradeWorkshop(key, center, chest);
			} else {
				if (!build(world, center, Kind.CORE)) continue;
				visited.workshops.add(key);
			}
			visited.markDirty();
			return;
		}
	}

	private void upgradeWorkshop(long key, BlockPos center, ChestBlockEntity chest) {
		ItemStack reward = chest.getStack(15);
		if (visited.pendingFruit.remove(key)) {
			// Only replace the old marked reward in place. The core or book may already be gone.
			if (!reward.isOf(Items.HEART_OF_THE_SEA) || reward.getCount() != 1 || !UndergroundItems.marked(reward, "TcUhcEscapeStone")) return;
			chest.setStack(15, new ItemStack(Items.CHORUS_FRUIT));
		} else {
			// Only the earliest core-only version can legitimately have an empty reward slot.
			visited.pendingRewards.remove(key);
			boolean coreOnly = visited.pendingPearls.remove(key);
			if (!ItemStack.areEqual(chest.getStack(13), ProBow.core())) return;
			if (coreOnly ? !reward.isEmpty() : !ItemStack.areEqual(reward, new ItemStack(Items.ENDER_PEARL))) return;
			for (int slot = 0; slot < chest.size(); slot++) {
				if (slot != 13 && slot != 15 && !chest.getStack(slot).isEmpty()) return;
			}
			chest.setStack(15, workshopReward(world.getSeed(), center));
		}
		chest.markDirty();
	}

	private BlockPos site(int x, int z, int bandOffset, Random random) {
		return new BlockPos(coordinate(x, random), cacheHeight(x + bandOffset, z, world.getSeed(), random), coordinate(z, random));
	}

	boolean generate(int x, int z, int layer, BlockPos center, Random random) {
		// Select loot once, so blocked spots do not multiply the rare drop chance.
		Kind kind = visited.shouldGiveGold(random) ? Kind.GOLD : Kind.POTIONS[random.nextInt(Kind.POTIONS.length)];
		for (int attempt = 0; attempt < SITE_ATTEMPTS; attempt++) {
			if (attempt != 0) center = site(x, z, layer, random);
			if (!world.isChunkLoaded(center) || !build(world, center, kind)) continue;
			visited.regions.add(regionKey(x, z, layer));
			visited.record(kind);
			return true;
		}
		return false;
	}

	// Upgrade only the exact original loot layout. Never refill a looted chest or touch player storage.
	void upgrade(BlockPos center, boolean gold) {
		BlockEntity entity = world.getBlockEntity(center);
		if (!(entity instanceof ChestBlockEntity)) return;
		ChestBlockEntity chest = (ChestBlockEntity) entity;
		if (chest.getCustomName() == null) return;
		for (Kind kind : Kind.POTIONS) {
			if (!chest.getCustomName().getString().equals(kind.label + "补给箱")) continue;
			ItemStack potion = kind.reward();
			if (!ItemStack.areEqual(chest.getStack(11), potion) || !ItemStack.areEqual(chest.getStack(15), potion)
					|| !ItemStack.areEqual(chest.getStack(13), TntDeployer.create())) return;
			for (int slot = 0; slot < chest.size(); slot++) {
				if (slot != 11 && slot != 13 && slot != 15 && !chest.getStack(slot).isEmpty()) return;
			}
			chest.setStack(15, ItemStack.EMPTY);
			if (gold && visited.goldCount < MAX_GOLD) {
				nameChest(chest, Kind.GOLD);
				chest.setStack(11, Kind.GOLD.reward());
				for (int dx = -2; dx <= 2; dx += 4) {
					for (int dz = -2; dz <= 2; dz += 4) {
						for (int dy = 0; dy < 3; dy++) {
							BlockPos pos = center.add(dx, dy, dz);
							if (world.getBlockState(pos).isOf(kind.marker)) world.setBlockState(pos, Kind.GOLD.marker.getDefaultState());
						}
					}
				}
				visited.record(Kind.GOLD);
			} else {
				visited.record(kind);
			}
			chest.markDirty();
			return;
		}
	}

	// Neighboring regions use different depth bands. Loot type is rolled independently.
	static int cacheHeight(int x, int z, long seed, Random random) {
		int band = Math.floorMod(x + 2 * z + Long.hashCode(seed), 4);
		return -56 + 24 * band + random.nextInt(20);
	}

	private static int coordinate(int region, Random random) {
		return region * 32 + random.nextInt(2) * 16 + 3 + random.nextInt(10);
	}

	private static boolean canBuild(ServerWorld world, BlockPos center) {
		BlockPos min = center.add(-2, -1, -2);
		BlockPos max = center.add(2, 3, 2);
		if (!world.getWorldBorder().contains(min) || !world.getWorldBorder().contains(max)) return false;
		Box bounds = Box.enclosing(min, max);
		for (ServerPlayerEntity player : world.getPlayers()) {
			if (player.getBoundingBox().intersects(bounds)) return false;
		}
		for (BlockPos pos : BlockPos.iterate(min, max)) {
			if (!UndergroundMode.canExcavate(world, pos)) return false;
		}
		// A later chest layer must not entomb a merchant in an existing stall.
		return world.getEntitiesByClass(VillagerEntity.class, bounds, villager -> true).isEmpty();
	}

	static boolean build(ServerWorld world, BlockPos center, Kind kind) {
		if (!canBuild(world, center)) return false;
		BlockPos min = center.add(-2, -1, -2);
		BlockPos max = center.add(2, 3, 2);
		// Open archways face all four directions so a cave can expose the colored pillars.
		for (BlockPos pos : BlockPos.iterate(min, max)) {
			int x = Math.abs(pos.getX() - center.getX());
			int z = Math.abs(pos.getZ() - center.getZ());
			int y = pos.getY() - center.getY();
			Block block;
			if (y == 3 && x == 0 && z == 0) block = Blocks.SEA_LANTERN;
			else if (kind == Kind.CORE && y == 3) block = Blocks.AMETHYST_BLOCK;
			else if (kind == Kind.CORE && y == -1) block = Blocks.CHISELED_DEEPSLATE;
			else if (y == 3 || y == -1) block = Blocks.DEEPSLATE_BRICKS;
			else if (x == 2 && z == 2) block = kind.marker;
			else if (y == 2 && (x == 2 || z == 2)) block = Blocks.POLISHED_DEEPSLATE;
			else block = Blocks.AIR;
			world.setBlockState(pos.toImmutable(), block.getDefaultState(), Block.NOTIFY_LISTENERS);
		}
		if (kind == Kind.CORE) world.setBlockState(center.north(), Blocks.CRAFTING_TABLE.getDefaultState());
		world.setBlockState(center, Blocks.CHEST.getDefaultState());
		BlockEntity entity = world.getBlockEntity(center);
		if (!(entity instanceof ChestBlockEntity)) return false;
		kind.fill((ChestBlockEntity) entity, world);
		return true;
	}

	static final class Visited extends PersistentState {
		final Set<Long> regions = new HashSet<>();
		final Set<Long> workshops = new HashSet<>();
		final Set<Long> merchants = new HashSet<>();
		final Set<Long> pendingPearls = new HashSet<>();
		final Set<Long> pendingRewards = new HashSet<>();
		final Set<Long> pendingFruit = new HashSet<>();
		final Set<Long> pendingBookChunks = new HashSet<>();

		int goldCount;
		int eligibleCount;

		boolean shouldGiveGold(Random random) {
			if (goldCount >= MAX_GOLD) return false;
			return (goldCount == 0 && eligibleCount >= 9) || random.nextInt(50) == 0;
		}

		void record(Kind kind) {
			eligibleCount++;
			if (kind == Kind.GOLD) goldCount++;
			markDirty();
		}

		static Visited read(NbtCompound tag) {
			Visited state = new Visited();
			state.goldCount = tag.getInt("GoldCount");
			state.eligibleCount = tag.getInt("EligibleCount");
			for (long key : tag.getLongArray("Regions")) state.regions.add(key);
			for (long key : tag.getLongArray("Workshops")) state.workshops.add(key);
			for (long key : tag.getLongArray("Merchants")) state.merchants.add(key);
			if (tag.contains("PendingPearls")) {
				for (long key : tag.getLongArray("PendingPearls")) state.pendingPearls.add(key);
			} else {
				state.pendingPearls.addAll(state.workshops);
			}
			if (tag.contains("PendingRewards")) {
				for (long key : tag.getLongArray("PendingRewards")) state.pendingRewards.add(key);
			} else {
				state.pendingRewards.addAll(state.workshops);
			}
			if (tag.contains("PendingFruit")) {
				for (long key : tag.getLongArray("PendingFruit")) state.pendingFruit.add(key);
			} else {
				state.pendingFruit.addAll(state.workshops);
				state.pendingFruit.removeAll(state.pendingRewards);
			}
			if (tag.contains("PendingBookChunks")) {
				for (long key : tag.getLongArray("PendingBookChunks")) state.pendingBookChunks.add(key);
			} else {
				Set<Long> oldRegions = new HashSet<>(state.regions);
				oldRegions.addAll(state.workshops);
				for (long region : oldRegions) {
					int cx = ChunkPos.getPackedX(region) * 2, cz = ChunkPos.getPackedZ(region) * 2;
					for (int i = 0; i < 4; i++) state.pendingBookChunks.add(ChunkPos.toLong(cx + i % 2, cz + i / 2));
				}
			}
			return state;
		}

		@Override
		public NbtCompound writeNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registries) {
			tag.putInt("GoldCount", goldCount);
			tag.putInt("EligibleCount", eligibleCount);
			tag.putLongArray("Regions", regions.stream().mapToLong(Long::longValue).toArray());
			tag.putLongArray("Workshops", workshops.stream().mapToLong(Long::longValue).toArray());
			tag.putLongArray("Merchants", merchants.stream().mapToLong(Long::longValue).toArray());
			tag.putLongArray("PendingPearls", pendingPearls.stream().mapToLong(Long::longValue).toArray());
			tag.putLongArray("PendingRewards", pendingRewards.stream().mapToLong(Long::longValue).toArray());
			tag.putLongArray("PendingFruit", pendingFruit.stream().mapToLong(Long::longValue).toArray());
			tag.putLongArray("PendingBookChunks", pendingBookChunks.stream().mapToLong(Long::longValue).toArray());
			return tag;
		}
	}
}
