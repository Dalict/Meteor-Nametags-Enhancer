package com.dalict.nametagsenhancer.mixin;

import com.dalict.nametagsenhancer.modules.NametagsEnhancer;
import com.dalict.nametagsenhancer.render.EnhancedNametagRenderer;
import com.dalict.nametagsenhancer.render.WorldSpaceNametagScale;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.render.Nametags;
import meteordevelopment.meteorclient.systems.modules.render.Zoom;
import meteordevelopment.meteorclient.utils.render.NametagUtils;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Set;

@Mixin(Nametags.class)
public abstract class NametagsMixin {
    @Shadow @Final private Setting<Boolean> displayHealth;
    @Shadow @Final private Setting<Boolean> displayPrefix;
    @Shadow @Final private Setting<Boolean> displayGameMode;
    @Shadow @Final private Setting<Boolean> displayDistance;
    @Shadow @Final private Setting<Boolean> displayPing;
    @Shadow @Final private Setting<Boolean> itemCount;
    @Shadow @Final private Setting<Boolean> displayItems;
    @Shadow @Final private Setting<Double> itemSpacing;
    @Shadow @Final private Setting<Boolean> ignoreEmpty;
    @Shadow @Final private Setting<Nametags.Durability> itemDurability;
    @Shadow @Final private Setting<Boolean> displayEnchants;
    @Shadow @Final private Setting<Set<ResourceKey<Enchantment>>> shownEnchantments;
    @Shadow @Final private Setting<Integer> enchantLength;
    @Shadow @Final private Setting<Double> enchantTextScale;
    @Shadow @Final private Setting<meteordevelopment.meteorclient.utils.render.color.SettingColor> background;
    @Shadow @Final private Setting<meteordevelopment.meteorclient.utils.render.color.SettingColor> nameColor;
    @Shadow @Final private Setting<meteordevelopment.meteorclient.utils.render.color.SettingColor> pingColor;
    @Shadow @Final private Setting<meteordevelopment.meteorclient.utils.render.color.SettingColor> gamemodeColor;
    @Shadow @Final private Setting<Nametags.DistanceColorMode> distanceColorMode;
    @Shadow @Final private Setting<meteordevelopment.meteorclient.utils.render.color.SettingColor> distanceColor;
    @Shadow @Final private Vector3d pos;

    @Inject(method = "renderNametagPlayer", at = @At("HEAD"), cancellable = true)
    private void onRenderNametagPlayer(Render2DEvent event, Player player, boolean shadow, CallbackInfo ci) {
        NametagsEnhancer enhancer = Modules.get().get(NametagsEnhancer.class);
        if (enhancer == null || !enhancer.isActive()) return;

        EnhancedNametagRenderer.Style style = new EnhancedNametagRenderer.Style(
            displayHealth.get(),
            displayPrefix.get(),
            displayGameMode.get(),
            displayDistance.get(),
            displayPing.get(),
            displayItems.get(),
            itemSpacing.get(),
            ignoreEmpty.get(),
            itemDurability.get(),
            displayEnchants.get(),
            shownEnchantments.get(),
            enchantLength.get(),
            enchantTextScale.get(),
            background.get(),
            nameColor.get(),
            pingColor.get(),
            gamemodeColor.get(),
            distanceColorMode.get(),
            distanceColor.get()
        );

        EnhancedNametagRenderer.render(event, player, shadow, pos, style, enhancer);
        ci.cancel();
    }

    @Inject(method = "renderNametagItem", at = @At("HEAD"), cancellable = true)
    private void onRenderNametagItem(GuiGraphicsExtractor graphics, ItemStack stack, boolean shadow, CallbackInfo ci) {
        NametagsEnhancer enhancer = Modules.get().get(NametagsEnhancer.class);
        if (enhancer == null || !enhancer.isActive() || !enhancer.droppedItemOptimization.get()) return;

        EnhancedNametagRenderer.renderDroppedItem(graphics, stack, shadow, pos, enhancer, itemCount.get());
        ci.cancel();
    }

    @Redirect(
        method = "onRender2D",
        at = @At(
            value = "INVOKE",
            target = "Lmeteordevelopment/meteorclient/utils/render/NametagUtils;to2D(Lorg/joml/Vector3d;D)Z"
        )
    )
    private boolean redirectTo2D(Vector3d entityPos, double configuredScale) {
        NametagsEnhancer enhancer = Modules.get().get(NametagsEnhancer.class);
        if (enhancer == null || !enhancer.isActive() || !enhancer.worldSpaceScale.get()) {
            return NametagUtils.to2D(entityPos, configuredScale);
        }

        double targetTotal = WorldSpaceNametagScale.computeTotalScale(entityPos, configuredScale, enhancer);
        if (targetTotal <= 0) {
            return NametagUtils.to2D(entityPos, configuredScale);
        }

        // NametagUtils.to2D multiplies its scale argument by Zoom.getScaling().
        Zoom zoom = Modules.get().get(Zoom.class);
        double zoomScale = zoom != null ? Math.max(0.01, zoom.getScaling()) : 1.0;

        // distanceScaling=false skips the old distance formula; targetTotal already contains the
        // exact world-space scaling.
        return NametagUtils.to2D(entityPos, targetTotal / zoomScale, false);
    }
}
