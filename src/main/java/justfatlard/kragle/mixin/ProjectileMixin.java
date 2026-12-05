package justfatlard.kragle.mixin;

import justfatlard.kragle.KragleWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Every block a projectile can break or set off asks this first: TNT, decorated pots, chorus flowers,
 * dripstone. Glued, it answers for whoever shot it.
 */
@Mixin(Projectile.class)
abstract class ProjectileMixin {
	@Inject(method = "mayInteract", at = @At("RETURN"), cancellable = true)
	private void kragle$glued(ServerLevel level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ() && KragleWorld.holds(level, pos, (Projectile) (Object) this)) cir.setReturnValue(false);
	}
}
