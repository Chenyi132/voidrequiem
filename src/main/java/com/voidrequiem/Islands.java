package com.voidrequiem;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public class Islands {
    public static void build(ServerLevel level) {
        RandomSource random = RandomSource.create(132);
        island(level, random, 0, 63, 8, 42);
        for (int i = 0; i < 14; i++) {
            double a = Math.PI * 2 * i / 14;
            int far = 68 + random.nextInt(30);
            island(level, random, (int) (Math.cos(a) * far), 52 + random.nextInt(32),
                    8 + (int) (Math.sin(a) * far), 5 + random.nextInt(8));
        }
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * (i + 0.5) / 8;
            pillar(level, (int) (Math.cos(a) * 33), 8 + (int) (Math.sin(a) * 33), 10 + random.nextInt(14));
        }
    }

    private static void set(ServerLevel level, int x, int y, int z, Block block) {
        level.setBlock(new BlockPos(x, y, z), block.defaultBlockState(), 2);
    }

    private static void island(ServerLevel level, RandomSource random, int cx, int top, int cz, int radius) {
        for (int x = -radius; x <= radius; x++)
            for (int z = -radius; z <= radius; z++) {
                double edge = 1 - Math.sqrt(x * x + z * z) / radius;
                if (edge < 0) continue;
                int depth = 2 + (int) (edge * radius * 0.45) + random.nextInt(3);
                for (int d = 0; d < depth; d++) {
                    Block block = d == 0 ? surface(random) : d < 4 ? Blocks.BLUE_TERRACOTTA : Blocks.DEEPSLATE;
                    set(level, cx + x, top - d, cz + z, block);
                }
                boolean centre = cx == 0 && Math.abs(x) < 10 && Math.abs(z) < 24;
                if (!centre && random.nextInt(90) == 0) {
                    int height = 2 + random.nextInt(5);
                    for (int h = 1; h <= height; h++)
                        set(level, cx + x, top + h, cz + z, h == height ? Blocks.SEA_LANTERN : Blocks.BLUE_ICE);
                }
            }
    }

    private static Block surface(RandomSource random) {
        int n = random.nextInt(100);
        return n < 55 ? Blocks.WARPED_WART_BLOCK : n < 75 ? Blocks.BLUE_CONCRETE : n < 92 ? Blocks.DARK_PRISMARINE : n < 97 ? Blocks.LAPIS_BLOCK : Blocks.SEA_LANTERN;
    }

    private static void pillar(ServerLevel level, int cx, int cz, int height) {
        for (int y = 64; y < 64 + height; y++)
            for (int x = -1; x <= 1; x++)
                for (int z = -1; z <= 1; z++)
                    set(level, cx + x, y, cz + z, (y % 6 == 0) ? Blocks.LAPIS_BLOCK : Blocks.OBSIDIAN);
        set(level, cx, 64 + height, cz, Blocks.SEA_LANTERN);
        set(level, cx, 65 + height, cz, Blocks.SOUL_LANTERN);
    }
}
