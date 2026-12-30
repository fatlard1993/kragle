package justfatlard.kragle;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import com.mojang.math.Transformation;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import net.minecraft.world.item.Items;
/**
 * The show for {@code /kragle}: a Kragle the size of the area falls out of the sky, neck first, bursts
 * where it lands, and the glue washes out across the area in a ring. {@code /unkragle} gets a quieter
 * one: the glue lifting off as smoke.
 *
 * <p>Only a show. The glue is already on when the bottle starts to fall, so a server stopping mid-fall
 * loses nothing but the bottle, and a bottle read back from disk is a stray and is dropped on sight.
 */
final class Bottle {
	private Bottle() {}

	private static final String TAG = "kragle_falling_bottle";
	private static final int FALL_TICKS = 24;
	private static final int RIPPLE_TICKS = 14;
	private static final int DROP_HEIGHT = 56;
	/** Columns the splash lands on, at most: enough to cover an area, few enough to send. */
	private static final int SPLASH_COLUMNS = 400;
	/**
	 * How many blocks tall the bottle is drawn at a scale of one: an item display draws an item half a
	 * block across, and the bottle's picture fills 13 of its 16 rows.
	 */
	private static final double DRAWN = 0.5 * 13 / 16;

	private static final class Drop {
		final ServerLevel level;
		final Display.ItemDisplay bottle;
		final double x, z, ground, scale;
		final Splash splash;
		final double reach;
		int age;

		Drop(ServerLevel level, Display.ItemDisplay bottle, double x, double z, double ground, double scale, Splash splash) {
			this.level = level;
			this.bottle = bottle;
			this.x = x;
			this.z = z;
			this.ground = ground;
			this.scale = scale;
			this.splash = splash;
			this.reach = splash.spots().isEmpty() ? 0 : splash.spots().getLast().distance();
		}

		/** Where the display stands with the neck on the ground: its origin is the picture's middle. */
		double landed() {
			return this.ground + this.scale * DRAWN / 2;
		}
	}

	private record Spot(double x, double y, double z, double distance) {}

	/** Columns {@code step} apart, nearest the middle first. */
	private record Splash(List<Spot> spots, int step) {}

	private static final List<Drop> drops = new ArrayList<>();
	/** Bottles read back from disk, taken away at the end of the tick: not while the world is still taking them in. */
	private static final List<Entity> strays = new ArrayList<>();

	static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(Bottle::tick);
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof Display.ItemDisplay && entity.entityTags().contains(TAG)
				&& drops.stream().noneMatch(drop -> drop.bottle == entity)) strays.add(entity);
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			strays.forEach(Entity::discard);
			strays.clear();
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			for (Drop drop : drops) drop.bottle.discard();
			drops.clear();
			strays.clear();
		});
	}

	static void drop(ServerLevel level, Box box) {
		double x = (box.minX() + box.maxX() + 1) / 2.0, z = (box.minZ() + box.maxZ() + 1) / 2.0;
		int bx = Mth.floor(x), bz = Mth.floor(z);
		// Nobody is near enough to see an area whose middle is not loaded.
		if (!level.hasChunk(bx >> 4, bz >> 4)) return;

		double ground = surface(level, box, bx, bz);
		// Bigger than the area is wide, so it reads as giant from anywhere it can be seen.
		double scale = Math.clamp((Math.max(box.maxX() - box.minX(), box.maxZ() - box.minZ()) + 1) * 3, 16, 128);

		Display.ItemDisplay bottle = new Display.ItemDisplay(EntityTypes.ITEM_DISPLAY, level);
		bottle.setPos(x, ground + DROP_HEIGHT + scale * DRAWN, z);
		bottle.getSlot(0).set(new ItemStack(Main.KRAGLE));
		bottle.setItemTransform(ItemDisplayContext.NONE);
		bottle.setBillboardConstraints(Display.BillboardConstraints.VERTICAL);
		bottle.setPosRotInterpolationDuration(2);
		bottle.setViewRange(4F);
		// Neck down and a little askew, as a thing thrown rather than set down.
		bottle.setTransformation(new Transformation(new Vector3f(0, 0, 0),
			new Quaternionf().rotateZ((float) Math.toRadians(165)), new Vector3f((float) scale), null));
		bottle.addTag(TAG);

		Drop drop = new Drop(level, bottle, x, z, ground, scale, splash(level, box, x, z));
		drops.add(drop);
		level.addFreshEntity(bottle);
		level.playSound(null, x, ground + DROP_HEIGHT / 2.0, z, SoundEvents.ELYTRA_FLYING, SoundSource.BLOCKS, 3F, 1.6F);
	}

	/** The glue lifting off: smoke rising over the area, and the sound of honey letting go. */
	static void dissolve(ServerLevel level, Box box) {
		double x = (box.minX() + box.maxX() + 1) / 2.0, z = (box.minZ() + box.maxZ() + 1) / 2.0;
		if (!level.hasChunk(Mth.floor(x) >> 4, Mth.floor(z) >> 4)) return;
		Splash splash = splash(level, box, x, z);
		double spread = splash.step() * 0.4;
		for (Spot spot : splash.spots()) {
			level.sendParticles(ParticleTypes.WHITE_SMOKE, true, true, spot.x(), spot.y() + 0.2, spot.z(), 4, spread, 0.1, spread, 0.04);
		}
		level.playSound(null, x, surface(level, box, Mth.floor(x), Mth.floor(z)), z, SoundEvents.HONEY_BLOCK.breakSound().orElseThrow().value(), SoundSource.BLOCKS, 3F, 0.6F);
	}

	private static void tick(ServerLevel level) {
		if (drops.isEmpty()) return;
		Iterator<Drop> each = drops.iterator();
		while (each.hasNext()) {
			Drop drop = each.next();
			if (drop.level != level) continue;
			drop.age++;
			if (drop.age < FALL_TICKS) {
				// Falling as things fall: slow at the top, fastest as it hits.
				double t = (double) drop.age / FALL_TICKS;
				drop.bottle.setPos(drop.x, drop.landed() + (DROP_HEIGHT + drop.scale * DRAWN / 2) * (1 - t * t), drop.z);
			} else if (drop.age == FALL_TICKS) {
				drop.bottle.discard();
				burst(drop);
			} else {
				ripple(drop, drop.age - FALL_TICKS);
				if (drop.age - FALL_TICKS >= RIPPLE_TICKS) each.remove();
			}
		}
	}

	private static void burst(Drop drop) {
		ServerLevel level = drop.level;
		double y = drop.ground;
		level.playSound(null, drop.x, y, drop.z, SoundEvents.GLASS.breakSound().orElseThrow().value(), SoundSource.BLOCKS, 6F, 0.5F);
		level.playSound(null, drop.x, y, drop.z, Kragle.SLAM, SoundSource.BLOCKS, 3F, 1F);
		level.playSound(null, drop.x, y, drop.z, SoundEvents.HONEY_BLOCK.placeSound().orElseThrow().value(), SoundSource.BLOCKS, 6F, 0.5F);
		double spread = drop.scale * DRAWN / 2;
		level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, true, true, drop.x, y + 1, drop.z, 1, 0, 0, 0, 0);
		level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, Main.KRAGLE), true, true,
			drop.x, y + 1, drop.z, 120, spread, spread / 2, spread, 0.35);
		level.sendParticles(ParticleTypes.WHITE_SMOKE, true, true, drop.x, y + 0.5, drop.z, 60, spread, 0.4, spread, 0.08);
	}

	/** The glue washing out from where it landed, one ring a tick, to the edges of the area. */
	private static void ripple(Drop drop, int tick) {
		double from = drop.reach * (tick - 1) / RIPPLE_TICKS, to = drop.reach * tick / RIPPLE_TICKS;
		ParticleOptions glob = new ItemParticleOption(ParticleTypes.ITEM, Items.SNOWBALL);
		double spread = drop.splash.step() * 0.4;
		for (Spot spot : drop.splash.spots()) {
			if (spot.distance() < from) continue;
			if (spot.distance() > to && tick < RIPPLE_TICKS) break;
			drop.level.sendParticles(glob, true, true, spot.x(), spot.y() + 0.1, spot.z(), 10, spread, 0.05, spread, 0.03);
			drop.level.sendParticles(ParticleTypes.WHITE_SMOKE, true, true, spot.x(), spot.y() + 0.1, spot.z(), 2, spread, 0.05, spread, 0.01);
		}
		if (tick % 4 == 0) {
			drop.level.playSound(null, drop.x, drop.ground, drop.z, SoundEvents.SLIME_BLOCK.fallSound().orElseThrow().value(), SoundSource.BLOCKS, 2F, 0.7F + tick * 0.03F);
		}
	}

	/** Where the splash lands: a spread of columns over the area, nearest the middle first. */
	private static Splash splash(ServerLevel level, Box box, double x, double z) {
		long columns = (long) (box.maxX() - box.minX() + 1) * (box.maxZ() - box.minZ() + 1);
		int step = (int) Math.max(1, Math.ceil(Math.sqrt((double) columns / SPLASH_COLUMNS)));
		List<Spot> spots = new ArrayList<>();
		for (int sx = box.minX(); sx <= box.maxX(); sx += step) {
			for (int sz = box.minZ(); sz <= box.maxZ(); sz += step) {
				if (!level.hasChunk(sx >> 4, sz >> 4)) continue;
				double cx = sx + 0.5, cz = sz + 0.5;
				spots.add(new Spot(cx, surface(level, box, sx, sz), cz, Math.hypot(cx - x, cz - z)));
			}
		}
		spots.sort(Comparator.comparingDouble(Spot::distance));
		return new Splash(spots, step);
	}

	/** The top of the ground in this column, kept inside the box: a box underground splashes on its own top. */
	private static int surface(ServerLevel level, Box box, int x, int z) {
		return Math.clamp(level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), box.minY(), box.maxY() + 1);
	}

	/** For the gametest: bottles still falling or splashing. */
	static int falling() {
		return drops.size();
	}
}
