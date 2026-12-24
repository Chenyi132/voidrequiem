package com.voidrequiem;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.Level;

public class VoidBlade extends SwordItem {
    public VoidBlade() {
        super(Tiers.NETHERITE, 35, -2.0f, new Item.Properties().fireResistant());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer p && level.dimension() == Story.ABYSS) Story.escape(p);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
