package justfatlard.kragle.mixin;

import justfatlard.kragle.KragleTools;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.CandleCakeBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Anyone may have a slice of a glued cake, but nobody else the last, which would leave no cake, nor
 * the first of a candle cake, which takes its candle off.
 */
@Mixin(CakeBlock.class)
abstract class CakeEatMixin {
	@Inject(method = "eat", at = @At("HEAD"), cancellable = true)
	private static void kragle$glued(LevelAccessor accessor, BlockPos pos, BlockState state, Player player, CallbackInfoReturnable<InteractionResult> cir) {
		if (!(accessor instanceof Level level)) return;
		boolean last = state.getValue(CakeBlock.BITES) == CakeBlock.MAX_BITES;
		boolean candle = level.getBlockState(pos).getBlock() instanceof CandleCakeBlock;
		if ((last || candle) && KragleTools.refusesHand(level, player, pos)) cir.setReturnValue(InteractionResult.FAIL);
	}
}
