package justfatlard.kragle.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mojang.authlib.GameProfile;
import justfatlard.kragle.Glue;
import justfatlard.kragle.KragleMarks;
import justfatlard.kragle.Main;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Clicks other mods answer, on glued blocks. Each is tried only with its own mod loaded, by
 * {@code -Ptest.addMods}, and against the same block unglued, which has to answer the stranger.
 */
public final class OtherHands implements FabricClientGameTest {
	private static final List<String> wrong = new ArrayList<>();
	private static int tried;

	private record Case(String mod, String what, BlockState state, Item held, boolean sneaking) {}

	private static void add(List<Case> cases, String mod, String block, Item held, boolean sneaking) {
		if (!FabricLoader.getInstance().isModLoaded(mod)) return;
		Identifier id = Identifier.parse(block);
		if (!BuiltInRegistries.BLOCK.containsKey(id)) {
			wrong.add(mod + " has no " + block);
			return;
		}
		BlockState state = BuiltInRegistries.BLOCK.getValue(id).defaultBlockState();
		if (state.hasProperty(CakeBlock.BITES)) state = state.setValue(CakeBlock.BITES, CakeBlock.MAX_BITES);
		cases.add(new Case(mod, block, state, held, sneaking));
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, Main.MOD_ID, session -> {
			session.command("difficulty peaceful");
			session.waitTicks(2);
			session.onServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer owner = session.player();
				BlockPos a = owner.blockPosition().offset(6, 6, 6);
				for (BlockPos p : BlockPos.betweenClosed(a.offset(-1, -1, -1), a.offset(30, 3, 6))) {
					level.setBlockAndUpdate(p, p.getY() == a.getY() - 1 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
				}
				List<Case> cases = new ArrayList<>();
				add(cases, "minecart-mania-justfatlard", "minecraft:rail", Items.AIR, true);
				add(cases, "fence-posts", "minecraft:oak_fence", Items.AIR, true);
				add(cases, "spawner-shards-justfatlard", "minecraft:spawner", Items.ZOMBIE_HEAD, false);
				add(cases, "bonsai-saplings-justfatlard", "minecraft:decorated_pot", Items.SHEARS, true);
				add(cases, "bonsai-saplings-justfatlard", "minecraft:decorated_pot", Items.AIR, false);
				add(cases, "redstone-photography", "redstone-photography:camera", Items.STICK, false);
				add(cases, "learning-blocks-justfatlard", "learning-blocks-justfatlard:toy", Items.AIR, true);
				add(cases, "cobble-band-justfatlard", "cobble-band-justfatlard:mixing_desk", Items.AIR, true);
				add(cases, "lets-cook-justfatlard", "lets-cook-justfatlard:pumpkin_pie", Items.AIR, false);

				Glue mine = Glue.of(owner.getUUID(), owner.getName().getString());
				FakePlayer mallory = FakePlayer.get(level, new GameProfile(UUID.fromString("0f0f0f0f-0000-4000-8000-00000000c0de"), "Mallory"));
				mallory.getFoodData().setFoodLevel(6);
				int x = 0;
				for (Case each : cases) {
					BlockPos wild = a.offset(x, 0, 0), glued = a.offset(x, 0, 4);
					x += 3;
					for (BlockPos pos : new BlockPos[] {wild, glued}) {
						level.setBlockAndUpdate(pos, each.state());
						mallory.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() - 1.5, 0F, 45F);
						if (level.getBlockEntity(pos) instanceof DecoratedPotBlockEntity pot) {
							pot.setTheItem(new ItemStack(Items.FLOWER_POT));
							if (!click(mallory, level, pos, Items.OAK_SAPLING, false).consumesAction()) wrong.add("no tree went in the pot: the test cannot tell");
						}
					}
					KragleMarks.get(level).glue(glued, mine);
					BlockState before = level.getBlockState(glued);
					mallory.snapTo(wild.getX() + 0.5, wild.getY(), wild.getZ() - 1.5, 0F, 45F);
					if (!click(mallory, level, wild, each.held(), each.sneaking()).consumesAction()) wrong.add("an unglued " + each.what() + " did not answer: the test cannot tell");
					mallory.snapTo(glued.getX() + 0.5, glued.getY(), glued.getZ() - 1.5, 0F, 45F);
					// Refused with a bare hand, the game answers that nothing was done rather than that it was refused.
					if (click(mallory, level, glued, each.held(), each.sneaking()).consumesAction() || level.getBlockState(glued) != before) {
						wrong.add("a stranger's hand worked on a glued " + each.what() + " with " + each.held());
					}
					if (!click(owner, level, glued, each.held(), each.sneaking()).consumesAction()) wrong.add("the owner's own glued " + each.what() + " did not answer them");
					tried++;
				}
				owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			});
			if (!wrong.isEmpty()) throw new AssertionError(String.join("; ", wrong));
		});
		System.out.println("[kragle test] PASSED OtherHands, clicks tried: " + tried);
	}

	private static InteractionResult click(ServerPlayer player, ServerLevel level, BlockPos pos, Item item, boolean sneaking) {
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
		player.setShiftKeyDown(sneaking);
		try {
			return player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.4, 0), Direction.UP, pos, false));
		} finally {
			player.setShiftKeyDown(false);
		}
	}
}
