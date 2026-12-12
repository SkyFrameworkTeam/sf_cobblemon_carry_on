package com.skyframework.cobblemoncarryon;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.storage.party.PlayerPartyStore;
import com.cobblemon.mod.common.battles.BattleRegistry;
import com.cobblemon.mod.common.block.entity.HealingMachineBlockEntity;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;

/**
 * Lógica común (Fabric y NeoForge). Carry On ya hace casi todo; aquí solo decidimos QUÉ Pokémon /
 * bloque de Cobblemon se puede cargar y cómo se suelta un Pokémon propio sin duplicarlo.
 *
 * <p>Por qué hace falta código y no basta con la config de Carry On: Carry On guarda la entidad como
 * NBT y al soltarla crea una entidad NUEVA desde ese NBT. Con un Pokémon de tu equipo eso crea una
 * copia desconectada del equipo (el original sigue en la party) = duplicado. Por eso los Pokémon
 * propios se marcan al recogerlos y al soltarlos se saca el Pokémon REAL del equipo
 * ({@link #placeOwnedPokemon}); el NBT nunca se usa para crear la entidad.
 */
public final class CobblemonCarryOn {

	public static final String MOD_ID = "sf_cobblemon_carry_on";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	/** Marcas que añadimos al NBT de la entidad cargada (dentro de CarryOnData "entity"). */
	public static final String KEY_OWNED_POKEMON = "sf_coc_pokemon";
	public static final String KEY_OWNER = "sf_coc_owner";

	/** Entidad / bloque que nuestras reglas ya aprobaron en esta llamada a tryPickup (salta la lista negra). */
	public static final ThreadLocal<Entity> APPROVED_ENTITY = new ThreadLocal<>();
	public static final ThreadLocal<BlockState> APPROVED_BLOCK = new ThreadLocal<>();

	private CobblemonCarryOn() {
	}

	/** @return null si se puede cargar; si no, la clave de traducción del motivo. */
	public static String checkPokemon(ServerPlayer player, PokemonEntity entity) {
		CocConfig config = CocConfig.get();
		Pokemon pokemon = entity.getPokemon();
		if (entity.isBattleClone() || entity.isBattling() || entity.getBattleId() != null
				|| BattleRegistry.getBattleByParticipatingPlayer(player) != null) {
			return "in_battle";
		}
		if (entity.isBusy() || entity.isEvolving()) {
			return "busy";
		}
		if (entity.getTethering() != null || pokemon.getTetheringId() != null) {
			return "pasture";
		}
		if (entity.isVehicle() || entity.isPassenger()) {
			return "riding";
		}
		if (pokemon.isNPCOwned()) {
			return "not_yours";
		}
		UUID owner = pokemon.getOwnerUUID();
		if (owner != null) {
			if (!owner.equals(player.getUUID())) {
				return "not_yours";
			}
			if (!config.allowOwnPokemon) {
				return "own_disabled";
			}
			// Solo Pokémon que siguen en TU equipo: es lo que sacaremos al soltarlo.
			if (party(player).get(pokemon.getUuid()) == null) {
				return "not_in_party";
			}
			return null;
		}
		if (!config.allowWildPokemon) {
			return "wild_disabled";
		}
		if (entity.isUncatchable() && !config.allowUncatchableWildPokemon) {
			return "uncatchable";
		}
		return null;
	}

	/** @return null si se puede cargar; si no, la clave del motivo. Solo bloques ya en allowedBlocks. */
	public static String checkBlock(Level level, BlockPos pos, BlockState state) {
		BlockEntity blockEntity = level.getBlockEntity(pos);
		if (blockEntity instanceof HealingMachineBlockEntity machine && machine.isInUse()) {
			return "machine_in_use";
		}
		return null;
	}

	public static void deny(ServerPlayer player, String reason) {
		player.displayClientMessage(Component.translatable("sf_cobblemon_carry_on.deny." + reason), true);
	}

	/** Llamado justo después de que Carry On guarde la entidad en su NBT. */
	public static void markIfOwned(Entity entity, CompoundTag entityTag) {
		if (entity instanceof PokemonEntity pokemonEntity && entityTag != null) {
			Pokemon pokemon = pokemonEntity.getPokemon();
			if (pokemon.getOwnerUUID() != null) {
				entityTag.putUUID(KEY_OWNED_POKEMON, pokemon.getUuid());
				entityTag.putUUID(KEY_OWNER, pokemon.getOwnerUUID());
			}
		}
	}

	public static boolean isOwnedMarker(CompoundTag entityTag) {
		return entityTag != null && entityTag.hasUUID(KEY_OWNED_POKEMON);
	}

	/**
	 * Suelta un Pokémon propio: busca el Pokémon real en el equipo del dueño por UUID y lo saca en
	 * {@code pos}. Si ya no está en el equipo (PC, intercambio, liberado), ya está fuera, está
	 * debilitado o hay combate, no se crea nada: el Pokémon sigue a salvo donde esté.
	 *
	 * @param sendOut false al morir: no se saca, simplemente se queda en su Poké Ball.
	 */
	public static void placeOwnedPokemon(ServerPlayer player, ServerLevel level, CompoundTag entityTag, Vec3 pos, boolean sendOut) {
		UUID pokemonId = entityTag.getUUID(KEY_OWNED_POKEMON);
		if (!sendOut) {
			return;
		}
		Pokemon pokemon = party(player).get(pokemonId);
		if (pokemon == null) {
			deny(player, "gone");
			return;
		}
		PokemonEntity existing = pokemon.getEntity();
		if (existing != null && !existing.isRemoved()) {
			deny(player, "already_out");
			return;
		}
		if (pokemon.isFainted() || BattleRegistry.getBattleByParticipatingPlayer(player) != null) {
			deny(player, "returned");
			return;
		}
		pokemon.sendOut(level, pos, null, sent -> kotlin.Unit.INSTANCE);
	}

	private static PlayerPartyStore party(ServerPlayer player) {
		return Cobblemon.INSTANCE.getStorage().getParty(player);
	}
}
