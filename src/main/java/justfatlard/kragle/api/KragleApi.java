package justfatlard.kragle.api;

import java.util.ArrayList;
import java.util.List;
import justfatlard.kragle.Glue;
import justfatlard.kragle.KragleMarks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

/**
 * What other mods may read: the areas glued whole with {@code /kragle}, in every dimension. Read-only,
 * and asked on the server thread. Bounds are blocks, edges included; a dimension is its id, such as
 * {@code minecraft:overworld}. Single blocks a bottle glued are not listed.
 */
public final class KragleApi {
	private KragleApi() {}

	public record GluedArea(String dimension, int minX, int minY, int minZ, int maxX, int maxY, int maxZ, List<String> owners) {}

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
