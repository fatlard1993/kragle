package justfatlard.kragle.mixin;

import justfatlard.kragle.KragleWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A dispenser facing glue does nothing to it unless glued the same: no bucket emptied or filled, no
 * TNT lit, no block set down or sheared or carved. It clicks, as one with nothing to give.
 */
@Mixin(DispenserBlock.class)
abstract class DispenserMixin {
	@Inject(method = "dispenseFrom", at = @At("HEAD"), cancellable = true)
	private void kragle$facingGlue(ServerLevel level, BlockState state, BlockPos pos, CallbackInfo ci) {
		if (KragleWorld.mayWork(level, pos, pos.relative(state.getValue(DispenserBlock.FACING)))) return;
		level.levelEvent(LevelEvent.SOUND_DISPENSER_FAIL, pos, 0);
		ci.cancel();
	}
}
