package justfatlard.kragle.mixin;

import justfatlard.kragle.KragleFrames;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;

/** A painting, or anything else hung on a block, in a glued area: hurt, pushed or moved. */
@Mixin(BlockAttachedEntity.class)
abstract class HangingHurtMixin {
	@Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
	private void kragle$glued(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
		if (KragleFrames.refusesHurt((BlockAttachedEntity) (Object) this, level, source)) cir.setReturnValue(false);
	}

	@Inject(method = "push(DDD)V", at = @At("HEAD"), cancellable = true)
	private void kragle$gluedPush(double x, double y, double z, CallbackInfo ci) {
		if (KragleFrames.holds((BlockAttachedEntity) (Object) this)) ci.cancel();
	}

	@Inject(method = "move", at = @At("HEAD"), cancellable = true)
	private void kragle$gluedMove(MoverType type, Vec3 delta, CallbackInfo ci) {
		if (KragleFrames.holds((BlockAttachedEntity) (Object) this)) ci.cancel();
	}
}
