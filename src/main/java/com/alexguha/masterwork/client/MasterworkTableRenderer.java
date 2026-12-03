/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.client;

// import com.alexguha.masterwork.MasterworkTable;   // the orbiting lights
import com.alexguha.masterwork.block.MasterworkTableBlock;
import com.alexguha.masterwork.block.MasterworkTableBlockEntity;
import com.alexguha.masterwork.network.RecipeView;
import com.alexguha.masterwork.recipe.GridMatch;
import com.mojang.blaze3d.vertex.PoseStack;
// import com.mojang.blaze3d.vertex.VertexConsumer;   // the orbiting lights
import com.mojang.math.Axis;
import java.util.Arrays;
import java.util.Optional;
// import net.minecraft.client.Minecraft;   // the orbiting lights
import net.minecraft.client.renderer.LevelRenderer;
// import net.minecraft.client.renderer.LightTexture;   // the orbiting lights
import net.minecraft.client.renderer.MultiBufferSource;
// import net.minecraft.client.renderer.RenderType;   // the orbiting lights
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
// import net.minecraft.resources.ResourceLocation;   // the orbiting lights
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
// import org.joml.Quaternionf;   // the orbiting lights

/**
 * The table's top shows its grid: each ghost lies flat on its cell of the gold grid, and rises to float, turning
 * slowly, while the player looking has enough of its ingredient (as the server counted for them). A cell eases between
 * the two over half a second. During a craft each cell empties as its items land on it. (Three lights orbiting the
 * table are written but set aside: the commented code below.)
 */
public class MasterworkTableRenderer implements BlockEntityRenderer<MasterworkTableBlockEntity> {
    /** An item a cell wide: a cell is 5 pixels of 16 */
    private static final float SCALE = 0.3F;
    /** How far a ready cell's item floats above the top, and how much it bobs */
    private static final float FLOAT_HEIGHT = 0.27F;
    private static final float BOB = 0.03F;
    /** How much of the way between lying and floating a cell moves each tick */
    private static final float LIFT_PER_TICK = 0.1F;
    /** How fast a floating item turns, in degrees a tick */
    private static final float SPIN_PER_TICK = 2;

    // The orbiting lights, set aside for now (the user, 2026-12-03: "maybe later"): three small lights circling the
    // table, each on a helix winding up and down its height. To bring them back, uncomment these constants, the call
    // in render, renderLights with quad and vertex, the culling box and the imports.
    // private static final ResourceLocation LIGHT =
    //     ResourceLocation.fromNamespaceAndPath(MasterworkTable.MODID, "textures/misc/orbit_light.png");
    // private static final int LIGHTS = 3;
    // /** How far from the table's middle the lights circle, and the height they wind through */
    // private static final float ORBIT_RADIUS = 0.8F;
    // private static final float ORBIT_LOW = 0.15F;
    // private static final float ORBIT_HIGH = 1.05F;
    // /** One turn around the table every 4 seconds; up and down once every 2.5 turns */
    // private static final float TURN_PER_TICK = Mth.TWO_PI / 80;
    // private static final float TURNS_PER_WIND = 2.5F;
    // /** The light's size (half its width, in blocks), and its fading trail: points, and ticks between them */
    // private static final float LIGHT_SIZE = 0.07F;
    // private static final int TRAIL = 10;
    // private static final float TRAIL_STEP = 0.8F;

    private final ItemRenderer itemRenderer;

    public MasterworkTableRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(MasterworkTableBlockEntity table, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int packedLight, int packedOverlay) {
        Level level = table.getLevel();
        if (level == null) {
            return;
        }
        float time = level.getGameTime() + partialTick;
        // renderLights(table, time, pose, buffers);   // the orbiting lights, set aside
        if (table.grid().isEmpty()) {
            return;
        }
        int light = LevelRenderer.getLightColor(level, table.getBlockPos().above());
        int landed = ClientDrawIns.landedCells(level, table.getBlockPos(), time);
        Optional<RecipeView> recipe = Optional.ofNullable(table.selectedId()).flatMap(ClientRecipes::byId);
        int[] ingredientOfCell = ingredientOfCell(table, recipe);
        int ready = recipe.isPresent() ? table.readyCells() : 0;
        float[] lift = table.lift();
        float[] spin = table.spin();
        float elapsed = Mth.clamp(time - table.liftTime(), 0, 5);
        float step = elapsed * LIFT_PER_TICK;
        table.setLiftTime(time);
        Direction facing = MasterworkTableBlock.facing(table.getBlockState());
        for (int cell = 0; cell < MasterworkTableBlockEntity.CELLS; cell++) {
            ItemStack ghost = table.grid().getItem(cell);
            if (ghost.isEmpty() || (landed & 1 << cell) != 0) {
                continue;
            }
            float target = (ready & 1 << cell) != 0 ? 1 : 0;
            float before = ease(lift[cell]);
            lift[cell] += Mth.clamp(target - lift[cell], -step, step);
            float eased = ease(lift[cell]);
            if (target > 0) {
                // turning, faster the higher it is
                spin[cell] = Mth.wrapDegrees(spin[cell] + elapsed * SPIN_PER_TICK * eased);
            } else {
                // settling: the turn unwinds the shortest way, reaching its lying angle as it lands
                spin[cell] = before > 0 ? Mth.wrapDegrees(spin[cell]) * eased / before : 0;
            }
            ItemStack shown = shown(ghost, ingredientOfCell[cell], recipe, time);
            boolean block = itemRenderer.getModel(shown, level, null, 0).isGui3d();
            // lying, an item rests on the top: a flat one just above it, a block's cube by half its height
            float resting = block ? 0.08F : 0.01F;
            float floating = FLOAT_HEIGHT + BOB * Mth.sin(time * 0.08F + cell);
            pose.pushPose();
            Vec3 centre = MasterworkTableBlock.cellCentre(facing, cell);
            pose.translate(centre.x, 1 + Mth.lerp(eased, resting, floating), centre.z);
            pose.mulPose(Axis.YP.rotationDegrees(spin[cell]));                       // a slow turn while floating
            pose.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));            // lying, its top away from the front
            pose.mulPose(Axis.XP.rotationDegrees(90 * (1 - eased)));                 // flat on the top, upright floating
            pose.scale(SCALE, SCALE, SCALE);
            itemRenderer.renderStatic(shown, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers,
                level, (int) table.getBlockPos().asLong() + cell);
            pose.popPose();
        }
    }

    // /** The lights, each followed by a trail of fading, shrinking copies of itself along its path */
    // private static void renderLights(MasterworkTableBlockEntity table, float time, PoseStack pose, MultiBufferSource buffers) {
    //     VertexConsumer consumer = buffers.getBuffer(RenderType.eyes(LIGHT));
    //     Quaternionf facingCamera = Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation();
    //     long seed = table.getBlockPos().asLong();
    //     float start = (seed & 0xFF) / 255F * Mth.TWO_PI;   // tables side by side don't move in step
    //     for (int light = 0; light < LIGHTS; light++) {
    //         for (int point = TRAIL - 1; point >= 0; point--) {
    //             float fade = 1 - point / (float) TRAIL;
    //             float angle = start + (time - point * TRAIL_STEP) * TURN_PER_TICK + light * Mth.TWO_PI / LIGHTS;
    //             float wind = angle / TURNS_PER_WIND + light * Mth.TWO_PI / LIGHTS;
    //             float height = Mth.lerp(0.5F + 0.5F * Mth.sin(wind), ORBIT_LOW, ORBIT_HIGH);
    //             pose.pushPose();
    //             pose.translate(0.5 + ORBIT_RADIUS * Mth.cos(angle), height, 0.5 + ORBIT_RADIUS * Mth.sin(angle));
    //             pose.mulPose(facingCamera);
    //             float size = LIGHT_SIZE * (point == 0 ? 1 : 0.35F + 0.45F * fade);
    //             // additive: the colour is the brightness, fading along the trail
    //             float bright = point == 0 ? 1 : 0.55F * fade * fade;
    //             quad(pose.last(), consumer, size, 1.0F * bright, 0.85F * bright, 0.55F * bright);
    //             pose.popPose();
    //         }
    //     }
    // }
    //
    // private static void quad(PoseStack.Pose pose, VertexConsumer consumer, float size, float red, float green, float blue) {
    //     vertex(pose, consumer, -size, -size, 0, 1, red, green, blue);
    //     vertex(pose, consumer, size, -size, 1, 1, red, green, blue);
    //     vertex(pose, consumer, size, size, 1, 0, red, green, blue);
    //     vertex(pose, consumer, -size, size, 0, 0, red, green, blue);
    // }
    //
    // private static void vertex(PoseStack.Pose pose, VertexConsumer consumer, float x, float y, float u, float v,
    //                            float red, float green, float blue) {
    //     consumer.addVertex(pose, x, y, 0).setColor(red, green, blue, 1.0F).setUv(u, v)
    //         .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 0, 1);
    // }

    private static float ease(float t) {
        return t * t * (3 - 2 * t);
    }

    /** For each cell, the selected recipe's ingredient its ghost stands for, or -1 */
    private static int[] ingredientOfCell(MasterworkTableBlockEntity table, Optional<RecipeView> recipe) {
        int[] ingredientOfCell = new int[MasterworkTableBlockEntity.CELLS];
        Arrays.fill(ingredientOfCell, -1);
        if (recipe.isPresent()) {
            int[] cells = GridMatch.cells(table.grid().getItems(), recipe.get().ingredients());
            for (int i = 0; i < cells.length; i++) {
                ingredientOfCell[cells[i]] = i;
            }
        }
        return ingredientOfCell;
    }

    /** A ghost standing for an ingredient that several items fit (a tag) shows each of them in turn, as in the menu */
    private static ItemStack shown(ItemStack ghost, int ingredient, Optional<RecipeView> recipe, float time) {
        if (ingredient >= 0 && recipe.isPresent()) {
            ItemStack[] items = recipe.get().ingredients().get(ingredient).ingredient().getItems();
            if (items.length > 1) {
                return items[(int) (time / 20) % items.length];
            }
        }
        return ghost;
    }

    /** Floating items rise above the block: NeoForge's culling box, without {@code @Override} for loaders without it */
    public AABB getRenderBoundingBox(MasterworkTableBlockEntity table) {
        // with the orbiting lights: .inflate(ORBIT_RADIUS + LIGHT_SIZE, 0, ORBIT_RADIUS + LIGHT_SIZE) before expandTowards
        return new AABB(table.getBlockPos()).expandTowards(0, 0.5, 0);
    }
}
