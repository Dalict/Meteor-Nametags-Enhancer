package com.dalict.nametagsenhancer.render;

import com.dalict.nametagsenhancer.modules.NametagsEnhancer;
import meteordevelopment.meteorclient.renderer.text.TextRenderer;
import meteordevelopment.meteorclient.systems.config.Config;
import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.joml.Vector3fc;

import static meteordevelopment.meteorclient.MeteorClient.mc;

/**
 * Computes the total scale that makes Meteor's nametag text match the world-space size of vanilla
 * name tags and TextDisplay entities.
 *
 * <p>Vanilla renders both at 0.025 blocks per font pixel. Projecting that world height through the
 * current camera gives the exact framebuffer pixel height at a given depth, which is converted into
 * NametagUtils.scale using the local big text height. Beyond far-lock-distance shrinking stops and
 * the original Nametags minimum scale (0.5x) is kept as a readable fixed screen size.</p>
 */
public final class WorldSpaceNametagScale {
    private static final double VANILLA_TEXT_SCALE = 0.025;

    private WorldSpaceNametagScale() {
    }

    /**
     * @return total NametagUtils scale for this frame, or a value <= 0 when vanilla-space
     *         projection is unavailable (caller should fall back to the original scaling).
     */
    public static double computeTotalScale(Vector3d pos, double configuredScale, NametagsEnhancer enhancer) {
        Camera camera = mc.gameRenderer.mainCamera();
        if (camera == null) return -1;

        Vec3 cameraPos = camera.position();
        Vector3fc forward = camera.forwardVector();
        double dx = pos.x - cameraPos.x;
        double dy = pos.y - cameraPos.y;
        double dz = pos.z - cameraPos.z;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);

        // Distance along the camera forward axis (perspective depth).
        double depth = dx * forward.x() + dy * forward.y() + dz * forward.z();
        depth = Math.max(depth, 0.05);

        double farDistance = Math.max(0.5, enhancer.farLockDistance.get());

        if (distance > farDistance) {
            // Freeze projected size at what it would be at farLockDistance.
            depth *= farDistance / distance;
            depth = Math.max(depth, 0.05);
        }

        double fovRadians = Math.toRadians(camera.getFov());
        double projectionY = 1.0 / Math.tan(fovRadians / 2.0);
        double framebufferHeight = mc.getWindow().getHeight();
        double vanillaWorldHeight = mc.font.lineHeight * VANILLA_TEXT_SCALE;
        double vanillaPixels = vanillaWorldHeight * projectionY * framebufferHeight / (2.0 * depth);

        boolean shadow = Config.get().customFont.get();
        double localTextHeight = measureBigTextHeight(shadow);
        if (localTextHeight <= 0) return -1;

        double safeConfigured = Math.max(0.01, configuredScale);

        // Total scale needed for local big text to equal vanilla's projected pixel height.
        // Nametags' scale setting stays a user multiplier relative to its default 1.1.
        double targetTotal = (vanillaPixels / localTextHeight) * (safeConfigured / 1.1);

        // Never shrink below the original Nametags minimum screen size (0.5x configured scale).
        // This also provides a readable fixed screen size at far distances.
        targetTotal = Math.max(targetTotal, safeConfigured * 0.5);
        return targetTotal;
    }

    private static double measureBigTextHeight(boolean shadow) {
        TextRenderer text = TextRenderer.get();
        if (text.isBuilding()) return text.getHeight(shadow);

        try {
            // scaleOnly=true measures the big font without touching any mesh/graphics.
            text.begin(null, 1.0, true, true);
            return text.getHeight(shadow);
        } finally {
            if (text.isBuilding()) text.end();
        }
    }
}
