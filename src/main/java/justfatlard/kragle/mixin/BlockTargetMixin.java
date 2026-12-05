package justfatlard.kragle.mixin;

import justfatlard.kragle.KragleWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.RemoveBlockGoal;
import net.minecraft.world.level.LevelReader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A zombie looking for turtle eggs to trample passes over glued ones. */
@Mixin(RemoveBlockGoal.class)
abstract class BlockTargetMixin {
	@Inject(method = "isValidTarget", at = @At("RETURN"), cancellable = true)
	private void kragle$glued(LevelReader level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ() && KragleWorld.holds(level, pos)) cir.setReturnValue(false);
	}
}
