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

    static class NoxRenderer extends GeoEntityRenderer<Nox> {
        NoxRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new DefaultedEntityGeoModel<>(new ResourceLocation(VoidRequiem.ID, "nox"), true));
            addRenderLayer(new AutoGlowingGeoLayer<>(this));
            shadowRadius = 1.5f;
        }

        protected float getDeathMaxRotation(Nox nox) { return 0; }
    }
}
