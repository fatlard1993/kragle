package justfatlard.kragle;

import java.util.UUID;
import justfatlard.pandorical.api.PandoricalApi;
import justfatlard.pandorical.api.WorkRightsApi;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * A glued block comes apart only for whoever glued it, so a worker (a copper golem, an NPC) breaks
 * it only for them. A worker nobody owns breaks nothing glued.
 */
public final class WorkerGlue {
	private WorkerGlue() {}

	public static void register() {
		PandoricalApi.workRights().register(new WorkRightsApi.Rights() {
			@Override
			public boolean refusesBreaking(ServerLevel level, @Nullable UUID owner, BlockPos pos, BlockState state) {
				KragleMarks marks = KragleMarks.get(level);
				if (!marks.isGlued(pos)) return false;
				return owner == null || !owner.equals(marks.ownerOf(pos).id());
			}
		});
	}
}
