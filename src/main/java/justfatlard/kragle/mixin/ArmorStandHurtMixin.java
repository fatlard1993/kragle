package justfatlard.kragle.mixin;

import justfatlard.kragle.KragleStands;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.decoration.ArmorStand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** An armor stand answers a blow itself, before anything that guards other living things is asked. */
@Mixin(ArmorStand.class)
abstract class ArmorStandHurtMixin {
	@Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
	private void kragle$glued(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
		if (KragleStands.refusesHurt((ArmorStand) (Object) this, level, source)) cir.setReturnValue(false);
	}
}
