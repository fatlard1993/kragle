package justfatlard.kragle.mixin;

import justfatlard.kragle.KragleGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FireBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fire about to burn a block away, or light it if it is TNT. */
@Mixin(FireBlock.class)
abstract class FireBurnMixin {
	@Inject(method = "checkBurnOut", at = @At("HEAD"), cancellable = true)
	private void kragle$glued(Level level, BlockPos pos, int chance, RandomSource random, int age, CallbackInfo ci) {
		if (KragleGuard.fireproof(level, pos)) ci.cancel();
	}
}
