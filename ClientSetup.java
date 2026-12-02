package com.krator.timemod.client;

import com.krator.timemod.KratorMod;
import com.krator.timemod.ModRegistry;
import com.krator.timemod.entity.TimeSpider;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.SpiderRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = KratorMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {}

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ModRegistry.CHRONO_WRAITH.get(), c -> new Humanoid<>(c, ModelLayers.ZOMBIE, "chrono_wraith", 1.0F));
        e.registerEntityRenderer(ModRegistry.CLOCKWORK_SENTINEL.get(), c -> new Humanoid<>(c, ModelLayers.SKELETON, "clockwork_sentinel", 1.1F));
        e.registerEntityRenderer(ModRegistry.CHRONO_GUARDIAN.get(), c -> new Humanoid<>(c, ModelLayers.ZOMBIE, "chrono_guardian", 1.9F));
        e.registerEntityRenderer(ModRegistry.TIME_SPIDER.get(), SpiderR::new);
    }

    /** Универсальный рендерер гуманоидов с собственной текстурой и масштабом. */
    public static class Humanoid<T extends Mob> extends HumanoidMobRenderer<T, HumanoidModel<T>> {
        private final ResourceLocation texture;
        private final float scale;

        public Humanoid(EntityRendererProvider.Context ctx, ModelLayerLocation layer, String name, float scale) {
            super(ctx, new HumanoidModel<T>(ctx.bakeLayer(layer)), 0.5F * scale);
            this.texture = new ResourceLocation(KratorMod.MODID, "textures/entity/" + name + ".png");
            this.scale = scale;
        }

        @Override
        protected void scale(T entity, PoseStack pose, float partial) {
            pose.scale(scale, scale, scale);
        }

        @Override
        public ResourceLocation getTextureLocation(T entity) {
            return texture;
        }
    }

    public static class SpiderR extends SpiderRenderer<TimeSpider> {
        private static final ResourceLocation TEX = new ResourceLocation(KratorMod.MODID, "textures/entity/time_spider.png");

        public SpiderR(EntityRendererProvider.Context ctx) {
            super(ctx);
        }

        @Override
        public ResourceLocation getTextureLocation(TimeSpider entity) {
            return TEX;
        }
    }
}
