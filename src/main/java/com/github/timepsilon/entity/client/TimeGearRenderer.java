package com.github.timepsilon.entity.client;

import com.github.timepsilon.entity.custom.TimeGearEntity;
import com.github.timepsilon.utils.TimeUtils;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import org.joml.Matrix4f;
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

        // The timer of the debt ritual, in red, above the gear
        int seconds = entity.getDebtSeconds();
        if (seconds >= 0) {
            drawLabel(Component.literal(TimeUtils.secondsToTime(seconds)).withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                    0, 1.9, 0, 1.6f, poseStack, bufferSource);
        }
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

            // The name floats above the item and stays readable, whatever the spin
            drawLabel(items.get(i).getHoverName().copy().withStyle(ChatFormatting.WHITE),
                    Math.cos(angle) * ORBIT_RADIUS, 1.1 + bob + 0.75, Math.sin(angle) * ORBIT_RADIUS, 1.0f, poseStack, bufferSource);
        }
    }

    /** Text facing the camera, like a name tag, at a position relative to the gear */
    private void drawLabel(Component text, double x, double y, double z, float scale, PoseStack poseStack, MultiBufferSource bufferSource) {
        Font font = this.getFont();
        poseStack.pushPose();
        poseStack.translate(x, y, z);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        poseStack.scale(-0.025f * scale, -0.025f * scale, 0.025f * scale);
        Matrix4f matrix = poseStack.last().pose();
        int background = (int) (Minecraft.getInstance().options.getBackgroundOpacity(0.25f) * 255) << 24;
        float offset = -font.width(text) / 2f;
        font.drawInBatch(text, offset, 0, 0x20FFFFFF, false, matrix, bufferSource, Font.DisplayMode.SEE_THROUGH, background, 0xF000F0);
        font.drawInBatch(text, offset, 0, 0xFFFFFFFF, false, matrix, bufferSource, Font.DisplayMode.NORMAL, 0, 0xF000F0);
        poseStack.popPose();
    }

}
