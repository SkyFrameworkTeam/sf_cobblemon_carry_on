package com.skyframework.cobblemoncarryon;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;

/** Entrada Fabric: solo carga la config (al iniciar y en cada arranque de servidor). */
public class CobblemonCarryOnMod implements ModInitializer {
	@Override
	public void onInitialize() {
		CocConfig.load(FabricLoader.getInstance().getConfigDir());
		ServerLifecycleEvents.SERVER_STARTING.register(server -> CocConfig.load(FabricLoader.getInstance().getConfigDir()));
	}
}
