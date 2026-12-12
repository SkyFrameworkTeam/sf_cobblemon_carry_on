package com.skyframework.cobblemoncarryon.mixin;

import com.skyframework.cobblemoncarryon.CobblemonCarryOn;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import tschipp.carryon.common.carry.CarryOnData;

/** Marca en el NBT cargado que es un Pokémon de un jugador (UUID del Pokémon + dueño). */
@Mixin(value = CarryOnData.class, remap = false)
public abstract class CarryOnDataMixin {

	@Shadow
	private CompoundTag nbt;

	@Inject(method = "setEntity", at = @At("TAIL"), remap = true)
	private void sfcoc$markOwned(Entity entity, CallbackInfo ci) {
		CobblemonCarryOn.markIfOwned(entity, this.nbt.getCompound("entity"));
	}
}
