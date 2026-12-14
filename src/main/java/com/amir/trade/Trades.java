package com.amir.trade;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/** The trade table: which item (or chat word) turns into what, and how many emeralds it costs. */
public final class Trades {
    private Trades() {}

    public enum Kind { TRADE, SELL }

    /** One offer shown in the Trade-A-Nator. */
    public record Offer(Kind kind, int cost, Supplier<ItemStack> result, int consume) {}

    private record Entry(Supplier<ItemStack> out, int cost) {}

    private static final Map<Item, Entry> ITEM_TRADES = new LinkedHashMap<>();
    private static final Map<String, Entry> WORD_TRADES = new LinkedHashMap<>();

    public static final int SELL_PER_ITEM = 10;
    public static final int ARM_PRICE = 2500;
    public static final int MAX_ARMS = 5;

    private static Supplier<ItemStack> of(Item i, int n) { return () -> new ItemStack(i, n); }

    static {
        // item in -> special item out (like the trades in the video)
        ITEM_TRADES.put(Items.GOLD_INGOT, new Entry(of(ModItems.GOLDEN_GUN, 1), 500));
        ITEM_TRADES.put(Items.BEEF, new Entry(of(ModItems.BAZOOKA, 1), 2000));          // cow <-> rocket launcher
        ITEM_TRADES.put(Items.CLAY_BALL, new Entry(of(ModItems.WATER_BALLOON, 1), 250));
        ITEM_TRADES.put(Items.FEATHER, new Entry(of(ModItems.CLOUD_PUMP, 1), 1000));
        ITEM_TRADES.put(Items.ENDER_PEARL, new Entry(of(ModItems.ENDER_PARTICLE, 1), 1500));
        ITEM_TRADES.put(Items.IRON_INGOT, new Entry(of(ModItems.FLYING_HAMMER, 1), 5000));
        ITEM_TRADES.put(Items.GLASS_BOTTLE, new Entry(of(ModItems.DESERT_INFI_BOTTLE, 1), 5555));
        ITEM_TRADES.put(Items.GOAT_HORN, new Entry(of(ModItems.GOAT_ARMY, 1), 50000));
        ITEM_TRADES.put(Items.ECHO_SHARD, new Entry(of(ModItems.MEGA_WARDEN, 1), 100000));
        ITEM_TRADES.put(Items.BOOK, new Entry(of(ModItems.CHAT_TIME, 1), 100));
        ITEM_TRADES.put(Items.PAPER, new Entry(of(ModItems.TRADE_A_NATOR, 1), 50));

        // chat words -> items
        WORD_TRADES.put("my wife", new Entry(of(ModItems.BRIANNA, 1), 50000));
        WORD_TRADES.put("brianna", new Entry(of(ModItems.BRIANNA, 1), 50000));
        WORD_TRADES.put("diamonds", new Entry(of(Items.DIAMOND, 16), 5000));
        WORD_TRADES.put("emeralds", new Entry(of(Items.EMERALD, 32), 3000));
        WORD_TRADES.put("netherite", new Entry(of(Items.NETHERITE_INGOT, 1), 20000));
        WORD_TRADES.put("elytra", new Entry(of(Items.ELYTRA, 1), 100000));
        WORD_TRADES.put("totem", new Entry(of(Items.TOTEM_OF_UNDYING, 1), 30000));
        WORD_TRADES.put("god apple", new Entry(of(Items.ENCHANTED_GOLDEN_APPLE, 1), 40000));
        WORD_TRADES.put("dragon egg", new Entry(of(Items.DRAGON_EGG, 1), 500000));
        WORD_TRADES.put("bazooka", new Entry(of(ModItems.BAZOOKA, 1), 4000));
        WORD_TRADES.put("golden gun", new Entry(of(ModItems.GOLDEN_GUN, 1), 1000));
        WORD_TRADES.put("goat army", new Entry(of(ModItems.GOAT_ARMY, 1), 100000));
        WORD_TRADES.put("mega warden", new Entry(of(ModItems.MEGA_WARDEN, 1), 200000));
    }

    public static boolean isModItem(ItemStack s) {
        return ModItems.ALL.contains(s.getItem());
    }

    public static String wordOf(ItemStack s) {
        CustomData data = s.get(DataComponents.CUSTOM_DATA);
        if (data == null) return "";
        return data.copyTag().getStringOr("word", "");
    }

    public static ItemStack makeChatItem(String word) {
        ItemStack stack = new ItemStack(ModItems.CHAT_MESSAGE);
        CompoundTag tag = new CompoundTag();
        tag.putString("word", word.toLowerCase(Locale.ROOT).trim());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        stack.set(DataComponents.ITEM_NAME, Component.literal("<Chat> " + word.trim()).withStyle(ChatFormatting.WHITE));
        return stack;
    }

    /** Finds what the item in the input slot can be traded for. Never null for a non-empty stack (sell is the fallback). */
    public static Optional<Offer> find(ItemStack in) {
        if (in.isEmpty()) return Optional.empty();

        if (in.is(ModItems.CHAT_MESSAGE)) {
            String w = wordOf(in);
            Entry e = WORD_TRADES.get(w);
            if (e != null) return Optional.of(new Offer(Kind.TRADE, e.cost(), e.out(), 1));
            return wordToAnyItem(w);
        }

        if (in.is(ItemTags.AXES)) return Optional.of(new Offer(Kind.TRADE, 3000, of(ModItems.TREE_FALLER, 1), 1));

        Entry e = ITEM_TRADES.get(in.getItem());
        if (e != null) return Optional.of(new Offer(Kind.TRADE, e.cost(), e.out(), 1));

        if (isModItem(in)) return Optional.empty();

        // "Trade anything": everything else can be sold for emeralds.
        int gain = in.getCount() * SELL_PER_ITEM;
        return Optional.of(new Offer(Kind.SELL, gain, () -> new ItemStack(Items.EMERALD), in.getCount()));
    }

    /** Any word that is a Minecraft item works too: "diamond sword", "tnt", "cakes"... */
    private static Optional<Offer> wordToAnyItem(String word) {
        if (word.isEmpty()) return Optional.empty();
        String id = word.replace(' ', '_');
        boolean plural = false;
        Item item = lookup(id);
        if (item == null && id.endsWith("s")) {
            item = lookup(id.substring(0, id.length() - 1));
            plural = item != null;
        }
        if (item == null || item == Items.AIR) return Optional.empty();
        int count = plural ? Math.min(16, new ItemStack(item).getMaxStackSize()) : 1;
        int cost = priceOf(id) * count;
        Item fi = item;
        int fc = count;
        return Optional.of(new Offer(Kind.TRADE, cost, () -> new ItemStack(fi, fc), 1));
    }

    private static Item lookup(String path) {
        Identifier rid = Identifier.tryParse("minecraft:" + path);
        if (rid == null) return null;
        return BuiltInRegistries.ITEM.getOptional(rid).orElse(null);
    }

    private static int priceOf(String id) {
        if (id.contains("netherite")) return 20000;
        if (id.contains("diamond")) return 3000;
        if (id.contains("emerald")) return 1500;
        if (id.contains("gold")) return 800;
        if (id.contains("iron")) return 500;
        if (id.contains("spawn_egg")) return 10000;
        return 300;
    }

    // ---------------------------------------------------------------- body parts

    public static void applyArms(ServerPlayer p) {
        AttributeInstance hp = p.getAttribute(Attributes.MAX_HEALTH);
        if (hp == null) return;
        int sold = ModAttachments.getArms(p);
        for (int i = 1; i <= MAX_ARMS; i++) {
            Identifier mid = TradeMod.id("arm_" + i);
            hp.removeModifier(mid);
            if (i <= sold) hp.addPermanentModifier(new AttributeModifier(mid, -4.0, AttributeModifier.Operation.ADD_VALUE));
        }
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }

    public static void starterKit(ServerPlayer p) {
        Boolean got = p.getAttached(ModAttachments.GOT_KIT);
        if (got != null && got) return;
        p.setAttached(ModAttachments.GOT_KIT, true);
        p.getInventory().add(new ItemStack(ModItems.TRADE_A_NATOR));
        p.getInventory().add(new ItemStack(ModItems.CHAT_TIME));
        Fx.title(p, Component.literal("TRADE ANYTHING").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
                Component.literal("Earn emeralds. Trade anything.").withStyle(ChatFormatting.GRAY));
    }
}
