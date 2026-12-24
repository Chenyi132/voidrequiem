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
        boolean built;

        static Arena load(CompoundTag tag) {
            Arena a = new Arena();
            a.spawned = tag.getBoolean("spawned");
            a.built = tag.getBoolean("built");
            return a;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            tag.putBoolean("spawned", spawned);
            tag.putBoolean("built", built);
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
    public static void fall(net.minecraftforge.event.TickEvent.PlayerTickEvent e) {
        if (e.player instanceof ServerPlayer p && p.level().dimension() == ABYSS && p.getY() < 20) {
            p.resetFallDistance();
            p.teleportTo(p.serverLevel(), 0.5, 64, 0.5, p.getYRot(), p.getXRot());
        }
    }

    private static ItemStack enchanted(net.minecraft.world.item.Item item, net.minecraft.world.item.enchantment.Enchantment ench) {
        ItemStack stack = new ItemStack(item);
        stack.enchant(ench, 5);
        return stack;
    }

    private static void kit(ServerPlayer p) {
        if (data(p).getBoolean("vr_started")) return;
        data(p).putBoolean("vr_started", true);
        for (ItemStack s : new ItemStack[]{enchanted(Items.NETHERITE_SWORD, net.minecraft.world.item.enchantment.Enchantments.SHARPNESS),
                enchanted(Items.BOW, net.minecraft.world.item.enchantment.Enchantments.POWER_ARROWS),
                new ItemStack(Items.ARROW, 64), new ItemStack(Items.GOLDEN_APPLE, 16), new ItemStack(Items.COOKED_BEEF, 32),
                new ItemStack(Items.DIAMOND_HELMET), new ItemStack(Items.DIAMOND_CHESTPLATE),
                new ItemStack(Items.DIAMOND_LEGGINGS), new ItemStack(Items.DIAMOND_BOOTS)})
            if (!p.getInventory().add(s)) p.drop(s, false);
        p.sendSystemMessage(Component.literal("§9Has llegado al Abismo. Derrota a NØX para escapar."));
    }

    // todos los clerigos venden el portal
    @SubscribeEvent
    public static void trade(net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract e) {
        if (e.getLevel().isClientSide || !(e.getTarget() instanceof net.minecraft.world.entity.npc.Villager v)
                || v.getVillagerData().getProfession() != net.minecraft.world.entity.npc.VillagerProfession.CLERIC) return;
        var offers = v.getOffers();
        if (offers.stream().anyMatch(o -> o.getResult().is(VoidRequiem.KEY.get()))) return;
        offers.add(new net.minecraft.world.item.trading.MerchantOffer(new ItemStack(Items.EMERALD, 16),
                new ItemStack(VoidRequiem.KEY.get()), 3, 10, 0.05f));
    }

    static void reset(ServerLevel abyss) {
        Arena arena = abyss.getDataStorage().computeIfAbsent(Arena::load, Arena::new, "voidrequiem_arena");
        arena.spawned = false;
        arena.setDirty();
    }

    static void portal(ServerPlayer p) {
        if (p.isOnPortalCooldown()) {
            p.setPortalCooldown();
            return;
        }
        p.setPortalCooldown();
        if (p.level().dimension() != ABYSS) trap(p);
        else p.displayClientMessage(Component.literal("§5El portal está sellado. Derrota a NØX."), true);
    }

    private static boolean trap(ServerPlayer p) {
        ServerLevel abyss = p.server.getLevel(ABYSS);
        if (abyss == null) return false;
        Arena arena = abyss.getDataStorage().computeIfAbsent(Arena::load, Arena::new, "voidrequiem_arena");
        if (!arena.built) {
            Islands.build(abyss);
            arena.built = true;
            arena.setDirty();
        }
        p.teleportTo(abyss, 0.5, 64, 0.5, 0, 0);
        kit(p);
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
        data(p).putBoolean("vr_escaped", false);
        p.teleportTo(home, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 0, 0);
        p.sendSystemMessage(Component.literal("§5Has escapado del Abismo."));
    }
}
