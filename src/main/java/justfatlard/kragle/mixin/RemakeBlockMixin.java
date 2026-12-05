package justfatlard.kragle.mixin;

import justfatlard.kragle.KragleTools;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.PumpkinBlock;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The blocks whose answer to an item remakes them: shears carve a pumpkin, a candle makes a cake a
 * candle cake, dye, ink or wax change a sign. Glued, and in nobody else's hand, the block answers as
 * to an empty hand: a cake is eaten, a sign's click runs.
 */
@Mixin({PumpkinBlock.class, CakeBlock.class, SignBlock.class})
abstract class RemakeBlockMixin {
	@Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
	private void kragle$glued(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
			BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
		if (!stack.isEmpty() && KragleTools.refusesHand(level, player, pos)) cir.setReturnValue(InteractionResult.TRY_WITH_EMPTY_HAND);
	}
}
