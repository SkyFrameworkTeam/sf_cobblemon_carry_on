package com.skyframework.cobblemoncarryon.mixin;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.skyframework.cobblemoncarryon.CobblemonCarryOn;
import com.skyframework.cobblemoncarryon.CocConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import tschipp.carryon.common.carry.PickupHandler;

import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * Antes de que Carry On evalúe una recogida: si es un Pokémon / bloque de Cobblemon aplicamos
 * NUESTRAS reglas. Si las cumple lo marcamos como aprobado para saltar la lista negra de Carry On
 * (que trae cobblemon:* por defecto); el resto de comprobaciones de Carry On (distancia, tamaño,
 * eventos de protección, condiciones...) se siguen aplicando igual.
 */
@Mixin(value = PickupHandler.class, remap = false)
public abstract class PickupHandlerMixin {

	@Inject(method = "tryPickupEntity", at = @At("HEAD"), cancellable = true)
	private static void sfcoc$checkPokemon(ServerPlayer player, Entity entity, Function<Entity, Boolean> callback,
			CallbackInfoReturnable<Boolean> cir) {
		CobblemonCarryOn.APPROVED_ENTITY.remove();
		if (!(entity instanceof PokemonEntity pokemonEntity) || !CocConfig.get().enabled) {
			return;
		}
		// Solo si de verdad intenta cargar (manos vacías + tecla de Carry On): si no, no molestamos
		// con mensajes en cada clic normal a un Pokémon.
		if (!PickupHandler.canCarryGeneral(player)) {
			return;
		}
		String reason = CobblemonCarryOn.checkPokemon(player, pokemonEntity);
		if (reason != null) {
			CobblemonCarryOn.deny(player, reason);
			cir.setReturnValue(false);
			return;
		}
		CobblemonCarryOn.APPROVED_ENTITY.set(entity);
	}

	@Inject(method = "tryPickupEntity", at = @At("RETURN"))
	private static void sfcoc$clearEntity(ServerPlayer player, Entity entity, Function<Entity, Boolean> callback,
			CallbackInfoReturnable<Boolean> cir) {
		CobblemonCarryOn.APPROVED_ENTITY.remove();
	}

	@Inject(method = "tryPickUpBlock", at = @At("HEAD"), cancellable = true)
	private static void sfcoc$checkBlock(ServerPlayer player, BlockPos pos, Level level,
			BiFunction<BlockState, BlockPos, Boolean> callback, CallbackInfoReturnable<Boolean> cir) {
		CobblemonCarryOn.APPROVED_BLOCK.remove();
		CocConfig config = CocConfig.get();
		BlockState state = level.getBlockState(pos);
		if (!config.enabled || !"cobblemon".equals(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace())
				|| !config.isBlockAllowed(state) || !PickupHandler.canCarryGeneral(player)) {
			return;
		}
		String reason = CobblemonCarryOn.checkBlock(level, pos, state);
		if (reason != null) {
			CobblemonCarryOn.deny(player, reason);
			cir.setReturnValue(false);
			return;
		}
		CobblemonCarryOn.APPROVED_BLOCK.set(state);
	}

	@Inject(method = "tryPickUpBlock", at = @At("RETURN"))
	private static void sfcoc$clearBlock(ServerPlayer player, BlockPos pos, Level level,
			BiFunction<BlockState, BlockPos, Boolean> callback, CallbackInfoReturnable<Boolean> cir) {
		CobblemonCarryOn.APPROVED_BLOCK.remove();
	}
}
