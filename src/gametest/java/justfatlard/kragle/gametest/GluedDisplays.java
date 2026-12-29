package justfatlard.kragle.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Glued things a stranger's hand used to move, wake or strip: a dragon egg, a copper golem statue, an armor stand. */
public final class GluedDisplays implements FabricClientGameTest {
	private static final List<String> wrong = new ArrayList<>();

	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, Main.MOD_ID, session -> {
			session.command("difficulty peaceful");
			session.waitTicks(2);
			session.onServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer owner = session.player();
				BlockPos a = owner.blockPosition().offset(6, 6, 6);
				for (BlockPos p : BlockPos.betweenClosed(a.offset(-1, -1, -1), a.offset(9, 3, 3))) {
					level.setBlockAndUpdate(p, p.getY() == a.getY() - 1 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
				}
				KragleMarks marks = KragleMarks.get(level);
				Glue mine = Glue.of(owner.getUUID(), owner.getName().getString());
				FakePlayer mallory = FakePlayer.get(level, new GameProfile(UUID.fromString("0f0f0f0f-0000-4000-8000-00000000c0de"), "Mallory"));
				mallory.snapTo(a.getX() + 4.5, a.getY(), a.getZ() - 1.5, 0F, 45F);

				BlockPos egg = a, bare = a.offset(2, 0, 0);
				for (BlockPos p : new BlockPos[] {egg, bare}) level.setBlockAndUpdate(p, Blocks.DRAGON_EGG.defaultBlockState());
				marks.glue(egg, mine);
				use(mallory, level, bare, Items.AIR);
				if (level.getBlockState(bare).is(Blocks.DRAGON_EGG)) wrong.add("an unglued egg stayed put: the test cannot tell");
				use(mallory, level, egg, Items.AIR);
				if (!level.getBlockState(egg).is(Blocks.DRAGON_EGG)) wrong.add("a stranger's touch sent a glued dragon egg away");
				level.setBlockAndUpdate(egg, Blocks.DRAGON_EGG.defaultBlockState());
				marks.glue(egg, mine);
				level.getBlockState(egg).attack(level, egg, mallory);
				if (!level.getBlockState(egg).is(Blocks.DRAGON_EGG)) wrong.add("a stranger's blow sent a glued dragon egg away");
				level.getBlockState(egg).attack(level, egg, owner);
				if (level.getBlockState(egg).is(Blocks.DRAGON_EGG)) wrong.add("its owner's own glued egg would not jump for them");

				BlockPos statue = a.offset(4, 0, 0);
				level.setBlockAndUpdate(statue, Blocks.COPPER_GOLEM_STATUE.weathering().unaffected().defaultBlockState());
				marks.glue(statue, mine);
				BlockState stood = level.getBlockState(statue);
				use(mallory, level, statue, Items.AIR);
				if (level.getBlockState(statue) != stood) wrong.add("a stranger changed a glued statue's pose");
				use(mallory, level, statue, Items.IRON_AXE);
				if (level.getBlockState(statue).getBlock() != stood.getBlock()) wrong.add("a stranger's axe woke a glued statue and took it away");

				for (boolean area : new boolean[] {false, true}) {
					String which = area ? "an armor stand in a glued area" : "a glued armor stand";
					BlockPos at = a.offset(area ? 8 : 6, 0, 2);
					ArmorStand stand = EntityTypes.ARMOR_STAND.create(level, EntitySpawnReason.TRIGGERED);
					stand.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0F, 0F);
					stand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
					level.addFreshEntity(stand);
					if (area) marks.glue(at, mine);
					else KragleMobs.glue(stand, mine);
					mallory.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
					take(mallory, level, stand);
					if (!stand.getItemBySlot(EquipmentSlot.HEAD).is(Items.DIAMOND_HELMET)) wrong.add("a stranger took the helmet off " + which);
					for (int blow = 0; blow < 3; blow++) stand.hurtServer(level, level.damageSources().playerAttack(mallory), 4F);
					stand.hurtServer(level, level.damageSources().explosion(null, null), 20F);
					if (stand.isRemoved() || stand.isDeadOrDying()) wrong.add("a stranger broke " + which);
					owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
					take(owner, level, stand);
					if (!stand.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) wrong.add("the owner could not take the helmet off " + which);
					stand.discard();
				}
			});
			if (!wrong.isEmpty()) throw new AssertionError(String.join("; ", wrong));
		});
		System.out.println("[kragle test] PASSED GluedDisplays");
	}

	/** At the helmet, as the server hears a click: whoever listens first, then the stand. */
	private static void take(ServerPlayer player, ServerLevel level, ArmorStand stand) {
		if (UseEntityCallback.EVENT.invoker().interact(player, level, InteractionHand.MAIN_HAND, stand, null) != InteractionResult.PASS) return;
		stand.interact(player, InteractionHand.MAIN_HAND, new Vec3(0, 1.7, 0));
	}

	private static void use(ServerPlayer player, ServerLevel level, BlockPos pos, net.minecraft.world.item.Item item) {
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
		player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND,
			new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false));
	}
}
