package justfatlard.kragle.mixin;

import justfatlard.kragle.KragleFrames;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.decoration.ItemFrame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** An item frame in a glued area: its own hurt takes the item out before it ever breaks. */
@Mixin(ItemFrame.class)
abstract class ItemFrameHurtMixin {
	@Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
	private void kragle$glued(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
		if (KragleFrames.refusesHurt((ItemFrame) (Object) this, level, source)) cir.setReturnValue(false);
	}
}
