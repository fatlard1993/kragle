package justfatlard.kragle.mixin;

import justfatlard.kragle.KragleTools;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Nobody else opens a glued sign to rewrite it. */
@Mixin(SignBlock.class)
abstract class SignEditMixin {
	@Inject(method = "openTextEdit", at = @At("HEAD"), cancellable = true)
	private void kragle$glued(Player player, SignBlockEntity sign, SignTextSlot slot, CallbackInfo ci) {
		if (KragleTools.refusesHand(sign.getLevel(), player, sign.getBlockPos())) ci.cancel();
	}
}
