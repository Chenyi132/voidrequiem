package com.voidrequiem;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.client.event.EntityRenderersEvent;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

@Mod.EventBusSubscriber(modid = VoidRequiem.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class Client {
    @SubscribeEvent
    static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(VoidRequiem.NOX.get(), NoxRenderer::new);
    }

    @SubscribeEvent
    static void sky(net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent e) {
        e.register(new ResourceLocation(VoidRequiem.ID, "abyss"), new net.minecraft.client.renderer.DimensionSpecialEffects(
                Float.NaN, false, net.minecraft.client.renderer.DimensionSpecialEffects.SkyType.NONE, false, false) {
            @Override
            public net.minecraft.world.phys.Vec3 getBrightnessDependentFogColor(net.minecraft.world.phys.Vec3 color, float brightness) {
                return color;
            }

            @Override
            public boolean isFoggyAt(int x, int z) { return false; }
        });
    }

    static class NoxRenderer extends GeoEntityRenderer<Nox> {
        NoxRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new DefaultedEntityGeoModel<>(new ResourceLocation(VoidRequiem.ID, "nox"), true));
            addRenderLayer(new AutoGlowingGeoLayer<>(this));
            shadowRadius = 4.5f;
            withScale(3.0f);
        }

        protected float getDeathMaxRotation(Nox nox) { return 0; }
    }
}
