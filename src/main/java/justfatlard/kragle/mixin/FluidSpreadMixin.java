package justfatlard.kragle.mixin;

import justfatlard.kragle.KragleGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.LavaFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Water or lava about to flow into the next place; lava's own spread, which turns water to stone, as well. */
@Mixin({FlowingFluid.class, LavaFluid.class})
abstract class FluidSpreadMixin {
	@Inject(method = "spreadTo", at = @At("HEAD"), cancellable = true)
	private void kragle$intoGlue(LevelAccessor level, BlockPos into, BlockState state, Direction way, FluidState fluid, CallbackInfo ci) {
		if (KragleGuard.stopsFlow(level, into, way)) ci.cancel();
	}
}
