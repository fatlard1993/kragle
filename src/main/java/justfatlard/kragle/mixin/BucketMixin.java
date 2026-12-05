package justfatlard.kragle.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import justfatlard.kragle.KragleGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A bucket emptied or filled by a player, asked about first: water, lava, and waterlogged blocks. */
@Mixin(BucketItem.class)
abstract class BucketMixin {
	@Inject(method = "emptyContents", at = @At("HEAD"), cancellable = true)
	private void kragle$emptyAgainstGlue(LivingEntity user, Level level, BlockPos pos, BlockHitResult hit, CallbackInfoReturnable<Boolean> cir) {
		if (user instanceof ServerPlayer player && level instanceof ServerLevel server && KragleGuard.refusesPlacing(server, player, pos)) {
			cir.setReturnValue(false);
		}
	}

	@WrapOperation(method = "use", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/block/BucketPickup;pickupBlock(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/world/item/ItemStack;"))
	private ItemStack kragle$fillFromGlue(BucketPickup pickup, LivingEntity user, LevelAccessor level, BlockPos pos, BlockState state, Operation<ItemStack> original) {
		if (user instanceof ServerPlayer player && level instanceof ServerLevel server && KragleGuard.refusesDraining(server, player, pos)) {
			return ItemStack.EMPTY;
		}
		return original.call(pickup, user, level, pos, state);
	}
}
