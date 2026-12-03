/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.client;

import com.alexguha.masterwork.block.MasterworkTableBlockEntity;
import com.alexguha.masterwork.network.RecipeView;
import com.alexguha.masterwork.recipe.GridMatch;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Arrays;
import java.util.Optional;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * The table's top shows its grid: each ghost lies flat on its cell of the gold grid, and rises to float, turning
 * slowly, while the player looking has enough of its ingredient (as the server counted for them). A cell eases between
 * the two over half a second. During a craft each cell empties as its items land on it.
 */
public class MasterworkTableRenderer implements BlockEntityRenderer<MasterworkTableBlockEntity> {
    /** The centres of the top's three rows and columns, in sixteenths: between the gold lines of its texture */
    private static final float[] CELL_CENTRES = {2.5F, 8F, 13.5F};
    /** An item a cell wide: a cell is 5 pixels of 16 */
    private static final float SCALE = 0.3F;
    /** How far a ready cell's item floats above the top, and how much it bobs */
    private static final float FLOAT_HEIGHT = 0.27F;
    private static final float BOB = 0.03F;
    /** How much of the way between lying and floating a cell moves each tick */
    private static final float LIFT_PER_TICK = 0.1F;

    private final ItemRenderer itemRenderer;

    public MasterworkTableRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(MasterworkTableBlockEntity table, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int packedLight, int packedOverlay) {
        Level level = table.getLevel();
        if (level == null || table.grid().isEmpty()) {
            return;
        }
        float time = level.getGameTime() + partialTick;
        int light = LevelRenderer.getLightColor(level, table.getBlockPos().above());
        int landed = ClientDrawIns.landedCells(level, table.getBlockPos(), time);
        Optional<RecipeView> recipe = Optional.ofNullable(table.selectedId()).flatMap(ClientRecipes::byId);
        int[] ingredientOfCell = ingredientOfCell(table, recipe);
        int ready = recipe.isPresent() ? table.readyCells() : 0;
        float[] lift = table.lift();
        float step = Mth.clamp(time - table.liftTime(), 0, 5) * LIFT_PER_TICK;
        table.setLiftTime(time);
        for (int cell = 0; cell < MasterworkTableBlockEntity.CELLS; cell++) {
            ItemStack ghost = table.grid().getItem(cell);
            if (ghost.isEmpty() || (landed & 1 << cell) != 0) {
                continue;
            }
            float target = (ready & 1 << cell) != 0 ? 1 : 0;
            lift[cell] += Mth.clamp(target - lift[cell], -step, step);
            float eased = lift[cell] * lift[cell] * (3 - 2 * lift[cell]);
            ItemStack shown = shown(ghost, ingredientOfCell[cell], recipe, time);
            boolean block = itemRenderer.getModel(shown, level, null, 0).isGui3d();
            // lying, an item rests on the top: a flat one just above it, a block's cube by half its height
            float resting = block ? 0.08F : 0.01F;
            float floating = FLOAT_HEIGHT + BOB * Mth.sin(time * 0.08F + cell);
            pose.pushPose();
            pose.translate(CELL_CENTRES[cell % 3] / 16, 1 + Mth.lerp(eased, resting, floating), CELL_CENTRES[cell / 3] / 16);
            pose.mulPose(Axis.YP.rotationDegrees(eased * (time * 2 + cell * 40)));   // a slow turn while floating
            pose.mulPose(Axis.YP.rotationDegrees(180));                             // lying, its top towards north
            pose.mulPose(Axis.XP.rotationDegrees(90 * (1 - eased)));                 // flat on the top, upright floating
            pose.scale(SCALE, SCALE, SCALE);
            itemRenderer.renderStatic(shown, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers,
                level, (int) table.getBlockPos().asLong() + cell);
            pose.popPose();
        }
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
        return new AABB(table.getBlockPos()).expandTowards(0, 0.5, 0);
    }
}
