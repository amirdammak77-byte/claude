package com.amir.trade;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * The Trade-A-Nator screen.
 *   [ input ]  +  [ emerald cost ]  ->  [ result ]      [ TRADE ]
 *                     [ sell an arm and a leg ]
 * Works with the vanilla chest screen, so it needs no client-side GUI code.
 */
public class TradeMenu extends ChestMenu {
    static final int IN = 10, PLUS = 11, COST = 12, ARROW = 13, OUT = 14, BUTTON = 16, ARM = 22, INFO = 4;
    private static final int SIZE = 27;

    private final SimpleContainer box;
    private final ServerPlayer owner;

    private TradeMenu(int id, Inventory inv, ServerPlayer owner, SimpleContainer box) {
        super(MenuType.GENERIC_9x3, id, inv, box, 3);
        this.box = box;
        this.owner = owner;
        refresh();
    }

    public static void open(ServerPlayer p) {
        SimpleContainer box = new SimpleContainer(SIZE);
        p.openMenu(new SimpleMenuProvider((id, inv, pl) -> new TradeMenu(id, inv, p, box),
                Component.literal("Trade-A-Nator").withStyle(ChatFormatting.DARK_GREEN)));
        Fx.sound(p.level(), p.position(), SoundEvents.VILLAGER_TRADE, 1f, 1f);
    }

    /** Looks an item up by id, so a renamed item can't break the build. */
    private static Item item(String id, Item fallback) {
        Item i = BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(id));
        return (i == null || i == Items.AIR) ? fallback : i;
    }

    private static final Item GRAY_PANE = item("gray_stained_glass_pane", Items.BARRIER);
    private static final Item LIME_PANE = item("lime_stained_glass_pane", Items.EMERALD_BLOCK);
    private static final Item RED_PANE = item("red_stained_glass_pane", Items.REDSTONE_BLOCK);

    private static String fmt(long n) { return NumberFormat.getIntegerInstance(Locale.US).format(n); }

    private static ItemStack icon(Item item, Component name, Component... lore) {
        ItemStack s = new ItemStack(item);
        s.set(DataComponents.ITEM_NAME, name);
        if (lore.length > 0) {
            List<Component> l = new ArrayList<>();
            for (Component c : lore) l.add(c);
            s.set(DataComponents.LORE, new ItemLore(l));
        }
        return s;
    }

    private static Component t(String s, ChatFormatting... f) { return Component.literal(s).withStyle(f); }

    /** Redraws every decoration slot from the current input item. */
    private void refresh() {
        ItemStack pane = icon(GRAY_PANE, Component.literal(" "));
        for (int i = 0; i < SIZE; i++) if (i != IN) box.setItem(i, pane.copy());

        int ep = ModAttachments.getEp(owner);
        box.setItem(INFO, icon(Items.EMERALD, t("Your emeralds: " + fmt(ep), ChatFormatting.GREEN, ChatFormatting.BOLD),
                t("Put ANY item in the left slot", ChatFormatting.GRAY),
                t("or a <Chat> word from Chat Time", ChatFormatting.GRAY)));
        box.setItem(PLUS, icon(LIME_PANE, t("+", ChatFormatting.GREEN, ChatFormatting.BOLD)));
        box.setItem(ARROW, icon(Items.ARROW, t("→", ChatFormatting.WHITE, ChatFormatting.BOLD)));

        int sold = ModAttachments.getArms(owner);
        box.setItem(ARM, sold >= Trades.MAX_ARMS
                ? icon(Items.SKELETON_SKULL, t("No body parts left!", ChatFormatting.DARK_RED))
                : icon(Items.BONE, t("Sell an Arm and a Leg", ChatFormatting.RED, ChatFormatting.BOLD),
                    t("-2 ♥ max health", ChatFormatting.RED),
                    t("+" + fmt(Trades.ARM_PRICE) + " emeralds", ChatFormatting.GREEN),
                    t("Body parts sold: " + sold + "/" + Trades.MAX_ARMS, ChatFormatting.GRAY)));

        ItemStack in = box.getItem(IN);
        if (in.isEmpty()) {
            box.setItem(COST, icon(Items.EMERALD, t("? emeralds", ChatFormatting.GREEN)));
            box.setItem(OUT, icon(Items.BARRIER, t("Put an item to trade", ChatFormatting.GRAY)));
            box.setItem(BUTTON, icon(RED_PANE, t("TRADE", ChatFormatting.RED, ChatFormatting.BOLD)));
            broadcastChanges();
            return;
        }
        Optional<Trades.Offer> offer = Trades.find(in);
        if (offer.isEmpty()) {
            box.setItem(COST, icon(Items.EMERALD, t("—", ChatFormatting.GRAY)));
            box.setItem(OUT, icon(Items.BARRIER, t("The Trader doesn't want this", ChatFormatting.RED)));
            box.setItem(BUTTON, icon(RED_PANE, t("CAN'T TRADE", ChatFormatting.RED, ChatFormatting.BOLD)));
            broadcastChanges();
            return;
        }
        Trades.Offer o = offer.get();
        if (o.kind() == Trades.Kind.SELL) {
            box.setItem(COST, icon(Items.EMERALD, t("0 emeralds", ChatFormatting.GREEN)));
            ItemStack em = icon(Items.EMERALD, t("+" + fmt(o.cost()) + " emeralds", ChatFormatting.GREEN, ChatFormatting.BOLD));
            em.setCount(Math.max(1, Math.min(64, o.cost() / Trades.SELL_PER_ITEM)));
            box.setItem(OUT, em);
            box.setItem(BUTTON, icon(LIME_PANE, t("SELL", ChatFormatting.GREEN, ChatFormatting.BOLD),
                    t("Click to sell the whole stack", ChatFormatting.GRAY)));
        } else {
            boolean afford = ep >= o.cost();
            box.setItem(COST, icon(Items.EMERALD, t(fmt(o.cost()) + " emeralds", afford ? ChatFormatting.GREEN : ChatFormatting.RED, ChatFormatting.BOLD),
                    t("You have " + fmt(ep), ChatFormatting.GRAY)));
            box.setItem(OUT, o.result().get());
            box.setItem(BUTTON, afford
                    ? icon(LIME_PANE, t("TRADE", ChatFormatting.GREEN, ChatFormatting.BOLD), t("Click to trade!", ChatFormatting.GRAY))
                    : icon(RED_PANE, t("Not enough emeralds", ChatFormatting.RED, ChatFormatting.BOLD),
                        t("Need " + fmt(o.cost() - ep) + " more", ChatFormatting.GRAY)));
        }
        broadcastChanges();
    }

    private void doTrade() {
        ItemStack in = box.getItem(IN);
        Optional<Trades.Offer> offer = Trades.find(in);
        if (offer.isEmpty()) {
            Fx.sound(owner.level(), owner.position(), SoundEvents.VILLAGER_NO, 1f, 1f);
            return;
        }
        Trades.Offer o = offer.get();
        ServerLevel l = owner.level();
        if (o.kind() == Trades.Kind.SELL) {
            box.setItem(IN, ItemStack.EMPTY);
            EmeraldPoints.give(owner, o.cost());
        } else {
            if (ModAttachments.getEp(owner) < o.cost()) {
                Fx.sound(l, owner.position(), SoundEvents.VILLAGER_NO, 1f, 1f);
                return;
            }
            ModAttachments.addEp(owner, -o.cost());
            in.shrink(o.consume());
            box.setItem(IN, in.isEmpty() ? ItemStack.EMPTY : in);
            ItemStack result = o.result().get();
            Fx.give(owner, result);
        }
        Fx.sound(l, owner.position(), SoundEvents.VILLAGER_YES, 1f, 1f);
        Fx.sound(l, owner.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1f, 1.5f);
        Fx.particles(l, ParticleTypes.HAPPY_VILLAGER, owner.position().add(0, 1, 0), 25, 0.6, 0);
    }

    private void sellArm() {
        int sold = ModAttachments.getArms(owner);
        if (sold >= Trades.MAX_ARMS) return;
        ModAttachments.setArms(owner, sold + 1);
        Trades.applyArms(owner);
        EmeraldPoints.give(owner, Trades.ARM_PRICE);
        Fx.sound(owner.level(), owner.position(), SoundEvents.PLAYER_HURT, 1f, 0.7f);
        Fx.title(owner, Component.literal(""), t("Sold an Arm and a Leg!", ChatFormatting.RED));
    }

    @Override
    public void clicked(int slotId, int button, ContainerInput type, Player player) {
        // No dragging / double-click collecting: they could steal the decoration items.
        if (type == ContainerInput.QUICK_CRAFT || type == ContainerInput.PICKUP_ALL || type == ContainerInput.CLONE) {
            sendAllDataToRemote();
            return;
        }
        if (slotId >= 0 && slotId < SIZE && slotId != IN) {
            if (type == ContainerInput.PICKUP) {
                if (slotId == BUTTON) doTrade();
                else if (slotId == ARM) sellArm();
            }
            refresh();
            sendAllDataToRemote();
            return;
        }
        super.clicked(slotId, button, type, player);
        refresh();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index == IN) {
            if (!this.moveItemStackTo(stack, SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (index >= SIZE) {
            if (!this.moveItemStackTo(stack, IN, IN + 1, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public void removed(Player player) {
        ItemStack in = box.removeItemNoUpdate(IN);
        for (int i = 0; i < SIZE; i++) box.setItem(i, ItemStack.EMPTY);
        super.removed(player);
        if (!in.isEmpty() && player instanceof ServerPlayer sp) Fx.give(sp, in);
    }
}
