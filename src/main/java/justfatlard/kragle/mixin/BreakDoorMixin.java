package justfatlard.kragle.mixin;

import justfatlard.kragle.KragleWorld;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.BreakDoorGoal;
import net.minecraft.world.entity.ai.goal.DoorInteractGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A zombie does not set about breaking down a glued door. */
@Mixin(BreakDoorGoal.class)
abstract class BreakDoorMixin extends DoorInteractGoal {
	private BreakDoorMixin(Mob mob) {
		super(mob);
	}

	@Inject(method = {"canUse", "canContinueToUse"}, at = @At("RETURN"), cancellable = true)
	private void kragle$gluedDoor(CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ() && KragleWorld.holds(this.mob.level(), this.doorPos)) cir.setReturnValue(false);
	}
}
