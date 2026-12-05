package justfatlard.kragle.mixin;

import justfatlard.kragle.KragleTools;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.LecternMenu;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Anyone may read the book on a glued lectern; nobody else takes it. */
@Mixin(LecternMenu.class)
abstract class LecternTakeMixin {
	@Shadow @Final private Container lectern;

	@Inject(method = "clickMenuButton", at = @At("HEAD"), cancellable = true)
	private void kragle$glued(Player player, int button, CallbackInfoReturnable<Boolean> cir) {
		if (button != LecternMenu.BUTTON_TAKE_BOOK || !(this.lectern instanceof LecternBookAccess access)) return;
		LecternBlockEntity stand = access.kragle$lectern();
		if (stand.getLevel() != null && KragleTools.refusesHand(stand.getLevel(), player, stand.getBlockPos())) cir.setReturnValue(false);
	}
}
