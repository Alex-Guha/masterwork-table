/*
 * Masterwork Table, 2026 (PolyForm Shield License 1.0.0). See NOTICE and LICENSE.
 */
package com.alexguha.masterwork.legacy;

import java.util.List;
import java.util.Objects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

/** {@code ItemStack}'s and {@code SimpleContainer}'s helpers of later versions, on 1.20.1 (an item's data is its tag) */
public final class Items {
    private Items() {
    }

    /** {@code ItemStack.hashItemAndComponents} (1.20.5) */
    public static int hash(ItemStack stack) {
        return stack.isEmpty() ? 0 : Objects.hash(stack.getItem(), stack.getTag());
    }

    /** {@code ItemStack.listMatches} (1.20.5): the same items, counts and tags, in order */
    public static boolean listMatches(List<ItemStack> a, List<ItemStack> b) {
        if (a.size() != b.size()) {
            return false;
        }
        for (int i = 0; i < a.size(); i++) {
            if (!ItemStack.matches(a.get(i), b.get(i))) {
                return false;
            }
        }
        return true;
    }

    /** {@code SimpleContainer.getItems} (1.20.5): its list itself */
    public static net.minecraft.core.NonNullList<ItemStack> of(SimpleContainer container) {
        return ((com.alexguha.masterwork.mixin.SimpleContainerAccessor) container).masterwork$items();
    }

    /**
     * What a stack sets in its tag beyond what a fresh stack of its item has (a new sword already carries
     * {@code Damage:0}): the stack's own data, as a component patch is from 1.20.5; null when it has none
     */
    public static net.minecraft.nbt.@org.jetbrains.annotations.Nullable CompoundTag ownTag(ItemStack stack) {
        if (stack.getTag() == null) {
            return null;
        }
        net.minecraft.nbt.CompoundTag own = stack.getTag().copy();
        net.minecraft.nbt.CompoundTag fresh = new ItemStack(stack.getItem()).getTag();
        if (fresh != null) {
            for (String key : fresh.getAllKeys()) {
                if (java.util.Objects.equals(fresh.get(key), own.get(key))) {
                    own.remove(key);
                }
            }
        }
        return own.isEmpty() ? null : own;
    }
}
