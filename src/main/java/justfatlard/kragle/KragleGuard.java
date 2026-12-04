package justfatlard.kragle;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
 * the glue being used against its owner.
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
		if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer placer)) return false;
		KragleMarks marks = KragleMarks.get(level);
		if (marks.count() == 0) return false;
		BlockPos pos = context.getClickedPos();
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

	private static Glue theirs(ServerLevel level, KragleMarks marks, ServerPlayer player, BlockPos pos) {
		Glue glue = marks.ownerOf(pos);
		return glue == null || Kragle.mayTouch(level, player, pos) ? null : glue;
	}
}
