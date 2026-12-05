package justfatlard.kragle.mixin;

import justfatlard.kragle.KragleGuard;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A block put down by a player: asked about before it is placed, and glued after if it went against glue its placer may touch. */
@Mixin(BlockItem.class)
abstract class BlockPlaceMixin {
	@Inject(method = "place(Lnet/minecraft/world/item/context/BlockPlaceContext;)Lnet/minecraft/world/InteractionResult;",
		at = @At("HEAD"), cancellable = true)
	private void kragle$againstGlue(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> cir) {
		if (KragleGuard.refusesPlacing(context)) cir.setReturnValue(InteractionResult.FAIL);
	}

	@Inject(method = "place(Lnet/minecraft/world/item/context/BlockPlaceContext;)Lnet/minecraft/world/InteractionResult;",
		at = @At("RETURN"))
	private void kragle$inheritGlue(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> cir) {
		if (cir.getReturnValue().consumesAction()) KragleGuard.inherit(context);
	}
}
