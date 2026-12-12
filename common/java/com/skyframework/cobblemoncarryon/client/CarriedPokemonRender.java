package com.skyframework.cobblemoncarryon.client;

import com.cobblemon.mod.common.CobblemonEntities;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.skyframework.cobblemoncarryon.CobblemonCarryOn;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;

/**
 * Solo cliente. Entidad que se DIBUJA en brazos cuando se lleva un Pokémon.
 *
 * <p>El bug: Carry On reconstruye la entidad desde el NBT en cada fotograma ({@code EntityType.create(nbt)}).
 * En el cliente {@code PokemonEntity.load} decodifica el compuesto "Pokemon" con {@code Pokemon.CLIENT_CODEC}, que no
 * entiende el formato de guardado del servidor: falla, y Cobblemon lo sustituye por un Pokémon nuevo de especie
 * ALEATORIA ({@code createSidedPokemon}). Resultado: cada frame una especie distinta.
 *
 * <p>Aquí se decodifica con el códec de servidor ({@code Pokemon.loadFromNBT}, solo datos, funciona en el cliente) y la
 * entidad se guarda en caché mientras dure la carga (mismo NBT), en vez de crear una por fotograma. Es solo visual: el
 * Pokémon real sigue donde estaba (equipo del jugador) y al soltarlo se saca ese, no esta copia.
 */
public final class CarriedPokemonRender {
	private static final Map<UUID, Cached> CACHE = new HashMap<>();
	private static boolean warned;

	private record Cached(CompoundTag tag, Entity entity) {
	}

	private CarriedPokemonRender() {
	}

	public static boolean isPokemon(CompoundTag entityTag) {
		return "cobblemon:pokemon".equals(entityTag.getString("id")) && entityTag.contains("Pokemon");
	}

	/** @return la entidad a dibujar, o null si no se pudo construir (entonces se deja hacer a Carry On). */
	public static Entity get(Player player, CompoundTag entityTag) {
		Cached cached = CACHE.get(player.getUUID());
		if (cached != null && cached.entity.level() == player.level() && cached.tag.equals(entityTag)) {
			return cached.entity;
		}
		Entity entity = build(player.level(), entityTag);
		if (entity == null) {
			CACHE.remove(player.getUUID());
			return null;
		}
		CACHE.put(player.getUUID(), new Cached(entityTag.copy(), entity));
		return entity;
	}

	private static Entity build(Level level, CompoundTag entityTag) {
		try {
			Pokemon pokemon = Pokemon.Companion.loadFromNBT(level.registryAccess(), entityTag.getCompound("Pokemon"));
			PokemonEntity entity = new PokemonEntity(level, pokemon, CobblemonEntities.POKEMON);
			// En el servidor estos datos los copia el delegado de servidor; aquí no existe. El render del modelo usa los
			// aspectos (shiny, forma regional, género...) y la escala, no el objeto Pokemon.
			entity.getEntityData().set(PokemonEntity.Companion.getASPECTS(), new HashSet<>(pokemon.getAspects()));
			entity.getEntityData().set(PokemonEntity.Companion.getSCALE_MODIFIER(), pokemon.getScaleModifier());
			return entity;
		} catch (RuntimeException e) {
			if (!warned) {
				warned = true;
				CobblemonCarryOn.LOGGER.warn("No se pudo reconstruir el Pokémon cargado para dibujarlo", e);
			}
			return null;
		}
	}
}
