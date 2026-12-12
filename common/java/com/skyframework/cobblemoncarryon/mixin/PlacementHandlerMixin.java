package com.skyframework.cobblemoncarryon.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.skyframework.cobblemoncarryon.CobblemonCarryOn;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import tschipp.carryon.common.carry.CarryOnDataManager;
import tschipp.carryon.common.carry.PlacementHandler;

/**
 * Al soltar un Pokémon PROPIO, Carry On añadiría al mundo una entidad nueva creada desde el NBT
 * (= copia duplicada). Sustituimos ese addFreshEntity por sacar el Pokémon real del equipo en la
 * misma posición. Los Pokémon salvajes y cualquier otra entidad siguen el camino normal.
 */
@Mixin(value = PlacementHandler.class, remap = false)
public abstract class PlacementHandlerMixin {

	@WrapOperation(method = "tryPlaceEntity", remap = true,
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
	private static boolean sfcoc$placeOwned(Level level, Entity entity, Operation<Boolean> original,
			@Local(argsOnly = true) ServerPlayer player) {
		CompoundTag tag = CarryOnDataManager.getCarryData(player).getContentNbt();
		if (CobblemonCarryOn.isOwnedMarker(tag) && level instanceof ServerLevel serverLevel) {
			CobblemonCarryOn.placeOwnedPokemon(player, serverLevel, tag, entity.position(), true);
			return true;
		}
		return original.call(level, entity);
	}

	// Muerte (sin keepInventory) u otros casos de soltar a la fuerza: el Pokémon propio simplemente
	// se queda en su Poké Ball, no se crea ninguna entidad.
	@WrapOperation(method = "placeCarried", remap = true,
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
	private static boolean sfcoc$dropOwned(Level level, Entity entity, Operation<Boolean> original,
			@Local(argsOnly = true) ServerPlayer player) {
		CompoundTag tag = CarryOnDataManager.getCarryData(player).getContentNbt();
		if (CobblemonCarryOn.isOwnedMarker(tag) && level instanceof ServerLevel serverLevel) {
			CobblemonCarryOn.placeOwnedPokemon(player, serverLevel, tag, entity.position(), false);
			return true;
		}
		return original.call(level, entity);
	}

	// Apilar un Pokémon propio encima de otra entidad usaría también el NBT: no se permite.
	@Inject(method = "tryStackEntity", at = @At("HEAD"), cancellable = true, remap = true)
	private static void sfcoc$noStackOwned(ServerPlayer player, Entity clicked, CallbackInfo ci) {
		if (CobblemonCarryOn.isOwnedMarker(CarryOnDataManager.getCarryData(player).getContentNbt())) {
			ci.cancel();
		}
	}
}
