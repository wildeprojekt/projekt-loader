package org.wildeprojekt.loader.client;

import lombok.extern.slf4j.Slf4j;
import net.fabricmc.api.ClientModInitializer;

@Slf4j
public class ProjektLoaderClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        LOGGER.info("Projekt Loader initialized.");
    }
}