package justfatlard.kragle.mixin;

import justfatlard.kragle.KragleTools;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChiseledBookShelfBlock;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Anyone may shelve a book in a glued chiseled bookshelf; nobody else takes one out. */
@Mixin(ChiseledBookShelfBlock.class)
abstract class ShelfTakeMixin {
	@Inject(method = "removeBook", at = @At("HEAD"), cancellable = true)
	private static void kragle$glued(Level level, BlockPos pos, Player player, ChiseledBookShelfBlockEntity shelf, int slot, CallbackInfo ci) {
		if (KragleTools.refusesHand(level, player, pos)) ci.cancel();
	}
}
