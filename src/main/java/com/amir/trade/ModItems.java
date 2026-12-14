package com.amir.trade;

import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public final class ModItems {
    private ModItems() {}

    public static final List<Item> ALL = new ArrayList<>();

    public static final Item TRADE_A_NATOR = ability("trade_a_nator", Ability.TRADE_A_NATOR, 10);
    public static final Item GOLDEN_GUN = ability("golden_gun", Ability.GOLDEN_GUN, 6);
    public static final Item BAZOOKA = ability("bazooka", Ability.BAZOOKA, 40);
    public static final Item WATER_BALLOON = ability("water_balloon", Ability.WATER_BALLOON, 10);
    public static final Item CLOUD_PUMP = ability("cloud_pump", Ability.CLOUD_PUMP, 60);
    public static final Item ENDER_PARTICLE = ability("ender_particle", Ability.ENDER_PARTICLE, 20);
    public static final Item FLYING_HAMMER = ability("flying_hammer", Ability.FLYING_HAMMER, 40);
    public static final Item TREE_FALLER = ability("tree_faller", Ability.TREE_FALLER, 20);
    public static final Item DESERT_INFI_BOTTLE = ability("desert_infi_bottle", Ability.DESERT_INFI_BOTTLE, 100);
    public static final Item GOAT_ARMY = ability("goat_army", Ability.GOAT_ARMY, 1200);
    public static final Item MEGA_WARDEN = ability("mega_warden", Ability.MEGA_WARDEN, 40);
    public static final Item BRIANNA = ability("brianna", Ability.BRIANNA, 40);
    public static final Item CHAT_TIME = ability("chat_time", Ability.CHAT_TIME, 10);
    /** The item you get after typing a word in chat with Chat Time. Holds the word in custom data. */
    public static final Item CHAT_MESSAGE = register("chat_message", Item::new, 16);

    private static Item ability(String name, Ability ability, int cooldown) {
        return register(name, props -> new AbilityItem(props, ability, cooldown), 1);
    }

    private static Item register(String name, Function<Item.Properties, Item> factory, int stack) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, TradeMod.id(name));
        Item item = factory.apply(new Item.Properties().setId(key).stacksTo(stack));
        Registry.register(BuiltInRegistries.ITEM, key, item);
        ALL.add(item);
        return item;
    }

    public static void init() {
        ResourceKey<CreativeModeTab> tabKey = ResourceKey.create(Registries.CREATIVE_MODE_TAB, TradeMod.id("tab"));
        CreativeModeTab tab = FabricItemGroup.builder()
                .icon(() -> new ItemStack(TRADE_A_NATOR))
                .title(Component.translatable("itemGroup.trade"))
                .displayItems((params, output) -> {
                    for (Item i : ALL) if (i != CHAT_MESSAGE) output.accept(i);
                })
                .build();
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, tabKey, tab);
    }
}
