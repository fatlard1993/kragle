package justfatlard.kragle.mixin;

import justfatlard.kragle.KragleWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A rabbit raiding a garden leaves glued carrots in the ground. */
@Mixin(targets = "net.minecraft.world.entity.animal.rabbit.Rabbit$RaidGardenGoal")
abstract class RabbitRaidMixin {
	@Inject(method = "isValidTarget", at = @At("RETURN"), cancellable = true)
	private void kragle$glued(LevelReader level, BlockPos farmland, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ() && (KragleWorld.holds(level, farmland) || KragleWorld.holds(level, farmland.above()))) cir.setReturnValue(false);
	}
}
