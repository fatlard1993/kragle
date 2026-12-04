package justfatlard.kragle.gametest;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

import com.mojang.authlib.GameProfile;
import justfatlard.kragle.Glue;
import justfatlard.kragle.KragleMarks;
import justfatlard.kragle.KragleMobs;
import justfatlard.kragle.Main;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * {@code /kragle} on a box, for the player and a second owner who is offline: every block in it holds
 * against a stranger and a blast, a stranger cannot build in it or against it while an owner can, as do an item frame and a painting hung in it, a co-owner breaks one and empties the frame, a cow in it is glued for both, and a block a
 * bottle glued there first is taken over. A bottle cannot take an area's glue off. {@code /unkragle} on
 * half the box frees that half, mobs included, and leaves the rest; on whole columns it frees it all.
 * Glue with several owners, and glue saved before there could be several, read back from disk.
 */
public final class GluedAreas implements FabricClientGameTest {
	private static final UUID ANN = UUID.fromString("0a0a0a0a-0000-4000-8000-0000000000a1");

	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, Main.MOD_ID, session -> {
			session.command("difficulty peaceful");
			session.command("gamemode survival");
			session.waitTicks(2);
			String result = ask(session, server -> {
				ServerLevel level = server.overworld();
				ServerPlayer owner = session.player();
				server.services().nameToIdCache().add(new NameAndId(ANN, "Ann"));
				FakePlayer mallory = FakePlayer.get(level, new GameProfile(UUID.fromString("0f0f0f0f-0000-4000-8000-00000000c0de"), "Mallory"));
				FakePlayer ann = FakePlayer.get(level, new GameProfile(ANN, "Ann"));
				KragleMarks marks = KragleMarks.get(level);

				BlockPos a = owner.blockPosition().offset(10, 20, 0), b = a.offset(5, 2, 5);
				for (BlockPos at : BlockPos.betweenClosed(a, b)) level.setBlockAndUpdate(at, Blocks.STONE.defaultBlockState());
				BlockPos bottled = a.offset(1, 2, 1);
				owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Main.KRAGLE));
				use(owner, level, bottled);
				check(marks.ownerOf(bottled) != null, "the bottle did not glue the block before the area");

				Cow cow = EntityTypes.COW.create(level, EntitySpawnReason.COMMAND);
				check(cow != null, "no cow");
				cow.snapTo(a.getX() + 4.5, b.getY() + 1, a.getZ() + 4.5, 0F, 0F);
				cow.setNoAi(true);
				level.addFreshEntity(cow);

				BlockPos pillar = a.offset(3, 3, 3);
				level.setBlockAndUpdate(pillar, Blocks.STONE.defaultBlockState());
				ItemFrame frame = new ItemFrame(level, pillar.south(), Direction.SOUTH);
				frame.setItem(new ItemStack(Items.DIAMOND));
				level.addFreshEntity(frame);
				Painting painting = Painting.create(level, pillar.north(), Direction.NORTH).orElse(null);
				check(painting != null, "no painting fits on the pillar");
				level.addFreshEntity(painting);

				run(server, level, "kragle %d %d %d %d %d %d %s Ann".formatted(a.getX(), a.getY(), a.getZ(),
					b.getX(), b.getY() + 2, b.getZ(), owner.getName().getString()));
				check(!frame.isRemoved() && frame.getItem().is(Items.DIAMOND) && !painting.isRemoved(), "frame or painting gone before the blast: " + frame.isRemoved() + " " + frame.getItem() + " " + painting.isRemoved());
				Glue glue = marks.ownerOf(a.offset(3, 1, 3));
				check(glue != null && glue.has(owner.getUUID()) && glue.has(ANN), "the area is not glued for both owners: " + glue);
				check(marks.ownerOf(bottled).has(ANN), "the area did not take over the block the bottle glued");
				check(cow.getAttached(KragleMobs.GLUED) != null && cow.getAttached(KragleMobs.GLUED).has(ANN), "the cow in the area is not glued for both");

				BlockPos middle = a.offset(2, 1, 2);
				mallory.gameMode.destroyBlock(middle);
				check(level.getBlockState(middle).is(Blocks.STONE), "a stranger broke a block in a glued area");
				mallory.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Blocks.COBBLESTONE, 2));
				mallory.gameMode.useItemOn(mallory, level, mallory.getMainHandItem(), InteractionHand.MAIN_HAND,
					new BlockHitResult(Vec3.atCenterOf(b), Direction.UP, b, false));
				check(level.getBlockState(b.above()).isAir(), "a stranger built in a glued area");
				mallory.gameMode.useItemOn(mallory, level, mallory.getMainHandItem(), InteractionHand.MAIN_HAND,
					new BlockHitResult(Vec3.atCenterOf(a), Direction.WEST, a, false));
				check(level.getBlockState(a.west()).isAir(), "a stranger built against a glued area from outside it");
				ann.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Blocks.COBBLESTONE));
				ann.gameMode.useItemOn(ann, level, ann.getMainHandItem(), InteractionHand.MAIN_HAND,
					new BlockHitResult(Vec3.atCenterOf(a), Direction.WEST, a, false));
				check(level.getBlockState(a.west()).is(Blocks.COBBLESTONE), "an owner could not build against the area");
				level.explode(null, b.getX() + 0.5, b.getY() + 1.5, b.getZ() + 0.5, 3F, Level.ExplosionInteraction.TNT);
				check(level.getBlockState(b).is(Blocks.STONE), "a blast took a block in a glued area");
				check(!frame.isRemoved(), "a blast knocked down an item frame in a glued area");
				check(frame.getItem().is(Items.DIAMOND), "a blast took the item out of a frame in a glued area: " + frame.getItem());
				check(!painting.isRemoved(), "a blast knocked down a painting in a glued area");

				mallory.attack(frame);
				mallory.attack(painting);
				check(frame.getItem().is(Items.DIAMOND) && !painting.isRemoved(), "a stranger took the item out of a frame or knocked down a painting in a glued area");
				mallory.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.EMERALD));
				InteractionResult turned = UseEntityCallback.EVENT.invoker().interact(mallory, level, InteractionHand.MAIN_HAND, frame, null);
				check(turned == InteractionResult.FAIL, "a stranger was let at a frame in a glued area: " + turned);
				ann.attack(frame);
				check(frame.getItem().isEmpty(), "an owner could not take the item out of a frame in the area");

				ann.gameMode.destroyBlock(middle);
				check(level.getBlockState(middle).isAir(), "an owner named on the command could not break a block in the area");
				check(marks.isGlued(middle), "the area's glue went with the block, where it belongs to the place");

				owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Main.KRAGLE));
				owner.setShiftKeyDown(true);
				use(owner, level, a);
				owner.setShiftKeyDown(false);
				check(marks.isGlued(a), "a bottle took an area's glue off one of its blocks");

				run(server, level, "unkragle %d %d %d %d %d %d".formatted(a.getX(), a.getY(), a.getZ(), b.getX(), b.getY() + 2, a.getZ() + 2));
				check(!marks.isGlued(a) && !marks.isGlued(a.offset(5, 2, 2)), "the near half is still glued after /unkragle");
				check(marks.isGlued(a.offset(0, 0, 3)) && marks.isGlued(b), "the far half came unglued too");
				check(cow.getAttached(KragleMobs.GLUED) != null, "the cow in the far half came unglued");
				mallory.gameMode.destroyBlock(a);
				check(level.getBlockState(a).isAir(), "a stranger could not break a block once unkragled");

				run(server, level, "unkragle columns %d %d %d %d".formatted(a.getX() - 1, a.getZ() - 1, b.getX() + 1, b.getZ() + 1));
				check(marks.areas().isEmpty() && !marks.isGlued(b), "/unkragle columns left glue behind: " + marks.areas());
				check(cow.getAttached(KragleMobs.GLUED) == null, "/unkragle left the cow glued");
				mallory.attack(painting);
				check(painting.isRemoved(), "a stranger could not knock down a painting once unkragled");

				// Glue that has been saved and read back, with several owners and with the one it always had.
				run(server, level, "kragle %d %d %d %d %d %d %s Ann".formatted(a.getX(), a.getY(), a.getZ(), b.getX(), b.getY(), b.getZ(), owner.getName().getString()));
				Tag saved = KragleMarks.CODEC.encodeStart(NbtOps.INSTANCE, marks).getOrThrow();
				KragleMarks read = KragleMarks.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
				Glue back = read.ownerOf(b);
				check(back != null && back.owners().size() == 2 && back.has(ANN), "an area's owners did not survive a save: " + back);

				CompoundTag old = new CompoundTag();
				old.putLong("pos", a.asLong());
				old.store("owner", net.minecraft.core.UUIDUtil.CODEC, ANN);
				old.putString("ownerName", "Ann");
				ListTag list = new ListTag();
				list.add(old);
				CompoundTag file = new CompoundTag();
				file.put("marks", list);
				Glue oldGlue = KragleMarks.CODEC.parse(NbtOps.INSTANCE, file).getOrThrow().ownerOf(a);
				check(oldGlue != null && oldGlue.names().equals("Ann") && oldGlue.has(ANN), "glue saved before several owners did not read back: " + oldGlue);

				run(server, level, "unkragle %d %d %d %d %d %d".formatted(a.getX(), a.getY(), a.getZ(), b.getX(), b.getY(), b.getZ()));
				return "an area glued for two held against a stranger and a blast, its frame and painting too, gave way to a co-owner, glued its cow and"
					+ " took over a bottle's block; /unkragle freed half and then all of it, and its owners survived a save";
			});
			System.out.println("[kragle test] " + result);
		});
		System.out.println("[kragle test] PASSED GluedAreas");
	}

	private static void run(MinecraftServer server, ServerLevel level, String command) {
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(level), command);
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
