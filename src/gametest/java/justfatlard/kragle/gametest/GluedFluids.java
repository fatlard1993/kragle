package justfatlard.kragle.gametest;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

import com.mojang.authlib.GameProfile;
import justfatlard.kragle.KragleMarks;
import justfatlard.kragle.Main;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;

/**
 * Water and lava against a glued area: water poured outside its edge does not flow in to wash out a
 * torch, while water an owner poured inside flows; a stranger cannot empty a bucket against it or fill
 * one from its pool, while an owner can; and fire beside glued planks burns the unglued ones and leaves
 * the glued.
 */
public final class GluedFluids implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, Main.MOD_ID, session -> {
			session.command("difficulty peaceful");
			session.command("gamemode creative");
			session.waitTicks(2);
			BlockPos[] at = new BlockPos[1];
			ask(session, server -> {
				ServerLevel level = server.overworld();
				ServerPlayer owner = session.player();
				BlockPos a = owner.blockPosition().offset(6, 6, 6);
				at[0] = a;
				// A walled floor glued from x 4 to 11. Water runs in a channel along z 0 to 2: a stranger's
				// source outside the glue at x 1, the owner's inside it at x 10 behind a wall at x 8, so only
				// the stranger's could reach the torch at x 4. Fire sits across another wall, out of the water.
				for (BlockPos p : BlockPos.betweenClosed(a.offset(-1, -1, -1), a.offset(12, -1, 7))) level.setBlockAndUpdate(p, Blocks.STONE.defaultBlockState());
				for (BlockPos p : BlockPos.betweenClosed(a.offset(-1, 0, -1), a.offset(12, 0, 7))) {
					int x = p.getX() - a.getX(), z = p.getZ() - a.getZ();
					boolean wall = x == -1 || x == 12 || z == -1 || z == 3 || z == 7 || (x == 8 && z < 3);
					level.setBlockAndUpdate(p, wall ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
				}
				level.setBlockAndUpdate(a.offset(4, 0, 1), Blocks.TORCH.defaultBlockState());
				level.setBlockAndUpdate(a.offset(7, 0, 6), Blocks.OAK_PLANKS.defaultBlockState());
				level.setBlockAndUpdate(a.offset(1, 0, 6), Blocks.OAK_PLANKS.defaultBlockState());
				run(server, level, "kragle %d %d %d %d %d %d %s".formatted(a.getX() + 4, a.getY() - 1, a.getZ(), a.getX() + 11, a.getY() + 3, a.getZ() + 6, owner.getName().getString()));
				level.setBlockAndUpdate(a.offset(1, 0, 1), Blocks.WATER.defaultBlockState());
				level.setBlockAndUpdate(a.offset(10, 0, 1), Blocks.WATER.defaultBlockState());
				// On netherrack, so neither fire burns out before it has had its chance at the planks.
				level.setBlockAndUpdate(a.offset(7, -1, 5), Blocks.NETHERRACK.defaultBlockState());
				level.setBlockAndUpdate(a.offset(1, -1, 5), Blocks.NETHERRACK.defaultBlockState());
				level.setBlockAndUpdate(a.offset(7, 0, 5), Blocks.FIRE.defaultBlockState());
				level.setBlockAndUpdate(a.offset(1, 0, 5), Blocks.FIRE.defaultBlockState());
				return null;
			});
			session.waitTicks(60);
			String result = ask(session, server -> {
				ServerLevel level = server.overworld();
				BlockPos a = at[0];
				KragleMarks marks = KragleMarks.get(level);
				check(flowingWater(level.getFluidState(a.offset(3, 0, 1))), "the water outside never flowed: the test cannot tell");
				check(level.getFluidState(a.offset(4, 0, 1)).isEmpty() && level.getBlockState(a.offset(4, 0, 1)).is(Blocks.TORCH),
					"water from outside flowed into the glued area and washed out its torch");
				check(flowingWater(level.getFluidState(a.offset(9, 0, 1))), "water an owner poured inside the area did not flow in it");

				FakePlayer mallory = FakePlayer.get(level, new GameProfile(UUID.fromString("0f0f0f0f-0000-4000-8000-00000000c0de"), "Mallory"));
				BucketItem water = (BucketItem) Items.WATER_BUCKET;
				BlockPos edge = a.offset(3, 1, 1);
				check(!water.emptyContents(mallory, level, edge, null) && level.getFluidState(edge).isEmpty(), "a stranger emptied a bucket against a glued area");
				check(water.emptyContents(session.player(), level, edge, null), "an owner could not empty a bucket beside the area");

				BlockPos pool = a.offset(10, 0, 1);
				mallory.snapTo(pool.getX() + 0.5, pool.getY() + 2, pool.getZ() + 0.5, 0F, 90F);
				mallory.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
				Items.BUCKET.use(level, mallory, InteractionHand.MAIN_HAND);
				check(level.getFluidState(pool).isSource(), "a stranger filled a bucket from a glued pool");
				return "water from outside stopped at the glued edge while the owner's flowed inside; a stranger's buckets were refused both ways";
			});
			System.out.println("[kragle test] " + result);

			// Fire takes its time: wait until the unglued planks have gone, then the glued must still stand.
			boolean burnt = false;
			for (int i = 0; i < 60 && !burnt; i++) {
				session.waitTicks(20);
				burnt = ask(session, server -> server.overworld().getBlockState(at[0].offset(1, 0, 6)).isAir());
			}
			check(burnt, "fire never burnt the unglued planks: the test cannot tell");
			check(ask(session, server -> server.overworld().getBlockState(at[0].offset(7, 0, 6)).is(Blocks.OAK_PLANKS)), "fire burnt glued planks");
			System.out.println("[kragle test] fire burnt the unglued planks and left the glued");
		});
		System.out.println("[kragle test] PASSED GluedFluids");
	}

	private static void run(MinecraftServer server, ServerLevel level, String command) {
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(level), command);
	}

	private static <T> T ask(Smoke.Session session, Function<MinecraftServer, T> question) {
		AtomicReference<T> answer = new AtomicReference<>();
		session.onServer(server -> answer.set(question.apply(server)));
		return answer.get();
	}

	private static void check(boolean holds, String otherwise) {
		if (!holds) throw new AssertionError(otherwise);
	}

	/** 26.4 has one water fluid: flowing is water that is not a source. */
	private static boolean flowingWater(net.minecraft.world.level.material.FluidState state) {
		return state.is(Fluids.WATER) && !state.isSource();
	}
}
