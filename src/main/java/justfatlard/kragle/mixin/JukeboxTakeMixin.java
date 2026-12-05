package justfatlard.kragle.mixin;

import justfatlard.kragle.KragleTools;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.JukeboxBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Anyone may put a disc in a glued jukebox; nobody else takes one out. */
@Mixin(JukeboxBlock.class)
abstract class JukeboxTakeMixin {
	@Inject(method = "useWithoutItem", at = @At("HEAD"), cancellable = true)
	private void kragle$glued(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
		if (state.getValue(JukeboxBlock.HAS_RECORD) && KragleTools.refusesHand(level, player, pos)) cir.setReturnValue(InteractionResult.FAIL);
	}
}
