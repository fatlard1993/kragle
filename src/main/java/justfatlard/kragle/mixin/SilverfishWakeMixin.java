package justfatlard.kragle.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import justfatlard.kragle.KragleWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A silverfish calling its friends out of the stone breaks no glued block to let them out. */
@Mixin(targets = {"net.minecraft.world.entity.monster.Silverfish$SilverfishWakeUpFriendsGoal"})
abstract class SilverfishWakeMixin {
	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;destroyBlock(Lnet/minecraft/core/BlockPos;ZLnet/minecraft/world/entity/Entity;)Z"))
	private boolean kragle$glued(Level level, BlockPos pos, boolean drop, Entity breaker, Operation<Boolean> original) {
		return !KragleWorld.holds(level, pos, breaker) && original.call(level, pos, drop, breaker);
	}
}
