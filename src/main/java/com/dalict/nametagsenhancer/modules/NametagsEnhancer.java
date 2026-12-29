package com.dalict.nametagsenhancer.modules;

import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;

/**
 * Settings for the Nametags layout enhancer. The actual rendering is patched into Meteor's
 * Nametags module through mixins and {@link com.dalict.nametagsenhancer.render.EnhancedNametagRenderer}.
 */
public class NametagsEnhancer extends Module {
    private static final String DEFAULT_INFO_ORDER_VALUE = "name, gamemode, ping, health, distance";
    private static final String OLD_DEFAULT_INFO_ORDER_VALUE = "gamemode, name, health, ping, distance";
    private static final String PREVIOUS_DEFAULT_INFO_ORDER_VALUE = "name, gamemode, health, ping, distance";
    private static final List<String> DEFAULT_INFO_ORDER = List.of(
        "name", "gamemode", "ping", "health", "distance"
    );

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    public final Setting<String> infoOrder = sgGeneral.add(new StringSetting.Builder()
        .name("info-order")
        .description("Order of player nametag info separated by commas: name, gamemode, ping, health, distance.")
        .defaultValue(DEFAULT_INFO_ORDER_VALUE)
        .build()
    );

    public final Setting<Double> itemScale = sgGeneral.add(new DoubleSetting.Builder()
        .name("item-scale")
        .description("Scale of the armor and hand items above player nametags.")
        .defaultValue(2.0)
        .min(0.5)
        .sliderRange(0.5, 4.0)
        .build()
    );

    public final Setting<Boolean> worldSpaceScale = sgGeneral.add(new BoolSetting.Builder()
        .name("world-space-scale")
        .description("Matches vanilla nametag 3D world-space size: near tags grow while approaching and scale like vanilla TextDisplay/nametags.")
        .defaultValue(true)
        .build()
    );

    public final Setting<Double> farLockDistance = sgGeneral.add(new DoubleSetting.Builder()
        .name("far-lock-distance")
        .description("Beyond this distance world-space shrinking stops and the tag keeps a fixed screen size (never below the original Nametags minimum) so it stays readable.")
        .defaultValue(50.0)
        .min(0.5)
        .sliderRange(0.5, 100.0)
        .visible(worldSpaceScale::get)
        .build()
    );

    public final Setting<Boolean> mainHandName = sgGeneral.add(new BoolSetting.Builder()
        .name("main-hand-name")
        .description("Shows the main hand item name centered above the nametag.")
        .defaultValue(true)
        .build()
    );

    public final Setting<Double> mainHandNameScale = sgGeneral.add(new DoubleSetting.Builder()
        .name("main-hand-name-scale")
        .description("Text scale of the main hand item name.")
        .defaultValue(0.5)
        .min(0.25)
        .sliderRange(0.25, 1.5)
        .visible(mainHandName::get)
        .build()
    );

    public final Setting<Boolean> durabilityAbove = sgGeneral.add(new BoolSetting.Builder()
        .name("durability-above")
        .description("Moves the original durability text above each item instead of overlapping it.")
        .defaultValue(true)
        .build()
    );

    public final Setting<Double> durabilityScale = sgGeneral.add(new DoubleSetting.Builder()
        .name("durability-scale")
        .description("Text scale of the durability percentage/number above items.")
        .defaultValue(0.5)
        .min(0.1)
        .sliderRange(0.1, 1.5)
        .visible(durabilityAbove::get)
        .build()
    );

    public final Setting<Boolean> droppedItemOptimization = sgGeneral.add(new BoolSetting.Builder()
        .name("dropped-item-optimization")
        .description("Optimizes dropped item labels: all white text, no background and a fixed screen size.")
        .defaultValue(true)
        .build()
    );

    public final Setting<Double> droppedItemSize = sgGeneral.add(new DoubleSetting.Builder()
        .name("dropped-item-size")
        .description("Fixed screen scale of dropped item labels.")
        .defaultValue(1.0)
        .min(0.5)
        .sliderRange(0.5, 5.0)
        .visible(droppedItemOptimization::get)
        .build()
    );

    private final Setting<Boolean> migratedDefaults = sgGeneral.add(new BoolSetting.Builder()
        .name("migrated-defaults")
        .description("Internal marker for one-time default value migration.")
        .defaultValue(false)
        .visible(() -> false)
        .build()
    );

    private final Setting<Boolean> migratedDroppedItemSize = sgGeneral.add(new BoolSetting.Builder()
        .name("migrated-dropped-item-size")
        .description("Internal marker for one-time dropped item size default migration.")
        .defaultValue(false)
        .visible(() -> false)
        .build()
    );

    private final Setting<Boolean> migratedInfoOrderV2 = sgGeneral.add(new BoolSetting.Builder()
        .name("migrated-info-order-v2")
        .description("Internal marker for one-time info order default migration.")
        .defaultValue(false)
        .visible(() -> false)
        .build()
    );

    public NametagsEnhancer() {
        super(Categories.Render, "nametags-enhancer", "Enhances Meteor Nametags with custom info order, item scale and Future-style item layout.");
    }

    @Override
    public void onActivate() {
        if (!migratedDefaults.get()) {
            // Migrate values saved with the previous defaults once, without touching custom values.
            if (OLD_DEFAULT_INFO_ORDER_VALUE.equals(infoOrder.get())) {
                infoOrder.set(DEFAULT_INFO_ORDER_VALUE);
            }
            if (Math.abs(mainHandNameScale.get() - 0.75) < 1e-6) {
                mainHandNameScale.set(0.5);
            }
            migratedDefaults.set(true);
        }

        if (!migratedDroppedItemSize.get()) {
            if (Math.abs(droppedItemSize.get() - 2.0) < 1e-6) {
                droppedItemSize.set(1.0);
            }
            migratedDroppedItemSize.set(true);
        }

        if (!migratedInfoOrderV2.get()) {
            if (PREVIOUS_DEFAULT_INFO_ORDER_VALUE.equals(infoOrder.get())) {
                infoOrder.set(DEFAULT_INFO_ORDER_VALUE);
            }
            migratedInfoOrderV2.set(true);
        }
    }

    public List<String> orderedInfoKeys() {
        LinkedHashSet<String> ordered = new LinkedHashSet<>();
        String raw = infoOrder.get();

        if (raw != null) {
            for (String token : raw.toLowerCase(Locale.ROOT).split("[,\\s]+")) {
                if (!token.isEmpty() && DEFAULT_INFO_ORDER.contains(token)) ordered.add(token);
            }
        }

        // Missing keys keep their default relative order instead of silently disappearing.
        ordered.addAll(DEFAULT_INFO_ORDER);
        return List.copyOf(ordered);
    }
}
