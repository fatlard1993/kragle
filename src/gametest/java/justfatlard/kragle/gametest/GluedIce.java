package justfatlard.kragle.gametest;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

import justfatlard.kragle.Glue;
import justfatlard.kragle.KragleMarks;
import justfatlard.kragle.Main;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;

/**
 * Glued brittle ice holds under what stands on it. A pig penned on unglued brittle ice cracks it
 * through and drops; a pig penned on glued brittle ice for as long stands on it still, and the glued
 * ice beside the block that gave way is not cracked by it either.
 */
public final class GluedIce implements FabricClientGameTest {

	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, Main.MOD_ID, session -> {
			session.command("difficulty peaceful");
			session.command("gamerule mob_griefing true");
			session.command("gamemode spectator");
			session.waitTicks(2);
			BlockPos[] at = new BlockPos[1];
			ask(session, server -> {
				ServerLevel level = server.overworld();
				BlockPos a = session.player().blockPosition().offset(4, 4, 4);
				at[0] = a;
				for (BlockPos p : BlockPos.betweenClosed(a.offset(-2, -3, -2), a.offset(4, 4, 2))) {
					level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
				}
				// A row of three: unglued, glued (nobody on it), glued. Pens of glass over the ends.
				for (int x = 0; x < 3; x++) level.setBlockAndUpdate(a.offset(x * 1, 0, 0), Blocks.BRITTLE_ICE.defaultBlockState());
				for (int x = -1; x <= 3; x++) {
					for (int y = 1; y <= 2; y++) {
						for (int z = -1; z <= 1; z++) {
							if ((x == 0 || x == 2) && z == 0) continue;
							level.setBlockAndUpdate(a.offset(x, y, z), Blocks.GLASS.defaultBlockState());
						}
					}
				}
				KragleMarks marks = KragleMarks.get(level);
				Glue glue = Glue.of(UUID.randomUUID(), "Owner");
				marks.glue(a.offset(1, 0, 0), glue);
				marks.glue(a.offset(2, 0, 0), glue);
				for (int x : new int[] {0, 2}) {
					net.minecraft.world.entity.EntityTypes.PIG.spawn(level, a.offset(x, 1, 0), EntitySpawnReason.COMMAND);
				}
				return null;
			});
			// Unglued brittle ice gives way to a pig in about five cracks a second and a bit apart.
			session.waitTicks(400);
			ask(session, server -> {
				ServerLevel level = server.overworld();
				BlockPos a = at[0];
				check(!level.getBlockState(a).is(Blocks.BRITTLE_ICE), "a pig did not break unglued brittle ice: the test cannot tell");
				check(level.getBlockState(a.offset(2, 0, 0)).is(Blocks.BRITTLE_ICE), "a pig broke glued brittle ice by standing on it");
				check(level.getBlockState(a.offset(1, 0, 0)).is(Blocks.BRITTLE_ICE), "unglued ice giving way broke the glued ice beside it");
				check(level.getBlockState(a.offset(1, 0, 0)).getValue(net.minecraft.world.level.block.CrackingIceBlock.AGE) == 0,
					"unglued ice giving way cracked the glued ice beside it");
				check(level.getBlockState(a.offset(2, 0, 0)).getValue(net.minecraft.world.level.block.CrackingIceBlock.AGE) == 0,
					"a pig cracked glued brittle ice by standing on it");
				return null;
			});
			System.out.println("[kragle test] glued brittle ice held under a pig while unglued ice gave way");
		});
	}

	private static <T> T ask(Smoke.Session session, Function<MinecraftServer, T> question) {
		AtomicReference<T> answer = new AtomicReference<>();
		session.onServer(server -> answer.set(question.apply(server)));
		return answer.get();
	}

	private static void check(boolean holds, String otherwise) {
		if (!holds) throw new AssertionError(otherwise);
	}
}
