package com.dalict.nametagsenhancer.render;

import com.dalict.nametagsenhancer.modules.NametagsEnhancer;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.renderer.Renderer2D;
import meteordevelopment.meteorclient.renderer.text.TextRenderer;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.player.NameProtect;
import meteordevelopment.meteorclient.systems.modules.render.Freecam;
import meteordevelopment.meteorclient.systems.modules.render.Nametags;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.entity.EntityUtils;
import meteordevelopment.meteorclient.utils.misc.Names;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.meteorclient.utils.render.NametagUtils;
import meteordevelopment.meteorclient.utils.render.RenderUtils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.GameType;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static meteordevelopment.meteorclient.MeteorClient.mc;

/**
 * Future-style player nametag renderer used by NametagsMixin when the enhancer module is active.
 *
 * <p>Layout from bottom to top: ordered info text, 6-slot item row, enchant overlay (left aligned
 * from the top of each icon and extending downwards), durability text above items, and the main
 * hand item name centered at the very top.</p>
 */
public final class EnhancedNametagRenderer {
    private static final Color WHITE = new Color(255, 255, 255);
    private static final Color RED = new Color(255, 25, 25);
    private static final Color AMBER = new Color(255, 105, 25);
    private static final Color GREEN = new Color(25, 252, 25);

    private EnhancedNametagRenderer() {
    }

    public record Style(
        boolean displayHealth,
        boolean displayPrefix,
        boolean displayGameMode,
        boolean displayDistance,
        boolean displayPing,
        boolean displayItems,
        double itemSpacing,
        boolean ignoreEmpty,
        Nametags.Durability itemDurability,
        boolean displayEnchants,
        Set<ResourceKey<Enchantment>> shownEnchantments,
        int enchantLength,
        double enchantTextScale,
        Color background,
        Color nameColor,
        Color pingColor,
        Color gamemodeColor,
        Nametags.DistanceColorMode distanceColorMode,
        Color distanceColor
    ) {
    }

    private record InfoPart(String text, Color color, boolean visible) {
    }

    private record InfoSegment(String text, Color color) {
    }

    private record EnchantLine(String text, Color color) {
    }

    public static void render(Render2DEvent event, Player player, boolean shadow, Vector3d pos,
                              Style style, NametagsEnhancer enhancer) {
        TextRenderer text = TextRenderer.get();
        NametagUtils.begin(pos, event.graphics);

        // Info parts copied from Meteor Nametags, then arranged by the configured order.
        GameType gm = EntityUtils.getGameMode(player);
        String gmText = "BOT";
        if (gm != null) {
            gmText = switch (gm) {
                case SPECTATOR -> "Sp";
                case SURVIVAL -> "S";
                case CREATIVE -> "C";
                case ADVENTURE -> "A";
            };
        }

        String name;
        if (player == mc.player) name = Modules.get().get(NameProtect.class).getName(player.getName().getString());
        else name = style.displayPrefix() ? player.getDisplayName().getString() : player.getName().getString();

        Color nameColor = PlayerUtils.getPlayerColor(player, style.nameColor());

        float absorption = player.getAbsorptionAmount();
        int health = Math.round(player.getHealth() + absorption);
        double healthPercentage = health / (player.getMaxHealth() + absorption);

        Color healthColor;
        if (healthPercentage <= 0.333) healthColor = RED;
        else if (healthPercentage <= 0.666) healthColor = AMBER;
        else healthColor = GREEN;

        int ping = EntityUtils.getPing(player);
        double distance = Math.round(PlayerUtils.distanceToCamera(player) * 10.0) / 10.0;
        Color distanceColor = style.distanceColorMode() == Nametags.DistanceColorMode.Flat
            ? style.distanceColor()
            : EntityUtils.getColorFromDistance(player);
        boolean renderPlayerDistance = player != mc.getCameraEntity()
            || Modules.get().isActive(Freecam.class);

        Map<String, InfoPart> parts = new LinkedHashMap<>();
        parts.put("gamemode", new InfoPart("[" + gmText + "]", style.gamemodeColor(), style.displayGameMode()));
        parts.put("name", new InfoPart(name, nameColor, true));
        parts.put("health", new InfoPart(Integer.toString(health), healthColor, style.displayHealth()));
        parts.put("ping", new InfoPart(ping + "ms", style.pingColor(), style.displayPing()));
        parts.put("distance", new InfoPart("[" + distance + "m]", distanceColor,
            style.displayDistance() && renderPlayerDistance));

        List<InfoSegment> segments = new ArrayList<>(5);
        for (String key : enhancer.orderedInfoKeys()) {
            InfoPart part = parts.get(key);
            if (part == null || !part.visible()) continue;

            String segmentText = segments.isEmpty() ? part.text() : " " + part.text();
            segments.add(new InfoSegment(segmentText, part.color()));
        }

        double width = 0;
        for (InfoSegment segment : segments) width += text.getWidth(segment.text(), shadow);
        double widthHalf = width / 2;
        double heightDown = text.getHeight(shadow);

        drawBg(style.background(), -widthHalf, -heightDown, width, heightDown);

        text.beginBig(event.graphics);
        double hX = -widthHalf;
        double hY = -heightDown;
        for (InfoSegment segment : segments) {
            hX = text.render(segment.text(), hX, hY, segment.color(), shadow);
        }
        text.end();

        ItemStack[] stacks = new ItemStack[6];
        List<List<EnchantLine>> enchantsBySlot = new ArrayList<>(6);
        double[] itemWidths = new double[6];

        double itemScale = enhancer.itemScale.get();
        double iconSize = 16.0 * itemScale;
        double enchantScale = 0.5 * style.enchantTextScale();
        double enchantLineHeight = text.getHeight(shadow) * enchantScale;
        double durabilityScale = enhancer.durabilityScale.get();
        double durabilityLineHeight = text.getHeight(shadow) * durabilityScale;

        boolean hasItems = false;
        boolean anyDurability = false;
        double maxEnchantHeight = 0;

        if (style.displayItems()) {
            for (int i = 0; i < 6; i++) {
                ItemStack stack = getItem(player, i);
                stacks[i] = stack;

                if (!style.ignoreEmpty() || !stack.isEmpty()) {
                    itemWidths[i] = iconSize + style.itemSpacing();
                }

                if (!stack.isEmpty()) hasItems = true;

                List<EnchantLine> lines = style.displayEnchants()
                    ? collectEnchants(stack, style, shadow)
                    : List.of();
                enchantsBySlot.add(lines);

                if (!lines.isEmpty()) {
                    maxEnchantHeight = Math.max(maxEnchantHeight, lines.size() * enchantLineHeight);

                    double maxLineWidth = 0;
                    for (EnchantLine line : lines) {
                        maxLineWidth = Math.max(maxLineWidth,
                            text.getWidth(line.text(), shadow) * enchantScale);
                    }
                    itemWidths[i] = Math.max(itemWidths[i], maxLineWidth);
                }

                if (stack.isDamageableItem() && style.itemDurability() != Nametags.Durability.None) {
                    anyDurability = true;
                }
            }
        } else {
            for (int i = 0; i < 6; i++) {
                stacks[i] = getItem(player, i);
                enchantsBySlot.add(List.of());
            }
        }

        double itemsHeight = hasItems ? iconSize : 0;
        double itemBlockHeight = Math.max(itemsHeight, maxEnchantHeight);
        boolean showItemRow = style.displayItems() && hasItems;
        boolean showDurability = showItemRow && anyDurability;

        // Main hand item name is always shown above the tag by default.
        ItemStack mainHandStack = stacks[0];
        String mainHandTitle = null;
        double mainHandWidth = 0;
        double mainHandHeight = 0;
        double mainHandScale = enhancer.mainHandNameScale.get();

        if (enhancer.mainHandName.get() && mainHandStack != null && !mainHandStack.isEmpty()) {
            mainHandTitle = Names.get(mainHandStack);
            mainHandWidth = text.getWidth(mainHandTitle, shadow) * mainHandScale;
            mainHandHeight = text.getHeight(shadow) * mainHandScale;
        }

        double contentBottom = -heightDown - 7;
        double cursorTop = contentBottom;
        double itemY = 0;
        double durabilityY = 0;
        double mainHandY = 0;

        if (showItemRow) {
            itemY = contentBottom - itemBlockHeight;
            cursorTop = itemY;

            if (showDurability && enhancer.durabilityAbove.get()) {
                durabilityY = itemY - durabilityLineHeight - 1;
                cursorTop = durabilityY;
            }
        }

        if (mainHandTitle != null) {
            double gap = showItemRow ? 2 : 0;
            mainHandY = cursorTop - mainHandHeight - gap;
            cursorTop = mainHandY;
        }

        if (showItemRow) {
            double itemWidthTotal = 0;
            for (double w : itemWidths) itemWidthTotal += w;
            double x = -itemWidthTotal / 2;

            for (int i = 0; i < 6; i++) {
                ItemStack stack = stacks[i];

                RenderUtils.drawItem(event.graphics, stack, (int) x, (int) itemY,
                    (float) itemScale, true, null, false);

                if (stack.isDamageableItem() && style.itemDurability() != Nametags.Durability.None) {
                    text.begin(event.graphics, durabilityScale, false, true);

                    String damageText = switch (style.itemDurability()) {
                        case Percentage ->
                            String.format("%.0f%%", ((stack.getMaxDamage() - stack.getDamageValue()) * 100f)
                                / stack.getMaxDamage());
                        case Total -> Integer.toString(stack.getMaxDamage() - stack.getDamageValue());
                        default -> "err";
                    };
                    Color damageColor = new Color(stack.getBarColor());

                    if (enhancer.durabilityAbove.get()) {
                        double damageWidth = text.getWidth(damageText, shadow);
                        double damageX = x + (iconSize - damageWidth) / 2.0;
                        text.render(damageText, damageX, durabilityY, damageColor.a(255), true);
                    } else {
                        text.render(damageText, (int) x, (int) itemY, damageColor.a(255), true);
                    }

                    text.end();
                }

                List<EnchantLine> lines = enchantsBySlot.get(i);
                if (!lines.isEmpty() && style.displayEnchants()) {
                    text.begin(event.graphics, enchantScale, false, true);

                    double enchantY = itemY;
                    for (EnchantLine line : lines) {
                        text.render(line.text(), x, enchantY, line.color(), shadow);
                        enchantY += text.getHeight(shadow);
                    }

                    text.end();
                }

                x += itemWidths[i];
            }
        }

        if (mainHandTitle != null) {
            text.begin(event.graphics, mainHandScale, false, true);
            text.render(mainHandTitle, -mainHandWidth / 2.0, mainHandY, style.nameColor(), shadow);
            text.end();
        }

        NametagUtils.end(event.graphics);
    }

    /**
     * Renders a dropped item label with all-white text, no background, and a fixed screen-space
     * scale independent of distance.
     */
    public static void renderDroppedItem(GuiGraphicsExtractor graphics, ItemStack stack, boolean shadow,
                                         Vector3d pos, NametagsEnhancer enhancer, boolean showCount) {
        if (stack.isEmpty()) return;

        TextRenderer text = TextRenderer.get();
        double previousScale = NametagUtils.scale;
        NametagUtils.scale = Math.max(0.01, enhancer.droppedItemSize.get());

        try {
            NametagUtils.begin(pos, graphics);

            String name = Names.get(stack);
            String count = " x" + stack.getCount();

            double nameWidth = text.getWidth(name, shadow);
            double countWidth = showCount ? text.getWidth(count, shadow) : 0;
            double widthHalf = (nameWidth + countWidth) / 2.0;
            double heightDown = text.getHeight(shadow);

            text.beginBig(graphics);
            double x = -widthHalf;
            x = text.render(name, x, -heightDown, WHITE, shadow);
            if (showCount) text.render(count, x, -heightDown, WHITE, shadow);
            text.end();

            NametagUtils.end(graphics);
        } finally {
            NametagUtils.scale = previousScale;
        }
    }

    private static List<EnchantLine> collectEnchants(ItemStack stack, Style style, boolean shadow) {
        if (stack.isEmpty() || !style.displayEnchants()) return List.of();

        ItemEnchantments enchantments = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        List<EnchantLine> lines = new ArrayList<>();

        for (Holder<Enchantment> enchantment : enchantments.keySet()) {
            if (enchantment.unwrapKey().isEmpty()) continue;
            if (!style.shownEnchantments().contains(enchantment.unwrapKey().get())) continue;

            String enchantName = Utils.getEnchantSimpleName(enchantment, style.enchantLength())
                + " " + enchantments.getLevel(enchantment);
            Color enchantColor = enchantment.is(EnchantmentTags.CURSE) ? RED : WHITE;
            lines.add(new EnchantLine(enchantName, enchantColor));
        }

        return lines;
    }

    private static ItemStack getItem(Player entity, int index) {
        return switch (index) {
            case 0 -> entity.getMainHandItem();
            case 1 -> entity.getItemBySlot(EquipmentSlot.HEAD);
            case 2 -> entity.getItemBySlot(EquipmentSlot.CHEST);
            case 3 -> entity.getItemBySlot(EquipmentSlot.LEGS);
            case 4 -> entity.getItemBySlot(EquipmentSlot.FEET);
            case 5 -> entity.getOffhandItem();
            default -> ItemStack.EMPTY;
        };
    }

    private static void drawBg(Color background, double x, double y, double width, double height) {
        Renderer2D.COLOR.begin();
        Renderer2D.COLOR.quad(x - 1, y - 1, width + 2, height + 2, background);
        Renderer2D.COLOR.render();
    }
}
