package com.skyframework.cobblemoncarryon;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;

/** Entrada NeoForge: solo carga la config (al iniciar y en cada arranque de servidor). */
@Mod(CobblemonCarryOn.MOD_ID)
public class CobblemonCarryOnMod {
	public CobblemonCarryOnMod(IEventBus modBus) {
		CocConfig.load(FMLPaths.CONFIGDIR.get());
		NeoForge.EVENT_BUS.addListener((ServerStartingEvent event) -> CocConfig.load(FMLPaths.CONFIGDIR.get()));
	}
}
