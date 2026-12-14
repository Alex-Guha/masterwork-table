/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemClusterRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.state.ParticleGroupRenderState;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;

/**
 * The draw-ins from 1.21.9, when the particle engine draws each kind of particle through its group: what every
 * {@link DrawInParticle} draws this frame ({@link DrawInParticle#draws}), as item clusters, the way the item pickup
 * particle draws its item. Not culled: a draw-in reaches far from where it stands.
 */
public final class DrawInParticleGroup extends ParticleGroup<DrawInParticle> {
    //? if >=26.1 {
    /*public static final ParticleRenderType TYPE = new ParticleRenderType("masterwork:draw_in", "MWDI");
    *///?} else {
    public static final ParticleRenderType TYPE = new ParticleRenderType("masterwork:draw_in");
    //?}

    public DrawInParticleGroup(ParticleEngine engine) {
        super(engine);
    }

    /** One item cluster, placed relative to the camera */
    private record Instance(ItemClusterRenderState cluster, Vec3 offset, float scale, float spin, int light, long seed) {
    }

    @Override
    public ParticleGroupRenderState extractRenderState(Frustum frustum, Camera camera, float partialTick) {
        ItemModelResolver itemModels = Minecraft.getInstance().getItemModelResolver();
        Vec3 eye = camera.position();
        List<Instance> instances = new ArrayList<>();
        for (DrawInParticle particle : particles) {
            for (DrawInParticle.Draw draw : particle.draws(partialTick)) {
                ItemClusterRenderState cluster = new ItemClusterRenderState();
                itemModels.updateForTopItem(cluster.item, draw.stack(), ItemDisplayContext.GROUND,
                    Minecraft.getInstance().level, null, (int) draw.seed());
                cluster.count = ItemClusterRenderState.getRenderedAmount(draw.stack().getCount());
                //? if neoforge {
                cluster.shouldSpread = true;   // NeoForge's flag; vanilla's clusters always spread
                //?}
                cluster.seed = (int) draw.seed();
                instances.add(new Instance(cluster, draw.pos().subtract(eye), draw.scale(), draw.spin(),
                    particle.light(draw.pos()), draw.seed()));
            }
        }
        return new State(instances);
    }

    private record State(List<Instance> instances) implements ParticleGroupRenderState {
        @Override
        public void submit(SubmitNodeCollector collector, CameraRenderState camera) {
            PoseStack pose = new PoseStack();
            RandomSource random = RandomSource.create();
            for (Instance instance : instances) {
                pose.pushPose();
                pose.translate(instance.offset().x, instance.offset().y, instance.offset().z);
                pose.mulPose(Axis.YP.rotationDegrees(instance.spin()));
                pose.scale(instance.scale(), instance.scale(), instance.scale());
                random.setSeed(instance.seed());
                ItemEntityRenderer.submitMultipleFromCount(pose, collector, instance.light(), instance.cluster(), random);
                pose.popPose();
            }
        }
    }
}
