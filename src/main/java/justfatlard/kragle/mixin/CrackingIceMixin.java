package justfatlard.kragle.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import justfatlard.kragle.KragleWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CrackingIceBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Brittle ice that gives way cracks the ice beside it, and glue holds that ice too: otherwise a
 * stranger walking the unglued ice next to a glued floor would crack the floor from its edge.
 */
@Mixin(CrackingIceBlock.class)
abstract class CrackingIceMixin {
	@WrapOperation(method = "propagateMelting", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/CrackingIceBlock;slightlyMelt(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Z"))
	private boolean kragle$spreadCrack(CrackingIceBlock self, BlockState state, Level level, BlockPos pos, Operation<Boolean> original) {
		// Reported as not melted, so vanilla schedules the neighbour a tick, which does nothing to it
		if (KragleWorld.holds(level, pos)) return false;
		return original.call(self, state, level, pos);
	}
}
