package justfatlard.kragle.mixin;

import justfatlard.kragle.KragleWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FrogspawnBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Glued frogspawn is not broken by what swims through it. */
@Mixin(FrogspawnBlock.class)
abstract class FrogspawnMixin {
	@Inject(method = "destroyBlock", at = @At("HEAD"), cancellable = true)
	private void kragle$frogspawn(Level level, BlockPos pos, CallbackInfo ci) {
		if (KragleWorld.holds(level, pos)) ci.cancel();
	}
}
