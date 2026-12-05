package justfatlard.kragle.mixin;

import justfatlard.kragle.KragleTools;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Anyone may plant an empty glued flower pot; nobody else takes the plant out of a full one. */
@Mixin(FlowerPotBlock.class)
abstract class FlowerPotTakeMixin {
	@Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
	private void kragle$withItem(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
			BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
		if (planted() && KragleTools.refusesHand(level, player, pos)) cir.setReturnValue(InteractionResult.FAIL);
	}

	@Inject(method = "useWithoutItem", at = @At("HEAD"), cancellable = true)
	private void kragle$emptyHand(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
		if (planted() && KragleTools.refusesHand(level, player, pos)) cir.setReturnValue(InteractionResult.FAIL);
	}

	private boolean planted() {
		return ((FlowerPotBlock) (Object) this).getPotted() != Blocks.AIR;
	}
}
