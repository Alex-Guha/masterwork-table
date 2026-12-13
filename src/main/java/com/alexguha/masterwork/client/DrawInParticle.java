/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.client;

import com.alexguha.masterwork.block.MasterworkBlocks;
import com.alexguha.masterwork.block.MasterworkTableBlock;
import com.alexguha.masterwork.network.DrawIn;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A craft's draw-in: items and stacks leaving their sources one after another and arcing onto their cell of the table's
 * top, then the result rising from the table and flying to the crafter. One particle draws the whole show, as vanilla's
 * item pickup particle draws an item: added straight to the particle engine, so it honours the particle setting itself
 * (half the flights on Decreased, none on Minimal; the result still shows). The timing is {@link DrawIn}'s, the
 * server's own. The show stops if the table goes: breaking it cancels the craft.
 */
public class DrawInParticle extends Particle {
    private static final float ITEM_SCALE = 0.6F;
    private static final float RESULT_SCALE = 0.9F;

    /** One flight: when it leaves, when it lands, and how its arc bends */
    private record Sprite(DrawIn.Flight flight, int launch, int land, double bendX, double bendZ, long seed) {
    }

    private final DrawIn drawIn;
    private final List<Sprite> sprites = new ArrayList<>();
    /**
     * Just above the table's top, at the table's own position: on a ship (Sable) far from where it is seen, so every
     * point drawn is mapped ({@link #seen}); and never this particle's x, y, z, which Sable moves to the ship's world
     * position once, when it is added
     */
    private final Vec3 tableTop;
    private final Vec3 resultStart;
    private final RandomSource clusterRandom = RandomSource.create();
    private int lastLandingSound = -10;

    public DrawInParticle(ClientLevel level, DrawIn drawIn) {
        super(level, drawIn.table().getX() + 0.5, drawIn.table().getY() + 1.0, drawIn.table().getZ() + 0.5);
        this.drawIn = drawIn;
        this.hasPhysics = false;
        this.gravity = 0;
        this.lifetime = drawIn.ticks();
        this.tableTop = Vec3.atCenterOf(drawIn.table()).add(0, 0.5, 0);
        this.resultStart = tableTop.add(0, 0.15, 0);
        ParticleStatus setting = Minecraft.getInstance().options.particles().get();
        for (int i = 0; i < drawIn.flights().size(); i++) {
            boolean shown = switch (setting) {
                case ALL -> true;
                case DECREASED -> i % 2 == 0;
                case MINIMAL -> false;
            };
            if (shown) {
                DrawIn.Flight flight = drawIn.flights().get(i);
                int launch = drawIn.start(i);
                sprites.add(new Sprite(flight, launch, launch + drawIn.travel(flight),
                    (random.nextDouble() - 0.5) * 0.8, (random.nextDouble() - 0.5) * 0.8, random.nextLong()));
            }
        }
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.CUSTOM;
    }

    @Override
    public void tick() {
        age++;
        if (age >= lifetime || !level.getBlockState(drawIn.table()).is(MasterworkBlocks.TABLE.get())) {
            remove();
            return;
        }
        boolean landed = sprites.stream().anyMatch(sprite -> sprite.land() == age);
        if (landed && age - lastLandingSound >= 2) {
            lastLandingSound = age;
            Vec3 at = seen(tableTop, 1);
            level.playLocalSound(at.x, at.y, at.z, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.15F,
                1.4F + random.nextFloat() * 0.6F, false);
        }
        if (age == lifetime - 1) {
            Entity crafter = level.getEntity(drawIn.crafter());
            if (crafter != null) {
                level.playLocalSound(crafter.getX(), crafter.getY(), crafter.getZ(), SoundEvents.ITEM_PICKUP,
                    SoundSource.PLAYERS, 0.2F, (random.nextFloat() - random.nextFloat()) * 1.4F + 2.0F, false);
            }
        }
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        Vec3 camera0 = camera.getPosition();
        float time = age + partialTick;
        PoseStack pose = new PoseStack();
        for (Sprite sprite : sprites) {
            if (time < sprite.launch() || time >= sprite.land()) {
                continue;
            }
            float progress = (time - sprite.launch()) / (sprite.land() - sprite.launch());
            Vec3 pos = arc(from(sprite.flight(), partialTick), seen(cell(sprite.flight().cell()), partialTick), sprite,
                ease(progress));
            float scale = ITEM_SCALE * (1 - 0.3F * progress);
            draw(pose, buffers, camera0, pos, sprite.flight().item(), scale, time * 12 + sprite.seed() % 360, sprite.seed());
        }
        drawResult(pose, buffers, camera0, time, partialTick);
        buffers.endBatch();
    }

    /** The result: it rises from the table, then flies to the crafter as a picked-up item does */
    private void drawResult(PoseStack pose, MultiBufferSource buffers, Vec3 camera, float time, float partialTick) {
        float rises = drawIn.resultRises();
        if (time < rises || drawIn.result().isEmpty()) {
            return;
        }
        float rise = Math.min(1, (time - rises) / DrawIn.RISE_TICKS);
        Vec3 top = seen(resultStart, partialTick).add(0, 0.5 * ease(rise), 0);
        Vec3 pos = top;
        float flying = (time - rises - DrawIn.RISE_TICKS) / DrawIn.TO_CRAFTER_TICKS;
        Entity crafter = level.getEntity(drawIn.crafter());
        if (flying > 0 && crafter != null) {
            Vec3 target = crafter.getPosition(partialTick).add(0, crafter.getBbHeight() * 0.5, 0);
            pos = top.lerp(target, flying * flying);
        }
        draw(pose, buffers, camera, pos, drawIn.result(), RESULT_SCALE * (0.5F + 0.5F * rise), time * 6, 0);
    }

    private void draw(PoseStack pose, MultiBufferSource buffers, Vec3 camera, Vec3 pos, ItemStack stack, float scale,
                      float spin, long seed) {
        pose.pushPose();
        pose.translate(pos.x - camera.x, pos.y - camera.y, pos.z - camera.z);
        pose.mulPose(Axis.YP.rotationDegrees(spin));
        pose.scale(scale, scale, scale);
        clusterRandom.setSeed(seed);
        ItemEntityRenderer.renderMultipleFromCount(Minecraft.getInstance().getItemRenderer(), pose, buffers,
            LevelRenderer.getLightColor(level, BlockPos.containing(pos)), stack, clusterRandom, level);
        pose.popPose();
    }

    /** Where a flight's items come from: the source block, or the crafter as they move */
    private Vec3 from(DrawIn.Flight flight, float partialTick) {
        if (flight.entity() >= 0) {
            Entity entity = level.getEntity(flight.entity());
            if (entity != null) {
                return entity.getPosition(partialTick).add(0, entity.getBbHeight() * 0.5, 0);
            }
        }
        return seen(Vec3.atCenterOf(flight.from()).add(0, 0.25, 0), partialTick);
    }

    /** Where a point of the level is seen this frame: itself, but on a ship where the ship carries it */
    private static Vec3 seen(Vec3 pos, float partialTick) {
        return MasterworkClient.platform().seenAt(pos, partialTick);
    }

    /** Just above the middle of a cell of the table's top, as the table faces */
    private Vec3 cell(int cell) {
        Direction facing = MasterworkTableBlock.facing(level.getBlockState(drawIn.table()));
        return Vec3.atLowerCornerOf(drawIn.table()).add(MasterworkTableBlock.cellCentre(facing, cell)).add(0, 0.1, 0);
    }

    /** A curve from {@code from} to {@code to}, bowed upwards (more the further it goes) and a little aside */
    private static Vec3 arc(Vec3 from, Vec3 to, Sprite sprite, float t) {
        double height = 0.6 + from.distanceTo(to) * 0.15;
        Vec3 control = from.add(to).scale(0.5).add(sprite.bendX(), height, sprite.bendZ());
        double u = 1 - t;
        return from.scale(u * u).add(control.scale(2 * u * t)).add(to.scale(t * t));
    }

    /** Slow out of the source, fast in the middle, slowing onto the table */
    private static float ease(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    /**
     * The particle engine culls particles by their box; this one draws far from where it stands. NeoForge's method,
     * without {@code @Override} so the class compiles on loaders without it.
     */
    public AABB getRenderBoundingBox(float partialTicks) {
        return EVERYWHERE;
    }

    /** NeoForge's {@code AABB.INFINITE}, which other loaders lack */
    private static final AABB EVERYWHERE = new AABB(Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY,
        Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY);
}
