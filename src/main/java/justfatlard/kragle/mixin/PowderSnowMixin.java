package justfatlard.kragle.mixin;

import justfatlard.kragle.KragleWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.PowderSnowBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Glued powder snow is not melted by what burns in it, unless that answers to someone who may touch it. */
@Mixin(PowderSnowBlock.class)
abstract class PowderSnowMixin {
	@Inject(method = "lambda$entityInside$0", at = @At("HEAD"), cancellable = true)
	private static void kragle$snow(Level level, BlockPos pos, Entity entity, CallbackInfo ci) {
		if (KragleWorld.holds(level, pos, entity)) ci.cancel();
	}
}
