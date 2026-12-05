package justfatlard.kragle.mixin;

import justfatlard.kragle.KragleWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TurtleEggBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Glued turtle eggs are not crushed by anyone not allowed to touch them. */
@Mixin(TurtleEggBlock.class)
abstract class TurtleEggMixin {
	@Inject(method = "destroyEgg", at = @At("HEAD"), cancellable = true)
	private void kragle$eggs(Level level, BlockState state, BlockPos pos, Entity entity, int chance, CallbackInfo ci) {
		if (KragleWorld.holds(level, pos, entity)) ci.cancel();
	}
}
