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
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A bottle on a block: another player cannot break it, a blast beside it takes the stone round it and
 * leaves it, another player cannot build against it or unglue it, its own player can build against it, and the player who glued it can. Unglued, anybody breaks it;
 * and a glued block its owner breaks leaves no glue behind for whatever is built there next.
 */
public final class GluedBlocks implements FabricClientGameTest {

	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, Main.MOD_ID, session -> {
			session.command("gamemode survival");
			session.waitTicks(2);
			String result = ask(session, server -> {
				ServerLevel level = server.overworld();
				ServerPlayer owner = session.player();
				BlockPos pos = owner.blockPosition().offset(12, 20, 0);
				BlockPos other = pos.offset(0, 0, 3);
				for (BlockPos at : new BlockPos[] {pos, other, pos.east(), pos.west()}) level.setBlockAndUpdate(at, Blocks.STONE.defaultBlockState());
				KragleMarks marks = KragleMarks.get(level);
				FakePlayer mallory = FakePlayer.get(level, new GameProfile(UUID.fromString("0f0f0f0f-0000-4000-8000-00000000c0de"), "Mallory"));

				owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Main.KRAGLE, 3));
				use(owner, level, pos);
				use(owner, level, other);
				check(marks.isGlued(pos) && marks.ownerOf(pos).has(owner.getUUID()), "the bottle did not glue the block");
				check(owner.getMainHandItem().getCount() == 1, "a bottle was not spent per block: " + owner.getMainHandItem());

				mallory.gameMode.destroyBlock(pos);
				check(level.getBlockState(pos).is(Blocks.STONE), "another player broke a glued block");
				mallory.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Blocks.COBBLESTONE));
				mallory.gameMode.useItemOn(mallory, level, mallory.getMainHandItem(), InteractionHand.MAIN_HAND,
					new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
				check(level.getBlockState(pos.above()).isAir(), "another player built against a glued block");
				owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Blocks.COBBLESTONE));
				owner.gameMode.useItemOn(owner, level, owner.getMainHandItem(), InteractionHand.MAIN_HAND,
					new BlockHitResult(Vec3.atCenterOf(other), Direction.UP, other, false));
				check(level.getBlockState(other.above()).is(Blocks.COBBLESTONE), "the player who glued it could not build against it");
				owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Main.KRAGLE));

				level.explode(null, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, 3F, Level.ExplosionInteraction.TNT);
				check(level.getBlockState(pos).is(Blocks.STONE), "a blast took a glued block");
				check(level.getBlockState(pos.east()).isAir() || level.getBlockState(pos.west()).isAir(), "the blast took nothing round it either");

				mallory.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Main.KRAGLE));
				mallory.setShiftKeyDown(true);
				use(mallory, level, pos);
				check(marks.isGlued(pos), "another player took the glue off");

				owner.setShiftKeyDown(true);
				use(owner, level, pos);
				owner.setShiftKeyDown(false);
				check(!marks.isGlued(pos), "the player who glued it could not take the glue off");
				mallory.gameMode.destroyBlock(pos);
				check(level.getBlockState(pos).isAir(), "an unglued block would not break");

				owner.gameMode.destroyBlock(other);
				check(level.getBlockState(other).isAir(), "the player who glued it could not break it");
				check(!marks.isGlued(other), "a glued block broken by its owner left its glue behind");
				return "a glued block stood against another player and a blast; its own player took the glue off and broke it, and another could not";
			});
			System.out.println("[kragle test] " + result);
		});
		System.out.println("[kragle test] PASSED GluedBlocks");
	}

	private static void use(ServerPlayer player, ServerLevel level, BlockPos pos) {
		UseBlockCallback.EVENT.invoker().interact(player, level, InteractionHand.MAIN_HAND,
			new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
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
