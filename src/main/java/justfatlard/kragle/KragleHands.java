package justfatlard.kragle;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What other mods let a click take off a block or remake it by, kept on a glued one as the game's own
 * are. Block tags name the blocks, so another mod's block joins by a line of data.
 *
 * <p>Two places, since a mod answers a click in one of two: the block itself, which is asked last, and
 * a listener ahead of every block, which has to be got in front of.
 */
public final class KragleHands {
	private KragleHands() {}

	/** An empty hand takes what is in it: a camera's film, a potted plant. */
	public static final TagKey<Block> EMPTIED_BY_HAND = tag("emptied_by_hand");
	/** As that, sneaking: a mixing desk's disc, what a toy holds. */
	public static final TagKey<Block> EMPTIED_SNEAKING = tag("emptied_sneaking");
	/** A sneaking empty hand turns it into something else: a rail's bend, a fence standing alone. */
	public static final TagKey<Block> REMADE_SNEAKING = tag("remade_sneaking");
	/** Shears used sneaking give its plant another shape. */
	public static final TagKey<Block> RESHAPED_BY_SHEARS = tag("reshaped_by_shears");
	/** Anything held changes what it is, a block as well as a tool: a head on a spawner. */
	public static final TagKey<Block> REMADE_BY_ITEMS = tag("remade_by_items");

	private static TagKey<Block> tag(String path) {
		return TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(Main.MOD_ID, path));
	}

	public static void register() {
		Identifier first = Identifier.fromNamespaceAndPath(Main.MOD_ID, "first");
		UseBlockCallback.EVENT.addPhaseOrdering(first, Event.DEFAULT_PHASE);
		UseBlockCallback.EVENT.register(first, (player, level, hand, hit) -> {
			BlockPos pos = hit.getBlockPos();
			return remakes(level.getBlockState(pos), player, player.getItemInHand(hand), hand) && KragleTools.refusesHand(level, player, pos)
				? InteractionResult.FAIL : InteractionResult.PASS;
		});
	}

	private static boolean remakes(BlockState state, Player player, ItemStack held, InteractionHand hand) {
		boolean sneaking = player.isSecondaryUseActive();
		if (held.isEmpty()) {
			if (hand != InteractionHand.MAIN_HAND) return false;
			return state.is(EMPTIED_BY_HAND) || sneaking && state.is(REMADE_SNEAKING);
		}
		if (sneaking) return held.is(Items.SHEARS) && state.is(RESHAPED_BY_SHEARS);
		return held.getItem() instanceof BlockItem && state.is(REMADE_BY_ITEMS);
	}

	/** Whether a block's answer to a hand would take what is in it, or its last slice, and this hand is not to have it. */
	public static boolean refusesTaking(BlockState state, Level level, Player player, BlockPos pos) {
		boolean lastSlice = !(state.getBlock() instanceof CakeBlock) && state.hasProperty(CakeBlock.BITES) && state.getValue(CakeBlock.BITES) == CakeBlock.MAX_BITES;
		boolean takes = lastSlice || state.is(EMPTIED_BY_HAND) || player.isSecondaryUseActive() && state.is(EMPTIED_SNEAKING);
		return takes && KragleTools.refusesHand(level, player, pos);
	}
}
