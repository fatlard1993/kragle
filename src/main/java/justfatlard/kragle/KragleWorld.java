package justfatlard.kragle;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;

/**
 * What the world itself may not do to glue: mobs that take, eat, trample or smash blocks, things that
 * fall, projectiles, pistons and dispensers. The mixins ask here; the rules are all in this file.
 *
 * <p>A mob answers to nobody, so it touches no glue. A projectile or a boat answers to whoever shot or
 * steers it, and touches what they may. A machine works on glue only when it is glued the same, so an
 * owner's piston door inside their area opens while a stranger's piston outside it pushes nothing in.
 *
 * <p>Left alone on purpose: villagers harvesting and replanting glued crops, which is a farm working,
 * and anything that only changes a glued block's state, such as bees growing a crop or a fox eating
 * berries, as glue holds a block in place and not as it is.
 */
public final class KragleWorld {
	private KragleWorld() {}

	public static Glue glueAt(Level level, BlockPos pos) {
		return level instanceof ServerLevel server ? KragleMarks.get(server).ownerOf(pos) : null;
	}

	/** Whether glue holds this block against a mob, or anything else that answers to nobody. */
	public static boolean holds(LevelReader level, BlockPos pos) {
		return level instanceof ServerLevel server && KragleMarks.get(server).isGlued(pos);
	}

	/** Whether glue holds this block against what this entity does, judged by whoever it answers to. */
	public static boolean holds(Level level, BlockPos pos, Entity cause) {
		if (!(level instanceof ServerLevel server)) return false;
		KragleMarks marks = KragleMarks.get(server);
		if (!marks.isGlued(pos)) return false;
		ServerPlayer player = answersTo(cause);
		return player == null || !Kragle.mayTouch(server, player, pos);
	}

	/** Whether a machine at {@code machine} may work on {@code target}: unglued, or glued as the machine is. */
	public static boolean mayWork(Level level, BlockPos machine, BlockPos target) {
		Glue glue = glueAt(level, target);
		return glue == null || glue.sameOwners(glueAt(level, machine));
	}

	private static ServerPlayer answersTo(Entity cause) {
		if (cause instanceof ServerPlayer player) return player;
		if (cause instanceof Projectile projectile) return projectile.getOwner() instanceof ServerPlayer owner ? owner : null;
		if (cause != null && cause.getControllingPassenger() instanceof ServerPlayer driver) return driver;
		return null;
	}
}
