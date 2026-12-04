package justfatlard.kragle.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

import com.mojang.authlib.GameProfile;
import justfatlard.kragle.KragleMobs;
import justfatlard.kragle.Main;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/**
 * A bottle on a mob: a copper golem glued by the player takes no harm from another player, a zombie, a
 * blast, fire, lava, a fall or drowning; still takes it from the player who glued it; cannot be unglued by
 * the other player; is unglued by its own; and once unglued is hurt like any mob. The bottle is spent.
 */
public final class GluedMobs implements FabricClientGameTest {

	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, Main.MOD_ID, session -> {
			session.command("difficulty peaceful");
			session.command("gamemode survival");
			session.waitTicks(2);
			String result = ask(session, server -> {
				ServerLevel level = server.overworld();
				ServerPlayer owner = session.player();
				BlockPos at = owner.blockPosition().offset(0, 20, 6);
				level.setBlockAndUpdate(at.below(), Blocks.STONE.defaultBlockState());
				CopperGolem golem = EntityTypes.COPPER_GOLEM.create(level, EntitySpawnReason.COMMAND);
				check(golem != null, "no copper golem");
				golem.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0F, 0F);
				level.addFreshEntity(golem);
				Zombie zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
				check(zombie != null, "no zombie");
				zombie.snapTo(at.getX() + 3.5, at.getY(), at.getZ() + 0.5, 0F, 0F);
				FakePlayer other = FakePlayer.get(level, new GameProfile(UUID.fromString("0f0f0f0f-0000-4000-8000-00000000c0de"), "Mallory"));

				owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Main.KRAGLE, 2));
				use(owner, level, golem, false);
				check(golem.getAttached(KragleMobs.GLUED) != null, "the bottle did not glue the golem");
				check(golem.getAttached(KragleMobs.GLUED).id().equals(owner.getUUID()), "the glue is not the player's");
				check(owner.getMainHandItem().getCount() == 1, "the bottle was not spent: " + owner.getMainHandItem());
				check(golem.isPersistenceRequired(), "a glued golem may still despawn");

				var sources = level.damageSources();
				List<String> hurt = new ArrayList<>();
				for (var named : List.<java.util.Map.Entry<String, DamageSource>>of(
					java.util.Map.entry("another player", sources.playerAttack(other)),
					java.util.Map.entry("a zombie", sources.mobAttack(zombie)),
					java.util.Map.entry("a blast", sources.explosion(null, null)),
					java.util.Map.entry("fire", sources.inFire()),
					java.util.Map.entry("lava", sources.lava()),
					java.util.Map.entry("a fall", sources.fall()),
					java.util.Map.entry("drowning", sources.drown()))) {
					float before = golem.getHealth();
					golem.hurtServer(level, named.getValue(), 4F);
					if (golem.getHealth() < before) hurt.add(named.getKey());
				}
				check(hurt.isEmpty(), "a glued golem was hurt by " + hurt);

				float before = golem.getHealth();
				golem.hurtServer(level, sources.playerAttack(owner), 2F);
				check(golem.getHealth() < before, "the player who glued it could not hurt it");

				other.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Main.KRAGLE));
				other.setShiftKeyDown(true);
				use(other, level, golem, true);
				check(golem.getAttached(KragleMobs.GLUED) != null, "another player took the glue off");

				owner.setShiftKeyDown(true);
				use(owner, level, golem, true);
				owner.setShiftKeyDown(false);
				check(golem.getAttached(KragleMobs.GLUED) == null, "the player who glued it could not take the glue off");
				before = golem.getHealth();
				// Heavier than the player's blow a moment ago, which a mob shrugs off within half a second.
				golem.hurtServer(level, sources.mobAttack(zombie), 5F);
				check(golem.getHealth() < before, "an unglued golem is still unhurt");
				golem.discard();
				return "a glued golem took no harm from another player, a zombie, a blast, fire, lava, a fall or drowning; "
					+ "its own player could hurt it and take the glue off, and another could not";
			});
			System.out.println("[kragle test] " + result);
		});
		System.out.println("[kragle test] PASSED GluedMobs");
	}

	private static void use(ServerPlayer player, ServerLevel level, CopperGolem golem, boolean sneaking) {
		check(player.isSecondaryUseActive() == sneaking, "the player is " + (sneaking ? "not " : "") + "sneaking");
		UseEntityCallback.EVENT.invoker().interact(player, level, InteractionHand.MAIN_HAND, golem, null);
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
