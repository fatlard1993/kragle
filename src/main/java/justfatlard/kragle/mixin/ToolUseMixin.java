package justfatlard.kragle.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import justfatlard.kragle.KragleTools;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** An item used on a block, after the block has had its say: an axe, a hoe, bone meal, flint and steel. */
@Mixin(ServerPlayerGameMode.class)
abstract class ToolUseMixin {
	@WrapOperation(method = "useItemOn", require = 2, at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/item/ItemStack;useOn(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;"))
	private InteractionResult kragle$onGlue(ItemStack stack, UseOnContext context, Operation<InteractionResult> original) {
		if (context.getPlayer() != null && KragleTools.refusesTool(context.getLevel(), context.getPlayer(), context.getClickedPos(), stack)) {
			return InteractionResult.FAIL;
		}
		return original.call(stack, context);
	}
}
