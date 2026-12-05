package justfatlard.kragle.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import justfatlard.kragle.KragleWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The Wither, hurt, breaks out through blocks around it, but not glued ones. */
@Mixin(targets = {"net.minecraft.world.entity.boss.wither.WitherBoss"})
abstract class WitherMixin {
	@WrapOperation(method = "customServerAiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;destroyBlock(Lnet/minecraft/core/BlockPos;ZLnet/minecraft/world/entity/Entity;)Z"))
	private boolean kragle$glued(ServerLevel level, BlockPos pos, boolean drop, Entity breaker, Operation<Boolean> original) {
		return !KragleWorld.holds(level, pos, breaker) && original.call(level, pos, drop, breaker);
	}
}
