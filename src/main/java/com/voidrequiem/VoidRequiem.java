package com.voidrequiem;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(VoidRequiem.ID)
public class VoidRequiem {
    public static final String ID = "voidrequiem";
    static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ID);
    static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    public static final RegistryObject<EntityType<Nox>> NOX = ENTITIES.register("nox",
            () -> EntityType.Builder.of(Nox::new, MobCategory.MONSTER).sized(6.6f, 14.0f).fireImmune().clientTrackingRange(10).build("nox"));
    static final RegistryObject<Item> EGG = ITEMS.register("nox_spawn_egg",
            () -> new ForgeSpawnEggItem(NOX, 0x0A0010, 0x9A20FF, new Item.Properties()));

    static final RegistryObject<Item> BLADE = ITEMS.register("void_blade", VoidBlade::new);

    static final DeferredRegister<net.minecraft.world.level.block.Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ID);
    static final RegistryObject<net.minecraft.world.level.block.Block> PORTAL = BLOCKS.register("void_portal", VoidPortal::new);
    static final RegistryObject<Item> KEY = ITEMS.register("void_key", VoidKey::new);

    static final RegistryObject<Item> ORB = ITEMS.register("return_orb", ReturnOrb::new);

    public VoidRequiem() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ENTITIES.register(bus);
        ITEMS.register(bus);
        BLOCKS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(NOX.get(), Nox.attributes().build()));
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.SPAWN_EGGS) e.accept(EGG);
            if (e.getTabKey() == CreativeModeTabs.COMBAT) e.accept(BLADE);
            if (e.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) { e.accept(KEY); e.accept(ORB); }
        });
    }
}
