/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.legacy;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * {@code ItemEntityRenderer.renderMultipleFromCount} (1.20.5) on 1.20.1: a stack drawn as a dropped item draws it, a
 * few copies scattered by its count, with the item entity renderer's own spread (client only)
 */
public final class ItemClusters {
    private ItemClusters() {
    }

    public static void render(ItemRenderer items, PoseStack pose, MultiBufferSource buffers, int light, ItemStack stack,
                              RandomSource random, Level level) {
        BakedModel model = items.getModel(stack, level, null, 0);
        boolean gui3d = model.isGui3d();
        int copies = stack.getCount() > 48 ? 5 : stack.getCount() > 32 ? 4 : stack.getCount() > 16 ? 3 : stack.getCount() > 1 ? 2 : 1;
        if (!gui3d) {
            pose.translate(0, 0, -0.09375F * (copies - 1) * 0.5F);
        }
        for (int copy = 0; copy < copies; copy++) {
            pose.pushPose();
            if (copy > 0) {
                float spread = gui3d ? 0.15F : 0.075F;
                float x = (random.nextFloat() * 2 - 1) * spread;
                float y = (random.nextFloat() * 2 - 1) * spread;
                float z = gui3d ? (random.nextFloat() * 2 - 1) * spread : 0;
                pose.translate(x, y, z);
            }
            items.render(stack, ItemDisplayContext.GROUND, false, pose, buffers, light, OverlayTexture.NO_OVERLAY, model);
            pose.popPose();
            if (!gui3d) {
                pose.translate(0, 0, 0.09375F);
            }
        }
    }
}
