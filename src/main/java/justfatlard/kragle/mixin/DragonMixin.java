package justfatlard.kragle.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import justfatlard.kragle.KragleWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The dragon flies through blocks, but not glued ones. */
@Mixin(targets = "net.minecraft.world.entity.boss.enderdragon.EnderDragon")
abstract class DragonMixin {
	@WrapOperation(method = "checkWalls", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/server/level/ServerLevel;removeBlock(Lnet/minecraft/core/BlockPos;Z)Z"))
	private boolean kragle$glued(ServerLevel level, BlockPos pos, boolean moved, Operation<Boolean> original) {
		return !KragleWorld.holds(level, pos) && original.call(level, pos, moved);
	}
}
