package justfatlard.kragle.mixin;

import justfatlard.kragle.KragleTools;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DragonEggBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A dragon egg jumps out of its place at a touch; a glued one stays for everybody but whose glue it is. */
@Mixin(DragonEggBlock.class)
abstract class DragonEggTouchMixin {
	@Inject(method = "attack", at = @At("HEAD"), cancellable = true)
	private void kragle$hit(BlockState state, Level level, BlockPos pos, Player player, CallbackInfo ci) {
		if (KragleTools.refusesHand(level, player, pos)) ci.cancel();
	}

	@Inject(method = "useWithoutItem", at = @At("HEAD"), cancellable = true)
	private void kragle$touched(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
		if (KragleTools.refusesHand(level, player, pos)) cir.setReturnValue(InteractionResult.FAIL);
	}
}
