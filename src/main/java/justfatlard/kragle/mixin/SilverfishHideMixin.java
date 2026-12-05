package justfatlard.kragle.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import justfatlard.kragle.KragleWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A silverfish finds no room to hide in glued stone. */
@Mixin(targets = "net.minecraft.world.entity.monster.Silverfish$SilverfishMergeWithStoneGoal")
abstract class SilverfishHideMixin {
	@WrapOperation(method = "canUse", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
	private BlockState kragle$looking(Level level, BlockPos pos, Operation<BlockState> original) {
		return KragleWorld.holds(level, pos) ? Blocks.AIR.defaultBlockState() : original.call(level, pos);
	}

	@WrapOperation(method = "start", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/LevelAccessor;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
	private BlockState kragle$hiding(LevelAccessor level, BlockPos pos, Operation<BlockState> original) {
		return KragleWorld.holds(level, pos) ? Blocks.AIR.defaultBlockState() : original.call(level, pos);
	}
}
