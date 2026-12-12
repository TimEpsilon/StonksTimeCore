package com.github.timepsilon.entity.client;

import com.github.timepsilon.Core;
import com.github.timepsilon.entity.custom.DebtCollectorEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** A man in a suit, with the player model and the debt collector skin */
public class DebtCollectorRenderer extends HumanoidMobRenderer<DebtCollectorEntity, HumanoidModel<DebtCollectorEntity>> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(Core.MODID, "textures/entities/debt_collector.png");

    public DebtCollectorRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5f);
    }

    @Override
    public ResourceLocation getTextureLocation(DebtCollectorEntity entity) {
        return TEXTURE;
    }

    @Override
    protected boolean shouldShowName(DebtCollectorEntity entity) {
        return false;
    }
}
