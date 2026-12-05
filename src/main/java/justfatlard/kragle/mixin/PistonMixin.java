package justfatlard.kragle.mixin;

import java.util.List;
import justfatlard.kragle.KragleWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A piston moves no glued block, pushes nothing into a glued place, and breaks nothing glued in the
 * way, unless the piston is glued the same: an owner's piston door inside their area still opens.
 */
@Mixin(PistonStructureResolver.class)
abstract class PistonMixin {
	@Shadow @Final private Level level;
	@Shadow @Final private BlockPos pistonPos;
	@Shadow @Final private boolean extending;
	@Shadow @Final private BlockPos startPos;
	@Shadow @Final private Direction pushDirection;
	@Shadow @Final private List<BlockPos> toPush;
	@Shadow @Final private List<BlockPos> toDestroy;

	@Inject(method = "resolve", at = @At("RETURN"), cancellable = true)
	private void kragle$glued(CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValueZ()) return;
		if (this.extending && !KragleWorld.mayWork(this.level, this.pistonPos, this.startPos)) { cir.setReturnValue(false); return; }
		for (BlockPos pos : this.toPush) {
			if (!KragleWorld.mayWork(this.level, this.pistonPos, pos)
				|| !KragleWorld.mayWork(this.level, this.pistonPos, pos.relative(this.pushDirection))) { cir.setReturnValue(false); return; }
		}
		for (BlockPos pos : this.toDestroy) {
			if (!KragleWorld.mayWork(this.level, this.pistonPos, pos)) { cir.setReturnValue(false); return; }
		}
	}
}
