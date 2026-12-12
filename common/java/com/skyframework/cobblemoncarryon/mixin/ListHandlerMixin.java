package com.skyframework.cobblemoncarryon.mixin;

import com.skyframework.cobblemoncarryon.CobblemonCarryOn;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import tschipp.carryon.common.config.ListHandler;

/** Lista blanca/negra de Carry On: deja pasar solo lo que PickupHandlerMixin acaba de aprobar. */
@Mixin(value = ListHandler.class, remap = false)
public abstract class ListHandlerMixin {

	@Inject(method = "isPermitted(Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"), cancellable = true, remap = true)
	private static void sfcoc$approvedEntity(Entity entity, CallbackInfoReturnable<Boolean> cir) {
		if (entity != null && CobblemonCarryOn.APPROVED_ENTITY.get() == entity) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "isPermitted(Lnet/minecraft/world/level/block/Block;)Z", at = @At("HEAD"), cancellable = true, remap = true)
	private static void sfcoc$approvedBlock(Block block, CallbackInfoReturnable<Boolean> cir) {
		BlockState approved = CobblemonCarryOn.APPROVED_BLOCK.get();
		if (approved != null && approved.getBlock() == block) {
			cir.setReturnValue(true);
		}
	}
}
