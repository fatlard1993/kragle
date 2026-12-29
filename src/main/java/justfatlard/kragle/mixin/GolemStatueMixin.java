package justfatlard.kragle.mixin;

import justfatlard.kragle.KragleTools;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CopperGolemStatueBlock;
import net.minecraft.world.level.block.WeatheringCopperGolemStatueBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** An axe on a bright copper golem statue wakes the golem and leaves no block; any other hand changes its pose. */
@Mixin({CopperGolemStatueBlock.class, WeatheringCopperGolemStatueBlock.class})
abstract class GolemStatueMixin {
	@Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
	private void kragle$glued(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
			BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
		if (KragleTools.refusesHand(level, player, pos)) cir.setReturnValue(InteractionResult.FAIL);
	}
}
