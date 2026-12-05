package justfatlard.kragle.mixin;

import justfatlard.kragle.KragleWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** An Enderman sets down what it carries nowhere glued. */
@Mixin(targets = "net.minecraft.world.entity.monster.Enderman$EndermanLeaveBlockGoal")
abstract class EndermanLeaveMixin {
	@Inject(method = "canPlaceBlock", at = @At("RETURN"), cancellable = true)
	private void kragle$notInGlue(Level level, BlockPos pos, BlockState carried, BlockState there, BlockState below, BlockPos belowPos,
			CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ() && KragleWorld.holds(level, pos)) cir.setReturnValue(false);
	}
}
