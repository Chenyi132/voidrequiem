package com.voidrequiem;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

public class VoidKey extends Item {
    public VoidKey() {
        super(new Item.Properties().stacksTo(16));
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        if (ctx.getClickedFace() != Direction.UP) return InteractionResult.PASS;
        BlockPos base = ctx.getClickedPos().above();
        Direction side = ctx.getHorizontalDirection().getClockWise();
        for (int x = -1; x <= 2; x++)
            for (int y = 0; y <= 4; y++)
                if (!level.getBlockState(base.relative(side, x).above(y)).canBeReplaced()) return InteractionResult.FAIL;
        if (!level.isClientSide) {
            for (int x = -1; x <= 2; x++)
                for (int y = 0; y <= 4; y++) {
                    boolean frame = x == -1 || x == 2 || y == 0 || y == 4;
                    level.setBlock(base.relative(side, x).above(y), frame ? Blocks.CRYING_OBSIDIAN.defaultBlockState()
                            : VoidRequiem.PORTAL.get().defaultBlockState(), 3);
                }
            if (ctx.getPlayer() == null || !ctx.getPlayer().getAbilities().instabuild) ctx.getItemInHand().shrink(1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
