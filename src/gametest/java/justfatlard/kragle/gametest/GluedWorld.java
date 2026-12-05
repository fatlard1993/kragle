package justfatlard.kragle.gametest;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

import com.mojang.authlib.GameProfile;
import justfatlard.kragle.Glue;
import justfatlard.kragle.KragleMarks;
import justfatlard.kragle.Main;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Glue against the world: blocks built onto glue take it, a stranger's piston and dispenser do nothing
 * to an area while its owner's piston works inside it, a stranger's arrow and flint and steel leave
 * glued blocks be, glued farmland is not trampled, and sand does not land in a glued place.
 */
public final class GluedWorld implements FabricClientGameTest {
	/** Every class Kragle patches for mobs and machines, loaded so a patch that missed fails here. */
	private static final String[] PATCHED = {
		"net.minecraft.world.entity.monster.Enderman$EndermanTakeBlockGoal",
		"net.minecraft.world.entity.monster.Enderman$EndermanLeaveBlockGoal",
		"net.minecraft.world.entity.ai.goal.BreakDoorGoal",
		"net.minecraft.world.entity.ai.goal.RemoveBlockGoal",
		"net.minecraft.world.entity.ai.goal.EatBlockGoal",
		"net.minecraft.world.entity.animal.rabbit.Rabbit$RaidGardenGoal",
		"net.minecraft.world.entity.monster.Silverfish$SilverfishMergeWithStoneGoal",
		"net.minecraft.world.entity.monster.Silverfish$SilverfishWakeUpFriendsGoal",
		"net.minecraft.world.entity.monster.Ravager",
		"net.minecraft.world.entity.boss.wither.WitherBoss",
		"net.minecraft.world.entity.boss.enderdragon.EnderDragon",
		"net.minecraft.world.level.block.CropBlock",
		"net.minecraft.world.level.block.PitcherCropBlock",
		"net.minecraft.world.level.block.LilyPadBlock",
		"net.minecraft.world.level.block.FarmlandBlock",
		"net.minecraft.world.level.block.TurtleEggBlock",
		"net.minecraft.world.level.block.FrogspawnBlock",
		"net.minecraft.world.level.block.PowderSnowBlock",
	};

	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, Main.MOD_ID, session -> {
			session.command("difficulty peaceful");
			session.command("gamemode creative");
			session.waitTicks(2);
			for (String name : PATCHED) {
				try {
					Class.forName(name);
				} catch (ClassNotFoundException e) {
					throw new AssertionError("no class " + name + " to patch");
				}
			}
			BlockPos[] at = new BlockPos[1];
			String first = ask(session, server -> {
				ServerLevel level = server.overworld();
				ServerPlayer owner = session.player();
				BlockPos a = owner.blockPosition().offset(6, 6, 6);
				at[0] = a;
				for (BlockPos p : BlockPos.betweenClosed(a.offset(-1, -1, -1), a.offset(9, 7, 8))) {
					level.setBlockAndUpdate(p, p.getY() == a.getY() - 1 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
				}
				KragleMarks marks = KragleMarks.get(level);
				Glue mine = Glue.of(owner.getUUID(), owner.getName().getString());
				marks.glueArea(new justfatlard.kragle.Box(a.getX() + 4, a.getY(), a.getZ(), a.getX() + 7, a.getY() + 3, a.getZ() + 3), mine);
				FakePlayer mallory = FakePlayer.get(level, new GameProfile(UUID.fromString("0f0f0f0f-0000-4000-8000-00000000c0de"), "Mallory"));

				// Built onto glue, a block takes it; built onto that, so does the next.
				BlockPos base = a.offset(1, 0, 6);
				level.setBlockAndUpdate(base, Blocks.STONE.defaultBlockState());
				marks.glue(base, mine);
				owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Blocks.COBBLESTONE, 2));
				owner.gameMode.useItemOn(owner, level, owner.getMainHandItem(), InteractionHand.MAIN_HAND,
					new BlockHitResult(Vec3.atCenterOf(base), Direction.UP, base, false));
				owner.gameMode.useItemOn(owner, level, owner.getMainHandItem(), InteractionHand.MAIN_HAND,
					new BlockHitResult(Vec3.atCenterOf(base.above()), Direction.UP, base.above(), false));
				check(level.getBlockState(base.above(2)).is(Blocks.COBBLESTONE), "the owner could not build onto their glue: the test cannot tell");
				Glue took = marks.ownerOf(base.above()), next = marks.ownerOf(base.above(2));
				check(took != null && took.has(owner.getUUID()), "a block built onto glue did not take it");
				check(next != null && next.has(owner.getUUID()), "a block built onto inherited glue did not take it");

				// A stranger's piston outside pushes nothing in; the owner's inside the area pushes.
				level.setBlockAndUpdate(a.offset(3, 0, 1), Blocks.STONE.defaultBlockState());
				level.setBlockAndUpdate(a.offset(2, 0, 1), Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
				level.setBlockAndUpdate(a.offset(6, 0, 2), Blocks.STONE.defaultBlockState());
				level.setBlockAndUpdate(a.offset(5, 0, 2), Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
				level.setBlockAndUpdate(a.offset(2, 1, 1), Blocks.REDSTONE_BLOCK.defaultBlockState());
				level.setBlockAndUpdate(a.offset(5, 1, 2), Blocks.REDSTONE_BLOCK.defaultBlockState());

				// A stranger's dispenser facing the area empties no bucket into it.
				BlockPos dispenser = a.offset(3, 0, 3);
				level.setBlockAndUpdate(dispenser, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.EAST));
				((DispenserBlockEntity) level.getBlockEntity(dispenser)).setItem(0, new ItemStack(Items.WATER_BUCKET));
				level.setBlockAndUpdate(dispenser.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());

				// A stranger's arrow and flint and steel.
				BlockPos tnt = a.offset(6, 0, 0);
				level.setBlockAndUpdate(tnt, Blocks.TNT.defaultBlockState());
				Arrow arrow = new Arrow(level, mallory, new ItemStack(Items.ARROW), null);
				check(!arrow.mayInteract(level, tnt), "a stranger's arrow could set off glued TNT");
				check(arrow.mayInteract(level, a.offset(0, 0, 0)), "a stranger's arrow could touch nothing at all: the test cannot tell");
				arrow.setOwner(owner);
				check(arrow.mayInteract(level, tnt), "the owner's own arrow could not touch their glue");
				check(!TntBlock.prime(level, tnt, mallory, ItemStack.EMPTY) && level.getBlockState(tnt).is(Blocks.TNT), "a stranger lit glued TNT");
				level.setBlockAndUpdate(tnt, Blocks.AIR.defaultBlockState());

				// Jumping on farmland: glued stays, unglued turns to dirt.
				BlockPos field = a.offset(7, 0, 0), wild = a.offset(0, 0, 0);
				level.setBlockAndUpdate(field, Blocks.FARMLAND.defaultBlockState());
				level.setBlockAndUpdate(wild, Blocks.FARMLAND.defaultBlockState());
				Blocks.FARMLAND.fallOn(level, level.getBlockState(wild), wild, mallory, 10);
				check(level.getBlockState(wild).is(Blocks.DIRT), "a stranger's jump did not trample unglued farmland: the test cannot tell");
				Blocks.FARMLAND.fallOn(level, level.getBlockState(field), field, mallory, 10);
				check(level.getBlockState(field).is(Blocks.FARMLAND), "a stranger trampled glued farmland");

				// Sand from above the area lands nowhere in it; sand beside it lands.
				for (BlockPos from : new BlockPos[] {a.offset(6, 6, 3), a.offset(1, 6, 3)}) {
					level.setBlockAndUpdate(from, Blocks.SAND.defaultBlockState());
					FallingBlockEntity.fall(level, from, level.getBlockState(from));
				}
				return "blocks built onto glue took it, two deep; a stranger's arrow, flint and steel and jump left glued blocks be";
			});
			System.out.println("[kragle test] " + first);
			session.waitTicks(60);
			String second = ask(session, server -> {
				ServerLevel level = server.overworld();
				BlockPos a = at[0];
				check(level.getFluidState(a.offset(4, 0, 3)).isEmpty(), "a stranger's dispenser emptied a bucket into the glued area");
				check(level.getBlockState(a.offset(7, 0, 2)).is(Blocks.STONE), "the owner's piston inside the area did not push");
				check(level.getBlockState(a.offset(3, 0, 1)).is(Blocks.STONE) && !level.getBlockState(a.offset(4, 0, 1)).is(Blocks.STONE),
					"a stranger's piston pushed a block into the glued area");
				check(level.getBlockState(a.offset(1, 0, 3)).is(Blocks.SAND), "sand beside the area did not land: the test cannot tell");
				check(level.getBlockState(a.offset(6, 0, 3)).isAir(), "sand landed in the glued area");
				return "a stranger's piston and dispenser did nothing to the area while its owner's piston worked in it; sand did not land in it";
			});
			System.out.println("[kragle test] " + second);
		});
		System.out.println("[kragle test] PASSED GluedWorld");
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
