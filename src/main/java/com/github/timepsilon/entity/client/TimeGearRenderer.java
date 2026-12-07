package com.github.timepsilon.entity.client;

import com.github.timepsilon.entity.custom.TimeGearEntity;
import com.github.timepsilon.utils.TimeUtils;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

import java.util.List;

public class TimeGearRenderer extends GeoEntityRenderer<TimeGearEntity> {

    /** Distance between the gear and the items of the debt ritual */
    private static final float ORBIT_RADIUS = 2.0f;
    /** Degrees per tick the items turn around the gear, slowly */
    private static final float ORBIT_SPEED = 1.2f;
    /** Degrees per tick the items turn on themselves */
    private static final float SPIN_SPEED = 3.0f;

    public TimeGearRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new TimeGearModel());
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }


    @Override
    public void render(TimeGearEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        this.withScale(3);
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        renderDebtItems(entity, partialTick, poseStack, bufferSource, packedLight);
    }

    /** The items to bring float in a circle around the gear, like the items of a vault */
    private void renderDebtItems(TimeGearEntity entity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        List<ItemStack> items = entity.getDebtItems();
        if (items.isEmpty()) return;

        float time = entity.tickCount + partialTick;
        for (int i = 0; i < items.size(); i++) {
            double angle = Math.toRadians(time * ORBIT_SPEED) + i * 2 * Math.PI / items.size();
            double bob = Math.sin(time * 0.05 + i) * 0.1;

            poseStack.pushPose();
            poseStack.translate(Math.cos(angle) * ORBIT_RADIUS, 1.1 + bob, Math.sin(angle) * ORBIT_RADIUS);
            poseStack.mulPose(Axis.YP.rotationDegrees(time * SPIN_SPEED + i * 45));
            poseStack.scale(1.4f, 1.4f, 1.4f);
            Minecraft.getInstance().getItemRenderer().renderStatic(items.get(i), ItemDisplayContext.GROUND,
                    packedLight, OverlayTexture.NO_OVERLAY, poseStack, bufferSource, entity.level(), entity.getId() + i);
            poseStack.popPose();
        }
    }

    /** The timer of the debt ritual is shown in red, above the time of the owner */
    @Override
    protected void renderNameTag(TimeGearEntity entity, Component displayName, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, float partialTick) {
        super.renderNameTag(entity, displayName, poseStack, bufferSource, packedLight, partialTick);

        int seconds = entity.getDebtSeconds();
        if (seconds < 0) return;
        poseStack.pushPose();
        poseStack.translate(0, 0.3, 0);
        super.renderNameTag(entity, Component.literal(TimeUtils.secondsToTime(seconds)).withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                poseStack, bufferSource, packedLight, partialTick);
        poseStack.popPose();
    }
}
