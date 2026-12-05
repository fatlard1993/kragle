package justfatlard.kragle;

import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * What nobody else's tools do to glue. An axe stripping a glued log, a hoe tilling glued grass, a
 * shovel making a path, bone meal, honeycomb, flint and steel, a spawn egg on a glued spawner: any item
 * used on a glued block by anyone who may not touch it does nothing, but what is in
 * {@code #kragle:works_on_glue}, uses that leave the block as it was, such as a lead on a fence or a
 * minecart on a rail.
 *
 * <p>A block's own answer to an item is mostly using it, as a chest is used: a jukebox, a cauldron, a
 * composter, a flower pot. Those stay open to anyone. The ones that remake the block are closed: shears
 * carving a pumpkin, a candle on a cake, dye, ink or wax on a sign, and the sign's own editor; so is a
 * brush on a glued suspicious block, which takes it apart.
 *
 * <p>What a glued display block shows is closed the same way, as taking it is taking the block apart:
 * a lectern's book, a chiseled bookshelf's books, a jukebox's disc, a flower pot's plant, a cake's last
 * slice and a candle cake's candle. Putting things in, reading, a slice of cake, stay open; so do
 * chests and every other container, which glue does not lock.
 *
 * <p>A glued mob is the same: nobody else's {@code #kragle:refused_on_glued_mobs} item, a lead, a name
 * tag, a bucket, shears or dye, works on it.
 */
public final class KragleTools {
	private KragleTools() {}

	public static final TagKey<Item> WORKS_ON_GLUE = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(Main.MOD_ID, "works_on_glue"));
	public static final TagKey<Item> REFUSED_ON_GLUED_MOBS = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(Main.MOD_ID, "refused_on_glued_mobs"));

	public static void register() {
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (!(entity instanceof LivingEntity mob) || !player.getItemInHand(hand).is(REFUSED_ON_GLUED_MOBS)) return InteractionResult.PASS;
			Glue glue = KragleMobs.ownerOf(mob);
			if (glue == null) return InteractionResult.PASS;
			if (!(player instanceof ServerPlayer user)) return InteractionResult.FAIL;
			if (glue.has(user.getUUID()) || Kragle.isOperator(user)) return InteractionResult.PASS;
			refuse(user, glue, mob.blockPosition());
			return InteractionResult.FAIL;
		});
	}

	/** Whether this item, used on this block, is refused: placing is asked about elsewhere, with its own answer. */
	public static boolean refusesTool(Level level, Player player, BlockPos pos, ItemStack held) {
		if (held.getItem() instanceof BlockItem || held.is(WORKS_ON_GLUE)) return false;
		return refusesHand(level, player, pos);
	}

	/** Whether glue on this block keeps this player's hand off it, telling them so when it does. */
	public static boolean refusesHand(Level level, Player player, BlockPos pos) {
		if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer user)) return false;
		Glue glue = KragleMarks.get(server).ownerOf(pos);
		if (glue == null || Kragle.mayTouch(server, user, pos)) return false;
		refuse(user, glue, pos);
		return true;
	}

	private static void refuse(ServerPlayer player, Glue glue, BlockPos pos) {
		player.sendSystemMessage(Component.translatable("kragle.refused", glue.names()).withStyle(ChatFormatting.RED), true);
		player.level().playSound(null, pos, SoundEvents.SHULKER_BOX_CLOSE, SoundSource.BLOCKS, 0.5F, 1.6F);
		// The client may have shown the item used already: a stripped log, a spent bone meal.
		player.containerMenu.sendAllDataToRemote();
	}
}
