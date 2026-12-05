package justfatlard.kragle.api;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import justfatlard.kragle.Glue;
import justfatlard.kragle.Kragle;
import justfatlard.kragle.KragleMarks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * What other mods may read, asked on the server thread: the areas glued whole with {@code /kragle},
 * in every dimension, and who has glued any one place, by a bottle or an area. Read-only. Bounds are
 * blocks, edges included; a dimension is its id, such as {@code minecraft:overworld}.
 */
public final class KragleApi {
	private KragleApi() {}

	public record GluedArea(String dimension, int minX, int minY, int minZ, int maxX, int maxY, int maxZ, List<String> owners) {}

	public record Owner(UUID id, String name) {}

	/** Who glued the block at this place, by a bottle or an area; empty if nobody did. */
	public static List<Owner> gluedBy(ServerLevel level, BlockPos pos) {
		Glue glue = KragleMarks.get(level).ownerOf(pos);
		return glue == null ? List.of() : glue.owners().stream().map(owner -> new Owner(owner.id(), owner.name())).toList();
	}

	/** Whether this player may take apart what is glued at this place: one of its owners, an operator, or nothing glued there. */
	public static boolean mayTouch(ServerPlayer player, BlockPos pos) {
		return Kragle.mayTouch(player.level(), player, pos);
	}

	/** Who to name as the glue's owners: "Ann", "Ann and Bo", "Ann, Bo and Cy". */
	public static String names(List<Owner> owners) {
		if (owners.size() <= 1) return owners.isEmpty() ? "" : owners.getFirst().name();
		List<String> names = owners.stream().map(Owner::name).toList();
		return String.join(", ", names.subList(0, names.size() - 1)) + " and " + names.getLast();
	}

	public static List<GluedArea> areas(MinecraftServer server) {
		List<GluedArea> out = new ArrayList<>();
		for (ServerLevel level : server.getAllLevels()) {
			String dimension = level.dimension().identifier().toString();
			for (KragleMarks.Area area : KragleMarks.get(level).areas()) {
				var box = area.box();
				out.add(new GluedArea(dimension, box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ(),
					area.glue().owners().stream().map(Glue.Owner::name).toList()));
			}
		}
		return out;
	}
}
