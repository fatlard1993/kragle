package justfatlard.kragle.mixin;

import justfatlard.kragle.KragleTools;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nobody else brushes a glued suspicious block apart. */
@Mixin(BrushableBlockEntity.class)
abstract class BrushMixin {
	@Inject(method = "brush", at = @At("HEAD"), cancellable = true)
	private void kragle$glued(long tick, ServerLevel level, LivingEntity brusher, Direction side, ItemStack brush, CallbackInfoReturnable<Boolean> cir) {
		BrushableBlockEntity self = (BrushableBlockEntity) (Object) this;
		if (brusher instanceof Player player && KragleTools.refusesHand(level, player, self.getBlockPos())) cir.setReturnValue(false);
	}
}
