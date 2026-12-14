package com.amir.trade;

import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Trade Anything - "Minecraft but You Can TRADE Anything".
 * Earn Emerald Points (EP) by breaking blocks and killing mobs, then trade ANY item
 * (or a word you type in chat) for crazy items in the Trade-A-Nator.
 */
public class TradeMod implements ModInitializer {
    public static final String MOD_ID = "trade";
    public static final Logger LOG = LoggerFactory.getLogger("TradeAnything");

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ModAttachments.init();
        ModItems.init();
        EmeraldPoints.init();
        ChatTime.init();
        Bosses.init();
        TradeCommands.init();
        TraderNpc.init();
        LOG.info("Trade Anything loaded - trade anything!");
    }
}
