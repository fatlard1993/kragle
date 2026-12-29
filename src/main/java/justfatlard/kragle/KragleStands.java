package justfatlard.kragle;

import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.decoration.ArmorStand;

/**
 * An armor stand is a display, as an item frame is: glued by a bottle or standing in a glued area, what
 * it wears comes off, goes on and changes places for its glue's owners and operators only, and nothing
 * else breaks it. The void and {@code /kill} still end one.
 */
public final class KragleStands {
	private KragleStands() {}

	public static void register() {
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
			entity instanceof ArmorStand stand && level instanceof ServerLevel server && player instanceof ServerPlayer user
				&& refuses(stand, server, user) ? InteractionResult.FAIL : InteractionResult.PASS);
	}

	/** The area's glue before a bottle's: anyone may have put a bottle on a stand in somebody else's area. */
	private static Glue ownerOf(ArmorStand stand, ServerLevel level) {
		Glue area = KragleMarks.get(level).ownerOf(stand.blockPosition());
		return area == null ? KragleMobs.ownerOf(stand) : area;
	}

	public static boolean refusesHurt(ArmorStand stand, ServerLevel level, DamageSource source) {
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || ownerOf(stand, level) == null) return false;
		return !(source.getEntity() instanceof ServerPlayer player) || refuses(stand, level, player);
	}

	private static boolean refuses(ArmorStand stand, ServerLevel level, ServerPlayer player) {
		Glue glue = ownerOf(stand, level);
		if (glue == null || glue.has(player.getUUID()) || Kragle.isOperator(player)) return false;
		player.sendSystemMessage(Component.translatable("kragle.refused", glue.names()).withStyle(ChatFormatting.RED), true);
		level.playSound(null, stand.blockPosition(), Kragle.HELD, SoundSource.BLOCKS, 1.0F, 1.0F);
		player.containerMenu.sendAllDataToRemote();
		return true;
	}
}
