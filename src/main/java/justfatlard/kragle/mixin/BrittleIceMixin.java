package justfatlard.kragle.mixin;

import justfatlard.kragle.KragleWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BrittleIceBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Glued brittle ice does not crack under anyone not allowed to touch it. */
@Mixin(BrittleIceBlock.class)
abstract class BrittleIceMixin {
	@Inject(method = "stepOn", at = @At("HEAD"), cancellable = true)
	private void kragle$brittleIce(Level level, BlockPos pos, BlockState state, Entity entity, CallbackInfo ci) {
		if (KragleWorld.holds(level, pos, entity)) ci.cancel();
	}
}
