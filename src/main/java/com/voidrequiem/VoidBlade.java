package com.voidrequiem;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;

public class VoidBlade extends SwordItem {
    public VoidBlade() {
        super(Tiers.NETHERITE, 35, -2.0f, new Item.Properties().fireResistant());
    }
}
