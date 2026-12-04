package justfatlard.kragle;

import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;

/**
 * Item frames and paintings in a glued area are glued with it. They hang in a block of the area, and
 * an area glues places, so one hung there later is glued too, as a block built there is.
 *
 * <p>Nobody but the glue's owners and operators takes one down, takes the item out of a frame, puts one
 * in or turns it, no blast or piston takes one, as none takes a glued block. The void and {@code /kill}
 * still end one.
 */
public final class KragleFrames {
	private KragleFrames() {}

	public static void register() {
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (!(entity instanceof BlockAttachedEntity hung) || !(level instanceof ServerLevel server)
				|| !(player instanceof ServerPlayer user)) return InteractionResult.PASS;
			return refuses(hung, server, user) ? InteractionResult.FAIL : InteractionResult.PASS;
		});
	}

	/** Whether this damage leaves the frame or painting as it is. Asked from its own hurt. */
	public static boolean refusesHurt(BlockAttachedEntity hung, ServerLevel level, DamageSource source) {
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
		Glue glue = KragleMarks.get(level).ownerOf(hung.getPos());
		if (glue == null) return false;
		if (source.is(DamageTypeTags.IS_EXPLOSION)) return true;
		// The glue's owners, by hand or by their arrow, and operators, as they may break a glued block.
		return !(source.getEntity() instanceof ServerPlayer player) || refuses(hung, level, player);
	}

	/**
	 * Whether a push or a move leaves it hanging. Anything hung on a block breaks when it is pushed or
	 * moved, and a blast pushes as well as hurts, as a piston does.
	 */
	public static boolean holds(BlockAttachedEntity hung) {
		return hung.level() instanceof ServerLevel level && KragleMarks.get(level).ownerOf(hung.getPos()) != null;
	}

	private static boolean refuses(BlockAttachedEntity hung, ServerLevel level, ServerPlayer player) {
		Glue glue = KragleMarks.get(level).ownerOf(hung.getPos());
		if (glue == null || glue.has(player.getUUID()) || Kragle.isOperator(player)) return false;
		player.sendSystemMessage(Component.translatable("kragle.refused", glue.names()).withStyle(ChatFormatting.RED), true);
		level.playSound(null, hung.getPos(), SoundEvents.SHULKER_BOX_CLOSE, SoundSource.BLOCKS, 0.5F, 1.6F);
		return true;
	}
}
