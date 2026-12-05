package justfatlard.kragle.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import justfatlard.kragle.KragleWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Sand, gravel or an anvil lands in no glued place it did not fall from, so it cannot crush a glued
 * torch or flower; it drops as an item instead, as on any place it cannot land.
 */
@Mixin(FallingBlockEntity.class)
abstract class FallingBlockMixin {
	@WrapOperation(method = "tick", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/Level;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
	private boolean kragle$landing(Level level, BlockPos pos, BlockState state, Operation<Boolean> original) {
		FallingBlockEntity self = (FallingBlockEntity) (Object) this;
		return KragleWorld.mayWork(level, self.getStartPos(), pos) && original.call(level, pos, state);
	}
}
