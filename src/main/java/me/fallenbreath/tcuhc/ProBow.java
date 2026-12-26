package me.fallenbreath.tcuhc;

import me.fallenbreath.tcuhc.task.Task;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public final class ProBow {
	private static final String CORE = "TcUhcBowCore";
	private static final String BRANCH = "TcUhcProBow";
	static final String PRO_ARROW = "tcuhc.pro_arrow";
	private static final int INTERVAL = 4;
	private static final double SPREAD = Math.toRadians(12);

	public enum Branch {
		BURST("三连发", "每隔 0.2 秒沿原方向射出一箭，共三箭"),
		SPREAD("多重射击", "左、中、右同时射出三箭");

		final String label;
		final String description;

		Branch(String label, String description) {
			this.label = label;
			this.description = description;
		}
	}

	private ProBow() {}

	public static ItemStack core() {
		ItemStack stack = new ItemStack(Items.AMETHYST_SHARD);
		stack.getOrCreateNbt().putBoolean(CORE, true);
		stack.setCustomName(new LiteralText("爆破弓升级核心"));
		addLore(stack, "在工作台中央放弓，另放三枚核心", "三连发：左列或右列竖放", "多重射击：上排或下排横放");
		return stack;
	}

	private static void addLore(ItemStack stack, String... lines) {
		NbtList lore = stack.getOrCreateSubNbt("display").getList("Lore", NbtElement.STRING_TYPE);
		for (String line : lines) lore.add(NbtString.of(Text.Serializer.toJson(new LiteralText(line))));
		stack.getOrCreateSubNbt("display").put("Lore", lore);
	}

	public static boolean isCore(ItemStack stack) {
		return stack.isOf(Items.AMETHYST_SHARD) && stack.hasNbt() && stack.getNbt().getBoolean(CORE);
	}

	public static boolean canUpgrade(ItemStack bow) {
		return bow.isOf(Items.BOW) && (!bow.hasNbt() || !bow.getNbt().contains(BRANCH));
	}

	public static ItemStack upgrade(ItemStack bow, Branch branch) {
		ItemStack result = bow.copy();
		result.setCount(1);
		result.getOrCreateNbt().putBoolean(UndergroundMode.BOW, true);
		result.getOrCreateNbt().putString(BRANCH, branch.name());
		result.setCustomName(new LiteralText("爆炸弓 Pro Max · " + branch.label));
		addLore(result, branch.description, "每箭命中岩壁开辟 3×3 的通道");
		return result;
	}

	// Called only for the vanilla shot. Follow-up arrows never run BowItem.onStoppedUsing.
	public static void fire(ItemStack bow, PersistentProjectileEntity first, ServerPlayerEntity shooter) {
		UndergroundMode.markArrow(bow, first);
		if (!UndergroundMode.isTunnelArrow(first) || !bow.hasNbt()) return;
		String branch = bow.getNbt().getString(BRANCH);
		boolean burst = Branch.BURST.name().equals(branch);
		if (!burst && !Branch.SPREAD.name().equals(branch)) return;
		first.addScoreboardTag(PRO_ARROW);
		World world = shooter.getWorld();
		Vec3d velocity = first.getVelocity();
		if (burst) {
			UhcGameManager.instance.addTask(new Task.TaskTimer(INTERVAL, INTERVAL) {
				private int remaining = 2;

				@Override
				public void onTimer() {
					if (!UndergroundMode.active() || !shooter.isAlive() || shooter.isSpectator()
							|| shooter.isDisconnected() || shooter.isRemoved() || shooter.getWorld() != world) {
						setCanceled();
						return;
					}
					shoot(world, shooter, velocity);
					world.playSound(null, shooter.getX(), shooter.getY(), shooter.getZ(),
							SoundEvents.ENTITY_ARROW_SHOOT, SoundCategory.PLAYERS, 1.0F, 1.0F);
					if (--remaining == 0) setCanceled();
				}
			});
		} else {
			// Fan in the aiming plane even when firing straight up or down a shaft.
			Vec3d side = new Vec3d(velocity.z, 0, -velocity.x);
			if (side.lengthSquared() < 1.0E-8) side = new Vec3d(1, 0, 0);
			Vec3d offset = side.normalize().multiply(velocity.length() * Math.sin(SPREAD));
			Vec3d forward = velocity.multiply(Math.cos(SPREAD));
			shoot(world, shooter, forward.add(offset));
			shoot(world, shooter, forward.subtract(offset));
		}
	}

	private static void shoot(World world, ServerPlayerEntity shooter, Vec3d velocity) {
		ArrowEntity extra = new ArrowEntity(world, shooter);
		extra.pickupType = PersistentProjectileEntity.PickupPermission.DISALLOWED;
		extra.addScoreboardTag(UndergroundMode.ARROW);
		extra.addScoreboardTag(PRO_ARROW);
		extra.setVelocity(velocity.x, velocity.y, velocity.z, (float) velocity.length(), 0.0F);
		world.spawnEntity(extra);
	}
}
