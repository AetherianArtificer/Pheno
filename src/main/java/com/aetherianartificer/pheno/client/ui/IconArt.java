package com.aetherianartificer.pheno.client.ui;

import com.aetherianartificer.pheno.PhenoHooks;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Draws whatever a pack named as an icon: an item, or a texture of its own. */
public final class IconArt {

    private IconArt() {}

    /** True when this icon names a texture rather than an item id. */
    public static boolean isTexture(String icon) {
        return icon != null && icon.endsWith(".png");
    }

    /** The item an icon names, or empty when it names a texture or an item that is not installed. */
    public static ItemStack stack(String icon) {
        if (icon == null || icon.isEmpty() || isTexture(icon)) return ItemStack.EMPTY;
        ResourceLocation id = ResourceLocation.tryParse(icon);
        if (id == null) return ItemStack.EMPTY;
        return BuiltInRegistries.ITEM.getOptional(id).map(ItemStack::new).orElse(ItemStack.EMPTY);
    }

    /** Draws a 16x16 icon scaled about its top-left corner, false when it named nothing drawable. */
    public static boolean draw(GuiGraphics g, String icon, float x, float y, float scale) {
        if (icon == null || icon.isEmpty()) return false;
        if (isTexture(icon)) {
            ResourceLocation synced = PhenoHooks.clientTexture(icon);
            ResourceLocation tex = synced != null ? synced : ResourceLocation.tryParse(icon);
            if (tex == null) return false;
            int size = Math.max(1, Math.round(16 * scale));
            g.blit(tex, Math.round(x), Math.round(y), size, size, 0f, 0f, 1, 1, 1, 1);
            return true;
        }
        ItemStack stack = stack(icon);
        if (stack.isEmpty()) return false;
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1f);
        g.renderItem(stack, 0, 0);
        g.pose().popPose();
        return true;
    }

    /** The same, centred on {@code cx, cy}. */
    public static boolean drawCentred(GuiGraphics g, String icon, float cx, float cy, float scale) {
        return draw(g, icon, cx - 8 * scale, cy - 8 * scale, scale);
    }
}
