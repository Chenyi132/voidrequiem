package com.voidrequiem;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class VoidPortal extends Block {
    public VoidPortal() {
        super(Properties.of().noCollission().noOcclusion().strength(0.5f).lightLevel(s -> 11).noLootTable());
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (entity instanceof ServerPlayer p) Story.portal(p);
    }
}
