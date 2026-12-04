package justfatlard.kragle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Glue on a mob: it still walks, works and turns its head, and nothing hurts it but whoever glued it
 * and operators. Not other players, not mobs, not a blast, fire, lava, a fall or drowning: the glue
 * keeps it from being broken, the same promise a glued block has, and a mob is broken by any of those.
 *
 * <p>Damage that ends anything at all still ends it, the void and {@code /kill}: an operator needs a
 * way to be rid of one, and a mob that has fallen out of the world is not coming back either way.
 *
 * <p>Kept on the mob rather than in the world's list of blocks, because a mob moves: it travels with
 * the mob, across saves and dimensions. Players are not glued: a player nothing can hurt is not a thing
 * a bottle should make.
 */
public final class KragleMobs {
	private KragleMobs() {}

	private static final Codec<KragleMarks.Owner> OWNER_CODEC = RecordCodecBuilder.create(instance -> instance.group(
		UUIDUtil.CODEC.fieldOf("owner").forGetter(KragleMarks.Owner::id),
		Codec.STRING.optionalFieldOf("ownerName", "").forGetter(KragleMarks.Owner::name)
	).apply(instance, KragleMarks.Owner::new));

	public static final AttachmentType<KragleMarks.Owner> GLUED = AttachmentRegistry.createPersistent(
		net.minecraft.resources.Identifier.fromNamespaceAndPath(Main.MOD_ID, "glued"), OWNER_CODEC);

	/** Who glued this mob, or null for one nobody has. */
	public static KragleMarks.Owner ownerOf(LivingEntity mob) {
		return mob.getAttached(GLUED);
	}

	public static void register() {
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			ItemStack held = player.getItemInHand(hand);
			if (!held.is(Main.KRAGLE) || !(entity instanceof LivingEntity mob) || entity instanceof Player) return InteractionResult.PASS;
			if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer user)) return InteractionResult.SUCCESS;
			return player.isSecondaryUseActive() ? unglue(server, user, mob) : glue(server, user, mob, held);
		});
		ServerLivingEntityEvents.ALLOW_DAMAGE.register(KragleMobs::allowDamage);
	}

	private static boolean allowDamage(LivingEntity mob, DamageSource source, float amount) {
		KragleMarks.Owner owner = ownerOf(mob);
		if (owner == null || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return true;
		// The glue's owner, by hand or by their arrow, and operators, as they may break a glued block.
		if (source.getEntity() instanceof ServerPlayer player) {
			if (owner.id().equals(player.getUUID()) || Kragle.isOperator(player)) return true;
			player.sendSystemMessage(Component.translatable("kragle.refused", owner.name()).withStyle(ChatFormatting.RED), true);
			mob.level().playSound(null, mob.blockPosition(), SoundEvents.SHULKER_BOX_CLOSE, SoundSource.NEUTRAL, 0.5F, 1.6F);
		}
		return false;
	}

	private static InteractionResult glue(ServerLevel level, ServerPlayer user, LivingEntity mob, ItemStack held) {
		KragleMarks.Owner owner = ownerOf(mob);
		if (owner != null) {
			user.sendSystemMessage(Component.translatable(owner.id().equals(user.getUUID()) ? "kragle.already_yours" : "kragle.already_theirs",
				owner.name()).withStyle(ChatFormatting.GRAY), true);
			return InteractionResult.SUCCESS;
		}
		mob.setAttached(GLUED, new KragleMarks.Owner(user.getUUID(), user.getName().getString()));
		// Glued to stay: one that wandered off and despawned would take the bottle with it.
		if (mob instanceof Mob kept) kept.setPersistenceRequired();
		if (!user.getAbilities().instabuild) held.shrink(1);
		level.playSound(null, mob.blockPosition(), SoundEvents.HONEY_BLOCK_PLACE, SoundSource.NEUTRAL, 0.8F, 1.4F);
		level.sendParticles(ParticleTypes.WHITE_SMOKE, mob.getX(), mob.getY(0.5), mob.getZ(), 12,
			mob.getBbWidth() * 0.4, mob.getBbHeight() * 0.4, mob.getBbWidth() * 0.4, 0.01);
		user.sendSystemMessage(Component.translatable("kragle.glued", mob.getName()).withStyle(ChatFormatting.WHITE), true);
		return InteractionResult.SUCCESS;
	}

	private static InteractionResult unglue(ServerLevel level, ServerPlayer user, LivingEntity mob) {
		KragleMarks.Owner owner = ownerOf(mob);
		if (owner == null) return InteractionResult.PASS;
		if (!owner.id().equals(user.getUUID()) && !Kragle.isOperator(user)) {
			user.sendSystemMessage(Component.translatable("kragle.not_yours", owner.name()).withStyle(ChatFormatting.RED), true);
			return InteractionResult.SUCCESS;
		}
		mob.removeAttached(GLUED);
		level.playSound(null, mob.blockPosition(), SoundEvents.HONEY_BLOCK_BREAK, SoundSource.NEUTRAL, 0.8F, 1.0F);
		user.sendSystemMessage(Component.translatable("kragle.unglued").withStyle(ChatFormatting.GRAY), true);
		return InteractionResult.SUCCESS;
	}
}
