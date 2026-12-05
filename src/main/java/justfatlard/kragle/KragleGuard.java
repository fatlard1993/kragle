package justfatlard.kragle;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * What glued means when somebody tries to take the block anyway.
 *
 * <p>Breaking is refused and said out loud, with the name of whoever glued it, because a block
 * that simply will not break and says nothing reads as a bug rather than as somebody's.
 *
 * <p>Explosions are the other half, and the half that matters: a rule that only stops a
 * pickaxe is a rule that anybody gets round with one block of TNT.
 *
 * <p>Nor does anybody else build onto glue: no block goes down in a glued place, or against a glued
 * block, but by the glue's owners and operators. A wall of somebody else's built flush against a
 * glued door, or a chest dropped in a glued area that its own placer could then never take back, is
 * the glue being used against its owner. What an owner builds onto their own glue takes it instead.
 * A bucket of water or lava is put down by the same rule, and one is not filled from a glued place
 * either.
 *
 * <p>Water and lava are the way round all of that, so neither flows into glue from outside it, and
 * fire, lava's other way in, burns no glued block.
 */
public final class KragleGuard {
	private KragleGuard() {}

	public static void register() {
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
			if (!(level instanceof ServerLevel server)) return true;
			if (!(player instanceof ServerPlayer breaker)) return true;

			Glue owner = KragleMarks.get(server).ownerOf(pos);
			if (owner == null || Kragle.mayTouch(server, breaker, pos)) return true;

			breaker.sendSystemMessage(Component.translatable("kragle.refused", owner.names())
				.withStyle(ChatFormatting.RED), true);
			server.playSound(null, pos, SoundEvents.SHULKER_BOX_CLOSE, SoundSource.BLOCKS, 0.5F, 1.6F);
			return false;
		});

		// A block that is gone is not glued any more. The owner broke it, or an operator did;
		// either way the mark outliving the block would glue whatever is built there next.
		// An area's glue is on the place, so it stays for what is built there next.
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
			if (level instanceof ServerLevel server) KragleMarks.get(server).forget(pos);
		});
	}

	/** Whether this block, about to be put down, would go in or against glue its placer may not touch. */
	public static boolean refusesPlacing(BlockPlaceContext context) {
		return context.getLevel() instanceof ServerLevel level && context.getPlayer() instanceof ServerPlayer placer
			&& refusesPlacing(level, placer, context.getClickedPos());
	}

	/** Whether a block or a bucket of water or lava put down here would go in or against glue its placer may not touch. */
	public static boolean refusesPlacing(ServerLevel level, ServerPlayer placer, BlockPos pos) {
		KragleMarks marks = KragleMarks.get(level);
		if (marks.count() == 0) return false;
		Glue blocking = theirs(level, marks, placer, pos);
		for (Direction side : Direction.values()) {
			if (blocking != null) break;
			blocking = theirs(level, marks, placer, pos.relative(side));
		}
		if (blocking == null) return false;
		placer.sendSystemMessage(Component.translatable("kragle.no_building", blocking.names())
			.withStyle(ChatFormatting.RED), true);
		// The client put the block down already and spent the item; show it neither happened.
		placer.containerMenu.sendAllDataToRemote();
		return true;
	}

	/**
	 * A block a player just put down against glue they may touch is glued with it, so building onto a
	 * glued house adds to what is glued. The face it was put against is asked first; inside an area the
	 * area already holds it.
	 */
	public static void inherit(BlockPlaceContext context) {
		if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer placer)) return;
		KragleMarks marks = KragleMarks.get(level);
		if (marks.count() == 0) return;
		BlockPos pos = context.getClickedPos();
		if (marks.isGlued(pos) || level.getBlockState(pos).isAir()) return;
		Glue glue = touchable(level, marks, placer, pos.relative(context.getClickedFace().getOpposite()));
		for (Direction side : Direction.values()) {
			if (glue != null) break;
			glue = touchable(level, marks, placer, pos.relative(side));
		}
		if (glue == null) return;
		marks.glue(pos, glue);
		level.sendParticles(ParticleTypes.WHITE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 4, 0.3, 0.3, 0.3, 0.005);
	}

	private static Glue touchable(ServerLevel level, KragleMarks marks, ServerPlayer player, BlockPos pos) {
		Glue glue = marks.ownerOf(pos);
		return glue != null && Kragle.mayTouch(level, player, pos) ? glue : null;
	}

	/** Whether filling a bucket here would take water or lava out of a glued place its filler may not touch. */
	public static boolean refusesDraining(ServerLevel level, ServerPlayer player, BlockPos pos) {
		Glue glue = KragleMarks.get(level).ownerOf(pos);
		if (glue == null || Kragle.mayTouch(level, player, pos)) return false;
		player.sendSystemMessage(Component.translatable("kragle.refused", glue.names()).withStyle(ChatFormatting.RED), true);
		player.containerMenu.sendAllDataToRemote();
		return true;
	}

	/**
	 * Whether water or lava flowing from one place into the next is stopped there: it flows into a glued
	 * place only from a place with the same glue, so an owner's fountain runs inside their area while
	 * nobody's flood washes out what is glued, and no lava turns glued water to stone.
	 */
	public static boolean stopsFlow(LevelAccessor accessor, BlockPos into, Direction way) {
		if (!(accessor instanceof ServerLevel level)) return false;
		KragleMarks marks = KragleMarks.get(level);
		if (marks.count() == 0) return false;
		Glue glue = marks.ownerOf(into);
		return glue != null && !glue.sameOwners(marks.ownerOf(into.relative(way.getOpposite())));
	}

	/** Whether fire leaves this block standing: no fire takes a glued block, as no blast does. */
	public static boolean fireproof(Level level, BlockPos pos) {
		return level instanceof ServerLevel server && KragleMarks.get(server).isGlued(pos);
	}

	private static Glue theirs(ServerLevel level, KragleMarks marks, ServerPlayer player, BlockPos pos) {
		Glue glue = marks.ownerOf(pos);
		return glue == null || Kragle.mayTouch(level, player, pos) ? null : glue;
	}
}
