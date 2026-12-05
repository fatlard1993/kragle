package justfatlard.kragle.mixin;

import justfatlard.kragle.KragleWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TntBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Glued TNT is lit by nobody else's flint and steel. Redstone lights it still, since nobody else can
 * put redstone against glue; fire burns no glued block, so fire cannot.
 */
@Mixin(TntBlock.class)
abstract class TntMixin {
	@Inject(method = "prime(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)Z",
		at = @At("HEAD"), cancellable = true)
	private static void kragle$glued(Level level, BlockPos pos, LivingEntity igniter, ItemStack with, CallbackInfoReturnable<Boolean> cir) {
		if (igniter != null && KragleWorld.holds(level, pos, igniter)) cir.setReturnValue(false);
	}
}
