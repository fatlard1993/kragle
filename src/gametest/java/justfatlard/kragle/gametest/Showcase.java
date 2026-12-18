package justfatlard.kragle.gametest;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

import justfatlard.pandorical.gametest.Pictures;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Display;
import net.minecraft.world.phys.Vec3;

/**
 * The picture for the readme and the mod page: a cottage being kragled, the bottle the size of the
 * house coming down on it out of the sky.
 *
 * <p>The fall takes a second, too quick to catch with a camera that waits for the world to draw, so
 * the falling bottle is let go of a few ticks before it lands and stays where it was: the show's own
 * bottle, at the height the show had it.
 */
public final class Showcase implements FabricClientGameTest {
	private static final long SEED = 20261005L;
	private static final Identifier HOUSE = Identifier.withDefaultNamespace("village/plains/houses/plains_small_house_5");
	/** How far through its fall the bottle is pictured: the show's own tick count, out of 24. */
	private static final int CAUGHT_AT = 21;

	@Override
	public void runTest(ClientGameTestContext context) {
		// Only a picture comes of this, so without -Ppictures its world is not built at all.
		if (!Pictures.wanted()) return;
		try (TestSingleplayerContext world = Pictures.world(context, SEED)) {
			TestServerContext server = world.getServer();
			TestServerConnection connection = world.getConnection();
			Pictures.stage(context, server, Pictures.MORNING);

			BlockPos spawn = server.computeOnServer(s -> connection.getServerPlayer().blockPosition());
			BlockPos plains = server.computeOnServer(s -> Pictures.flattest(s.overworld(), spawn, "minecraft:plains", 800, 64));
			check(plains != null, "no plains near spawn on seed " + SEED);
			server.runCommand("tp @a %d 200 %d".formatted(plains.getX(), plains.getZ()));
			Pictures.settle(context, connection);
			BlockPos at = server.computeOnServer(s -> Pictures.dryGround(s.overworld(), plains.getX(), plains.getZ(), 24));
			check(at != null, "no dry ground in the plains at " + plains);
			server.runOnServer(s -> Pictures.clearAround(s.overworld(), at, 24, 40));

			Vec3i size = server.computeOnServer(s -> s.getStructureTemplateManager().get(HOUSE).orElseThrow().getSize());
			BlockPos corner = at.below();
			server.runCommand("place template %s %d %d %d".formatted(HOUSE, corner.getX(), corner.getY(), corner.getZ()));
			BlockPos far = corner.offset(size.getX() - 1, size.getY() - 1, size.getZ() - 1);
			server.runCommand("fill %d %d %d %d %d %d minecraft:air replace minecraft:jigsaw".formatted(
				corner.getX(), corner.getY(), corner.getZ(), far.getX(), far.getY(), far.getZ()));

			Vec3 house = new Vec3(corner.getX() + size.getX() / 2.0, corner.getY() + size.getY() / 2.0, corner.getZ() + size.getZ() / 2.0);
			Vec3 from = server.computeOnServer(s -> Pictures.vantage(s.overworld(), house, 30, 6, 210));
			check(from != null, "nowhere in reach to see the house from");
			Pictures.look(server, from, house.add(0, 10, 0));
			Pictures.settle(context, connection);

			String owner = server.computeOnServer(s -> connection.getServerPlayer().getName().getString());
			server.runOnServer(s -> {
				// The house and its yard: the bottle is drawn the size of the area, and the yard makes it bigger than the house.
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), "kragle %d %d %d %d %d %d %s".formatted(
					corner.getX() - 3, corner.getY(), corner.getZ() - 3, far.getX() + 3, far.getY(), far.getZ() + 3, owner));
				catchTheBottle();
			});
			Pictures.shoot(context, connection, "kragled-house");
		}
	}

	/** The show's falling bottle, put where it is {@link #CAUGHT_AT} ticks into its fall and left there. */
	private static void catchTheBottle() {
		try {
			Class<?> bottle = Class.forName("justfatlard.kragle.Bottle");
			Field dropsField = bottle.getDeclaredField("drops");
			dropsField.setAccessible(true);
			List<?> drops = (List<?>) dropsField.get(null);
			check(drops.size() == 1, "/kragle dropped " + drops.size() + " bottles, not one");
			Object drop = drops.getFirst();
			Class<?> type = drop.getClass();
			double x = field(type, drop, "x"), z = field(type, drop, "z"), scale = field(type, drop, "scale");
			Method landed = type.getDeclaredMethod("landed");
			landed.setAccessible(true);
			Field displayField = type.getDeclaredField("bottle");
			displayField.setAccessible(true);
			Display.ItemDisplay display = (Display.ItemDisplay) displayField.get(drop);
			Field drawnField = bottle.getDeclaredField("DRAWN");
			drawnField.setAccessible(true);
			Field heightField = bottle.getDeclaredField("DROP_HEIGHT");
			heightField.setAccessible(true);
			Field fallField = bottle.getDeclaredField("FALL_TICKS");
			fallField.setAccessible(true);
			double t = (double) CAUGHT_AT / fallField.getInt(null);
			double y = (double) landed.invoke(drop) + (heightField.getInt(null) + scale * drawnField.getDouble(null) / 2) * (1 - t * t);
			display.setPos(x, y, z);
			drops.clear();
		} catch (ReflectiveOperationException e) {
			throw new AssertionError("could not catch the falling bottle", e);
		}
	}

	private static double field(Class<?> type, Object on, String name) throws ReflectiveOperationException {
		Field field = type.getDeclaredField(name);
		field.setAccessible(true);
		return field.getDouble(on);
	}

	private static void check(boolean ok, String complaint) {
		if (!ok) throw new AssertionError(complaint);
	}
}
