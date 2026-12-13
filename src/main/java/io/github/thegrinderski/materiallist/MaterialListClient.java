package io.github.thegrinderski.materiallist;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client-Einstiegspunkt. Die Mod laeuft nur auf dem Client und schickt nichts Eigenes an den Server.
 */
public class MaterialListClient implements ClientModInitializer {
	public static final String MOD_ID = "materiallist";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitializeClient() {
		LOGGER.info("Material List geladen");
	}
}
