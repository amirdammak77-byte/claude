package com.amir.trade;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Every special item: right-click runs its ability on the server, then a cooldown starts. */
public class AbilityItem extends Item {
    private final Ability ability;
    private final int cooldown;

    public AbilityItem(Properties properties, Ability ability, int cooldown) {
        super(properties);
        this.ability = ability;
        this.cooldown = cooldown;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
        if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
            boolean used = Abilities.run(ability, sl, sp, stack, hand);
            if (used && cooldown > 0) sp.getCooldowns().addCooldown(stack, cooldown);
        }
        return InteractionResult.SUCCESS;
    }
}
