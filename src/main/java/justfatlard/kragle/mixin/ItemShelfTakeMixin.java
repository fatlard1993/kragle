package justfatlard.kragle.mixin;

import java.util.List;
import justfatlard.kragle.KragleTools;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ShelfBlock;
import net.minecraft.world.level.block.entity.ShelfBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Anyone may set an item in an empty place on a glued shelf; nobody else takes or swaps one out. A
 * powered shelf trades a whole hotbar with every shelf joined to it, so the glued ones among those answer too.
 */
@Mixin(ShelfBlock.class)
abstract class ItemShelfTakeMixin {
	@Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
	private void kragle$glued(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
			BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
		if (level.isClientSide()) return;
		ShelfBlock shelf = (ShelfBlock) (Object) this;
		boolean powered = state.getValue(ShelfBlock.POWERED);
		var slot = shelf.getHitSlot(hit, state.getValue(ShelfBlock.FACING));
		if (slot.isEmpty()) return;
		for (BlockPos each : powered ? shelf.getAllBlocksConnectedTo(level, pos) : List.of(pos)) {
			if (!(level.getBlockEntity(each) instanceof ShelfBlockEntity shown)) continue;
			boolean taken = powered ? !shown.isEmpty() : !shown.getItem(slot.getAsInt()).isEmpty();
			if (taken && KragleTools.refusesHand(level, player, each)) {
				cir.setReturnValue(InteractionResult.FAIL);
				return;
			}
		}
	}
}
