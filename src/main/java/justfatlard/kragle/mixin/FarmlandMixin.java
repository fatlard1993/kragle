package justfatlard.kragle.mixin;

import com.llamalad7.mixinextras.injector.WrapWithCondition;
import justfatlard.kragle.KragleWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Glued farmland is not trampled to dirt by anyone not allowed to touch it. */
@Mixin(FarmlandBlock.class)
abstract class FarmlandMixin {
	@WrapWithCondition(method = "fallOn", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/block/FarmlandBlock;turnToBaseBlock(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V"))
	private boolean kragle$farmland(FarmlandBlock self, Entity entity, BlockState state, Level level, BlockPos pos) {
		return !KragleWorld.holds(level, pos, entity);
	}
}
