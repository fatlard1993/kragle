package justfatlard.kragle.mixin;

import justfatlard.kragle.KragleWorld;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.EatBlockGoal;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A sheep does not graze glued grass down to dirt. */
@Mixin(EatBlockGoal.class)
abstract class GrazeMixin {
	@Shadow @Final private Mob mob;
	@Shadow @Final private Level level;

	@Inject(method = "canUse", at = @At("RETURN"), cancellable = true)
	private void kragle$glued(CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ() && (KragleWorld.holds(this.level, this.mob.blockPosition())
			|| KragleWorld.holds(this.level, this.mob.blockPosition().below()))) cir.setReturnValue(false);
	}
}
