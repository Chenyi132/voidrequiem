package com.voidrequiem;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = VoidRequiem.ID)
public class Story {
    public static final ResourceKey<Level> ABYSS = ResourceKey.create(Registries.DIMENSION,
            new ResourceLocation(VoidRequiem.ID, "abyss"));

    static class Arena extends SavedData {
        boolean spawned;

        static Arena load(CompoundTag tag) {
            Arena a = new Arena();
            a.spawned = tag.getBoolean("spawned");
            return a;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            tag.putBoolean("spawned", spawned);
            return tag;
        }
    }

    private static CompoundTag data(Player p) {
        CompoundTag all = p.getPersistentData();
        CompoundTag kept = all.getCompound(Player.PERSISTED_NBT_TAG);
        all.put(Player.PERSISTED_NBT_TAG, kept);
        return kept;
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || data(p).getBoolean("vr_started")) return;
        if (!trap(p)) return;
        data(p).putBoolean("vr_started", true);
        for (ItemStack s : new ItemStack[]{new ItemStack(Items.DIAMOND_SWORD), new ItemStack(Items.BOW),
                new ItemStack(Items.ARROW, 64), new ItemStack(Items.GOLDEN_APPLE, 16), new ItemStack(Items.COOKED_BEEF, 32),
                new ItemStack(Items.DIAMOND_HELMET), new ItemStack(Items.DIAMOND_CHESTPLATE),
                new ItemStack(Items.DIAMOND_LEGGINGS), new ItemStack(Items.DIAMOND_BOOTS)})
            p.getInventory().add(s);
        p.sendSystemMessage(Component.literal("§5Has despertado en el Abismo. Derrota a NØX para escapar."));
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && data(p).getBoolean("vr_started")
                && !data(p).getBoolean("vr_escaped")) trap(p);
    }

    private static boolean trap(ServerPlayer p) {
        ServerLevel abyss = p.server.getLevel(ABYSS);
        if (abyss == null) return false;
        p.teleportTo(abyss, 0.5, 64, 0.5, 0, 0);
        Arena arena = abyss.getDataStorage().computeIfAbsent(Arena::load, Arena::new, "voidrequiem_arena");
        if (!arena.spawned) {
            abyss.getChunk(0, 1);
            Nox nox = VoidRequiem.NOX.get().create(abyss);
            if (nox != null) {
                nox.moveTo(0.5, 64, 24.5, 180, 0);
                arena.spawned = abyss.addFreshEntity(nox);
                arena.setDirty();
            }
        }
        return true;
    }

    static void escape(ServerPlayer p) {
        ServerLevel home = p.server.overworld();
        BlockPos pos = home.getSharedSpawnPos();
        data(p).putBoolean("vr_escaped", true);
        p.teleportTo(home, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 0, 0);
        p.sendSystemMessage(Component.literal("§5Has escapado del Abismo."));
    }
}
