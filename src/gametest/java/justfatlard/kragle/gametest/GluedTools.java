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
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.inventory.LecternMenu;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.JukeboxBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.ShelfBlock;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.entity.ShelfBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A stranger's tools against glued blocks and a glued cow: an axe, a hoe, shears, a candle, dye, a
 * sign's editor, a brush and a name tag all do nothing, while the owner's axe strips and the owner may
 * open the sign. Unglued, the stranger's brush works, so the refusals are the glue's.
 */
public final class GluedTools implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, Main.MOD_ID, session -> {
			session.command("difficulty peaceful");
			session.command("gamemode creative");
			session.waitTicks(2);
			String result = ask(session, server -> {
				ServerLevel level = server.overworld();
				ServerPlayer owner = session.player();
				BlockPos a = owner.blockPosition().offset(6, 6, 6);
				for (BlockPos p : BlockPos.betweenClosed(a.offset(-1, -1, -1), a.offset(9, 3, 3))) {
					level.setBlockAndUpdate(p, p.getY() == a.getY() - 1 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
				}
				KragleMarks marks = KragleMarks.get(level);
				Glue mine = Glue.of(owner.getUUID(), owner.getName().getString());
				FakePlayer mallory = FakePlayer.get(level, new GameProfile(UUID.fromString("0f0f0f0f-0000-4000-8000-00000000c0de"), "Mallory"));
				mallory.snapTo(a.getX() + 4.5, a.getY() + 2, a.getZ() - 1.5, 0F, 45F);

				BlockPos log = a.offset(0, 0, 0), grass = a.offset(1, 0, 0), pumpkin = a.offset(2, 0, 0), cake = a.offset(3, 0, 0),
					sign = a.offset(4, 0, 0), sand = a.offset(5, 0, 0), wildSand = a.offset(6, 0, 0), owned = a.offset(7, 0, 0);
				level.setBlockAndUpdate(log, Blocks.OAK_LOG.defaultBlockState());
				level.setBlockAndUpdate(grass, Blocks.GRASS_BLOCK.defaultBlockState());
				level.setBlockAndUpdate(pumpkin, Blocks.PUMPKIN.defaultBlockState());
				level.setBlockAndUpdate(cake, Blocks.CAKE.defaultBlockState());
				level.setBlockAndUpdate(sign, Blocks.OAK_SIGN.defaultBlockState());
				level.setBlockAndUpdate(sand, Blocks.SUSPICIOUS_SAND.defaultBlockState());
				level.setBlockAndUpdate(wildSand, Blocks.SUSPICIOUS_SAND.defaultBlockState());
				level.setBlockAndUpdate(owned, Blocks.OAK_LOG.defaultBlockState());
				for (BlockPos p : new BlockPos[] {log, grass, pumpkin, cake, sign, sand, owned}) marks.glue(p, mine);

				use(mallory, level, log, Items.IRON_AXE);
				check(level.getBlockState(log).is(Blocks.OAK_LOG), "a stranger's axe stripped a glued log");
				use(owner, level, owned, Items.IRON_AXE);
				check(level.getBlockState(owned).is(Blocks.STRIPPED_OAK_LOG), "the owner's axe did not strip their glued log: the test cannot tell");
				use(mallory, level, grass, Items.IRON_HOE);
				check(level.getBlockState(grass).is(Blocks.GRASS_BLOCK), "a stranger's hoe tilled glued grass");
				use(mallory, level, grass, Items.IRON_SHOVEL);
				check(level.getBlockState(grass).is(Blocks.GRASS_BLOCK), "a stranger's shovel made a path of glued grass");
				use(mallory, level, pumpkin, Items.SHEARS);
				check(level.getBlockState(pumpkin).is(Blocks.PUMPKIN), "a stranger's shears carved a glued pumpkin");
				use(mallory, level, cake, Items.CANDLE);
				check(level.getBlockState(cake).is(Blocks.CAKE), "a stranger put a candle on a glued cake");

				use(mallory, level, sign, Items.DYE.red());
				SignBlockEntity board = (SignBlockEntity) level.getBlockEntity(sign);
				check(board.getText(SignTextSlot.FRONT).getColor() != DyeColor.RED, "a stranger dyed a glued sign");
				SignBlock signBlock = (SignBlock) level.getBlockState(sign).getBlock();
				signBlock.openTextEdit(mallory, board, SignTextSlot.FRONT);
				check(!mallory.getUUID().equals(board.getPlayerWhoMayEdit()), "a stranger opened a glued sign to rewrite it");
				signBlock.openTextEdit(owner, board, SignTextSlot.FRONT);
				check(owner.getUUID().equals(board.getPlayerWhoMayEdit()), "the owner could not open their glued sign: the test cannot tell");

				ItemStack brush = new ItemStack(Items.BRUSH);
				for (int i = 0; i < 12; i++) {
					if (level.getBlockEntity(sand) instanceof BrushableBlockEntity held) held.brush(1000L + i * 20, level, mallory, Direction.UP, brush);
					if (level.getBlockEntity(wildSand) instanceof BrushableBlockEntity wild) wild.brush(1000L + i * 20, level, mallory, Direction.UP, brush);
				}
				check(!level.getBlockState(wildSand).is(Blocks.SUSPICIOUS_SAND), "a stranger's brush did nothing to unglued suspicious sand: the test cannot tell");
				check(level.getBlockState(sand).is(Blocks.SUSPICIOUS_SAND), "a stranger brushed glued suspicious sand apart");

				Cow cow = EntityTypes.COW.create(level, EntitySpawnReason.TRIGGERED);
				cow.snapTo(a.getX() + 8.5, a.getY(), a.getZ() + 1.5, 0F, 0F);
				level.addFreshEntity(cow);
				KragleMobs.glue(cow, mine);
				mallory.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NAME_TAG));
				check(UseEntityCallback.EVENT.invoker().interact(mallory, level, InteractionHand.MAIN_HAND, cow, null) == InteractionResult.FAIL,
					"a stranger's name tag was not refused on a glued cow");
				owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NAME_TAG));
				check(UseEntityCallback.EVENT.invoker().interact(owner, level, InteractionHand.MAIN_HAND, cow, null) == InteractionResult.PASS,
					"the owner's name tag was refused on their own glued cow");
				cow.discard();
				// What is in a glued display block stays in it; using one stays open.
				BlockPos hanging = a.offset(0, 0, 2), lectern = a.offset(1, 0, 2), shelf = a.offset(2, 0, 2), jukebox = a.offset(3, 0, 2),
					pot = a.offset(4, 0, 2), slice = a.offset(5, 0, 2), candleCake = a.offset(6, 0, 2);
				level.setBlockAndUpdate(hanging.above(), Blocks.STONE.defaultBlockState());
				level.setBlockAndUpdate(hanging, Blocks.OAK_HANGING_SIGN.defaultBlockState());
				level.setBlockAndUpdate(lectern, Blocks.LECTERN.defaultBlockState());
				level.setBlockAndUpdate(shelf, Blocks.CHISELED_BOOKSHELF.defaultBlockState());
				level.setBlockAndUpdate(jukebox, Blocks.JUKEBOX.defaultBlockState());
				level.setBlockAndUpdate(pot, Blocks.POTTED_POPPY.defaultBlockState());
				level.setBlockAndUpdate(slice, Blocks.CAKE.defaultBlockState().setValue(CakeBlock.BITES, CakeBlock.MAX_BITES));
				level.setBlockAndUpdate(candleCake, Blocks.CANDLE_CAKE.defaultBlockState());
				for (BlockPos p : new BlockPos[] {hanging, lectern, shelf, jukebox, pot, slice, candleCake}) marks.glue(p, mine);
				LecternBlock.tryPlaceBook(owner, level, lectern, level.getBlockState(lectern), new ItemStack(Items.WRITABLE_BOOK));
				ChiseledBookShelfBlockEntity books = (ChiseledBookShelfBlockEntity) level.getBlockEntity(shelf);
				for (int i = 0; i < 6; i++) books.setItem(i, new ItemStack(Items.BOOK));
				((JukeboxBlockEntity) level.getBlockEntity(jukebox)).setSongItemWithoutPlaying(new ItemStack(Items.MUSIC_DISC_CAT));
				level.setBlockAndUpdate(jukebox, level.getBlockState(jukebox).setValue(JukeboxBlock.HAS_RECORD, true));
				mallory.getFoodData().setFoodLevel(2);

				use(mallory, level, hanging, Items.DYE.red());
				check(((SignBlockEntity) level.getBlockEntity(hanging)).getText(SignTextSlot.FRONT).getColor() != DyeColor.RED, "a stranger dyed a glued hanging sign");
				LecternBlockEntity stand = (LecternBlockEntity) level.getBlockEntity(lectern);
				check(stand.hasBook(), "no book went on the lectern: the test cannot tell");
				stand.createMenu(0, mallory.getInventory(), mallory).clickMenuButton(mallory, LecternMenu.BUTTON_TAKE_BOOK);
				check(stand.hasBook(), "a stranger took the book off a glued lectern");
				mallory.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
				mallory.gameMode.useItemOn(mallory, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND,
					new BlockHitResult(new Vec3(shelf.getX() + 0.5, shelf.getY() + 0.75, shelf.getZ()), Direction.NORTH, shelf, false));
				int shelved = 0;
				for (int i = 0; i < 6; i++) if (!books.getItem(i).isEmpty()) shelved++;
				check(shelved == 6, "a stranger took a book out of a glued chiseled bookshelf");
				// Three shelves in a row, the middle one glued, so a hotbar traded at either end reaches it.
				BlockPos middle = a.offset(3, 0, 5);
				for (int x = -1; x <= 1; x++) level.setBlockAndUpdate(middle.offset(x, 0, 0), Blocks.OAK_SHELF.defaultBlockState().setValue(ShelfBlock.FACING, Direction.NORTH));
				marks.glue(middle, mine);
				ShelfBlockEntity shown = (ShelfBlockEntity) level.getBlockEntity(middle);
				shown.setItem(1, new ItemStack(Items.DIAMOND));
				shelve(mallory, level, middle, Items.AIR);
				check(shown.getItem(1).is(Items.DIAMOND), "a stranger took an item off a glued shelf");
				shelve(mallory, level, middle, Items.DIRT);
				check(shown.getItem(1).is(Items.DIAMOND), "a stranger swapped an item off a glued shelf for dirt");
				for (int x = -1; x <= 1; x++) level.setBlockAndUpdate(middle.offset(x, -1, 0), Blocks.REDSTONE_BLOCK.defaultBlockState());
				check(level.getBlockState(middle).getValue(ShelfBlock.POWERED)
					&& ((ShelfBlock) Blocks.OAK_SHELF).getAllBlocksConnectedTo(level, middle.east()).contains(middle), "the shelves did not join: the test cannot tell");
				shelve(mallory, level, middle.east(), Items.DIRT);
				check(shown.getItem(1).is(Items.DIAMOND), "a stranger's hotbar, traded at the shelf beside, emptied a glued shelf");
				for (int x = -1; x <= 1; x++) level.setBlockAndUpdate(middle.offset(x, -1, 0), Blocks.STONE.defaultBlockState());
				shelve(owner, level, middle, Items.AIR);
				check(shown.getItem(1).isEmpty() && owner.getMainHandItem().is(Items.DIAMOND), "the owner could not take an item off their own glued shelf");
				shelve(mallory, level, middle, Items.DIRT);
				check(shown.getItem(1).is(Items.DIRT), "a stranger could not set an item in an empty place on a glued shelf");
				use(mallory, level, jukebox, Items.AIR);
				check(!((JukeboxBlockEntity) level.getBlockEntity(jukebox)).getTheItem().isEmpty(), "a stranger took the disc out of a glued jukebox");
				use(mallory, level, pot, Items.AIR);
				check(level.getBlockState(pot).is(Blocks.POTTED_POPPY), "a stranger took the plant out of a glued flower pot");
				use(mallory, level, slice, Items.AIR);
				check(level.getBlockState(slice).is(Blocks.CAKE), "a stranger ate the last slice of a glued cake");
				use(mallory, level, candleCake, Items.AIR);
				check(level.getBlockState(candleCake).is(Blocks.CANDLE_CAKE), "a stranger ate into a glued candle cake and took its candle");

				owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
				return "a stranger's hanging-sign dye did nothing, and nothing came out of a glued lectern, bookshelf, shelf, jukebox, pot or cake; "
					+ "a stranger's axe, hoe, shovel, shears, candle, dye, sign editor, brush and name tag did nothing to glue; the owner's axe and editor worked";
			});
			System.out.println("[kragle test] " + result);
		});
		System.out.println("[kragle test] PASSED GluedTools");
	}

	/** The middle place of a shelf facing north. */
	private static void shelve(ServerPlayer player, ServerLevel level, BlockPos pos, net.minecraft.world.item.Item item) {
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
		player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND,
			new BlockHitResult(new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.8), Direction.NORTH, pos, false));
	}

	private static void use(ServerPlayer player, ServerLevel level, BlockPos pos, net.minecraft.world.item.Item item) {
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
		player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND,
			new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false));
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
