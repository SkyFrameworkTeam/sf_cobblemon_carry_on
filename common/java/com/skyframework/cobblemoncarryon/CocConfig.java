package com.skyframework.cobblemoncarryon;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.state.BlockState;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * config/sf_cobblemon_carry_on.json. Las claves que empiezan por "//" son comentarios (mismo estilo
 * que carryon-common.json) y Gson las ignora al leer.
 */
public final class CocConfig {

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private static final String FILE = "sf_cobblemon_carry_on.json";

	private static CocConfig instance = new CocConfig();

	public boolean enabled = true;
	public boolean allowOwnPokemon = true;
	public boolean allowWildPokemon = false;
	public boolean allowUncatchableWildPokemon = false;
	public List<String> allowedBlocks = new ArrayList<>(List.of(
			"cobblemon:healing_machine",
			"cobblemon:display_case",
			"#cobblemon:gilded_chests"));

	// --- Solo visual (cliente): Pokémon en brazos -------------------------------------------------------
	/** Pose de abrazo: brazos rodeando al Pokémon y Pokémon contra el pecho. false = como dibuja Carry On. */
	public boolean hugPose = true;
	/** Desplazamiento del Pokémon en bloques: X = a la derecha del jugador, Y = arriba, Z = hacia delante. */
	public double hugOffsetX = 0.0;
	public double hugOffsetY = 0.0;
	public double hugOffsetZ = 0.0;
	/** Escala máxima del Pokémon en brazos (1 = su tamaño real). Los grandes se reducen solos para no tapar. */
	public double hugMaxScale = 1.0;
	/** Leve balanceo del Pokémon y de los brazos al caminar. */
	public boolean hugWalkSway = true;
	/** Respiración sutil del Pokémon en brazos. */
	public boolean hugBreathing = true;

	public static CocConfig get() {
		return instance;
	}

	public static void load(Path configDir) {
		Path file = configDir.resolve(FILE);
		if (Files.exists(file)) {
			try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
				CocConfig loaded = GSON.fromJson(reader, CocConfig.class);
				if (loaded != null) {
					if (loaded.allowedBlocks == null) {
						loaded.allowedBlocks = new ArrayList<>();
					}
					instance = loaded;
				}
			} catch (IOException | RuntimeException e) {
				CobblemonCarryOn.LOGGER.error("No se pudo leer {}, se usan los valores por defecto", FILE, e);
				instance = new CocConfig();
				return; // no se sobrescribe un archivo que el usuario ha escrito mal
			}
		}
		instance.hugMaxScale = Math.max(0.05, Math.min(instance.hugMaxScale, 2.0));
		// Se reescribe siempre con todas las claves: así los archivos de versiones anteriores reciben las opciones nuevas
		// conservando los valores que ya tenían.
		write(file, instance);
	}

	private static void write(Path file, CocConfig defaults) {
		JsonObject root = new JsonObject();
		root.addProperty("//enabled", "Activa/desactiva todo el mod. Desactivado = Carry On se comporta como siempre (su lista negra bloquea cobblemon:*).");
		root.addProperty("enabled", defaults.enabled);
		root.addProperty("//allowOwnPokemon", "Permite cargar TUS Pokémon sacados de la Poké Ball. Al soltarlo sale el Pokémon real de tu equipo (nunca una copia).");
		root.addProperty("allowOwnPokemon", defaults.allowOwnPokemon);
		root.addProperty("//allowWildPokemon", "Permite cargar Pokémon salvajes (fuera de combate).");
		root.addProperty("allowWildPokemon", defaults.allowWildPokemon);
		root.addProperty("//allowUncatchableWildPokemon", "Permite cargar salvajes marcados como no capturables (jefes, eventos...). Solo si allowWildPokemon=true.");
		root.addProperty("allowUncatchableWildPokemon", defaults.allowUncatchableWildPokemon);
		root.addProperty("//allowedBlocks", "Bloques de Cobblemon que se pueden cargar aunque Carry On tenga cobblemon:* en su lista negra. Formato: modid:bloque o #modid:tag. No añadas bloques de 2 alturas (PC, corral) ni multibloques de fósiles: se romperían.");
		JsonArray blocks = new JsonArray();
		defaults.allowedBlocks.forEach(blocks::add);
		root.add("allowedBlocks", blocks);
		root.addProperty("//hugPose", "(Visual, cliente) Pokémon en brazos con pose de abrazo: brazos rodeándolo y el Pokémon contra el pecho. false = como lo dibuja Carry On.");
		root.addProperty("hugPose", defaults.hugPose);
		root.addProperty("//hugOffset", "(Visual) Mover el Pokémon en brazos, en bloques: X = a tu derecha, Y = arriba, Z = hacia delante. Ej.: hugOffsetY 0.1 lo sube un poco.");
		root.addProperty("hugOffsetX", defaults.hugOffsetX);
		root.addProperty("hugOffsetY", defaults.hugOffsetY);
		root.addProperty("hugOffsetZ", defaults.hugOffsetZ);
		root.addProperty("//hugMaxScale", "(Visual) Escala máxima del Pokémon en brazos (1 = tamaño real, entre 0.05 y 2). Los grandes se reducen solos para no atravesarte ni tapar la cámara.");
		root.addProperty("hugMaxScale", defaults.hugMaxScale);
		root.addProperty("//hugWalkSway", "(Visual) Leve balanceo del Pokémon y de los brazos al caminar.");
		root.addProperty("hugWalkSway", defaults.hugWalkSway);
		root.addProperty("//hugBreathing", "(Visual) Respiración sutil del Pokémon en brazos.");
		root.addProperty("hugBreathing", defaults.hugBreathing);
		try {
			Files.createDirectories(file.getParent());
			Files.writeString(file, GSON.toJson(root), StandardCharsets.UTF_8);
		} catch (IOException e) {
			CobblemonCarryOn.LOGGER.error("No se pudo crear {}", FILE, e);
		}
	}

	public boolean isBlockAllowed(BlockState state) {
		ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
		for (String entry : allowedBlocks) {
			if (entry.startsWith("#")) {
				ResourceLocation tagId = ResourceLocation.tryParse(entry.substring(1));
				if (tagId != null && state.is(TagKey.create(Registries.BLOCK, tagId))) {
					return true;
				}
			} else if (entry.equals(id.toString())) {
				return true;
			}
		}
		return false;
	}
}
