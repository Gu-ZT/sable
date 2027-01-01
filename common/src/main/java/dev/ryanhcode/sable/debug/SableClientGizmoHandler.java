package dev.ryanhcode.sable.debug;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.*;

import java.lang.Math;


/**
 * Handler for debug client gizmos
 */
public class SableClientGizmoHandler {

    private Vec3 mouseDir = Vec3.ZERO;
    private boolean enabled = false;
    private @Nullable GizmoSelection selection;

    public void init() {
        // Gizmos are emitted during DebugRenderer#emitGizmos via LevelRendererMixin.
    }

    public void emitGizmos(final float partialTicks) {
        if (!this.enabled) {
            return;
        }

        final Minecraft minecraft = Minecraft.getInstance();
        final ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null) {
            return;
        }

        final SubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) {
            return;
        }

        this.updateMouseDir(minecraft, partialTicks);
        this.updateSelection();

        final int centerColor = ARGB.colorFromFloat(0.4f, 1.0f, 1.0f, 1.0f);
        for (final SubLevel subLevel : container.getAllSubLevels()) {
            final ClientSubLevel clientSubLevel = (ClientSubLevel) subLevel;
            final Pose3dc renderPose = clientSubLevel.renderPose();
            final Vector3dc pos = renderPose.position();

            Gizmos.cuboid(
                    new AABB(pos.x() - 0.1, pos.y() - 0.1, pos.z() - 0.1, pos.x() + 0.1, pos.y() + 0.1, pos.z() + 0.1),
                    GizmoStyle.fill(centerColor)
            );

            for (final Direction.Axis axis : Direction.Axis.VALUES) {
                final Direction dir = Direction.get(Direction.AxisDirection.POSITIVE, axis);
                final Vec3i normal = dir.getUnitVec3i();

                float r = (float) (Math.max(normal.getX(), 0.2) * 0.8);
                float g = (float) (Math.max(normal.getY(), 0.2) * 0.8);
                float b = (float) (Math.max(normal.getZ(), 0.2) * 0.8);

                if (this.selection != null && this.selection.subLevel().equals(clientSubLevel.getUniqueId()) && this.selection.axis() == axis) {
                    r = Math.min(1.0f, r * 1.2f);
                    g = Math.min(1.0f, g * 1.2f);
                    b = Math.min(1.0f, b * 1.2f);
                }

                final Vec3 normalD = new Vec3(normal.getX(), normal.getY(), normal.getZ());
                final Vec3 expandDir = normalD.scale(2.0f);
                final AABB bb = new AABB(0.0, 0.0, 0.0, 0.0, 0.0, 0.0)
                        .inflate(0.04)
                        .move(normalD.scale(0.125))
                        .expandTowards(expandDir)
                        .move(pos.x(), pos.y(), pos.z());

                Gizmos.cuboid(bb, GizmoStyle.fill(ARGB.colorFromFloat(0.9f, r, g, b)));
            }
        }
    }

    public static Vec3 getRay(final Matrix4fc projectionMatrix, final float normalizedMouseX, final float normalizedMouseY) {
        final Vector4f clipCoords = new Vector4f(-normalizedMouseX, -normalizedMouseY, -1.0F, 0.0F);
        final Vector4f eyeSpace = toEyeCoords(projectionMatrix, clipCoords);
        return new Vec3(eyeSpace.x, eyeSpace.y, eyeSpace.z).normalize();
    }

    private static Vector4f toEyeCoords(final Matrix4fc projectionMatrix, final Vector4fc clipCoords) {
        final Matrix4f inverse = (projectionMatrix).invert(new Matrix4f());
        final Vector4f result = new Vector4f(clipCoords.x(), clipCoords.y(), clipCoords.z(), clipCoords.w());
        result.mul(inverse);
        result.set(result.x(), result.y(), 1.0F, 0.0F);
        return result;
    }

    /**
     * Gets the current mouse hover selection
     * @return the current gizmo selection, or null if none is found
     */
    public @Nullable GizmoSelection getSelection() {
        return this.selection;
    }


    public void tickUpdate(final float partialTicks) {
        if (!this.enabled) return;

        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return;
        this.updateMouseDir(minecraft, partialTicks);
        this.updateSelection();
    }

    private void updateSelection() {
        final Minecraft minecraft = Minecraft.getInstance();
        final ClientLevel level = minecraft.level;
        final Vec3 cameraPos = minecraft.gameRenderer.mainCamera().position();

        final PoseStack poseStack = new PoseStack();

        final SubLevelContainer container = SubLevelContainer.getContainer(level);
        assert container != null;

        for (final SubLevel subLevel : container.getAllSubLevels()) {
            final ClientSubLevel clientSubLevel = (ClientSubLevel) subLevel;

            final Pose3dc renderPose = clientSubLevel.renderPose();
            final Vector3d renderPos = renderPose.position().sub(cameraPos.x, cameraPos.y, cameraPos.z, new Vector3d());

            poseStack.pushPose();
            poseStack.translate(renderPos.x, renderPos.y, renderPos.z);

            for (final Direction.Axis axis : Direction.Axis.VALUES) {
                final Direction dir = Direction.get(Direction.AxisDirection.POSITIVE, axis);
                final Vec3i normal = dir.getUnitVec3i();

                final Vec3 normalD = new Vec3(normal.getX(), normal.getY(), normal.getZ());
                final Vec3 expandDir = normalD
                        .scale(2.0f);

                final float inflation = 0.04f;
                final AABB bb = new AABB(0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f).inflate(inflation).move(normalD.scale(0.125)).expandTowards(expandDir);

                if (bb.move(renderPos.x, renderPos.y, renderPos.z).inflate(0.1f).clip(Vec3.ZERO, this.mouseDir.scale(100.0)).isPresent()) {
                    this.selection = new GizmoSelection(clientSubLevel.getUniqueId(), axis);
                    return;
                }
            }
        }

        // No selection found
        this.selection = null;
    }

    private void updateMouseDir(final Minecraft minecraft, final float partialTicks) {
        final LocalPlayer player = minecraft.player;

        final Window window = minecraft.getWindow();
        final MouseHandler mouseHandler = minecraft.mouseHandler;

        final double xPos = mouseHandler.getScaledXPos(window) / (double) window.getGuiScaledWidth() * 2.0 - 1.0;
        final double yPos = mouseHandler.getScaledYPos(window) / (double) window.getGuiScaledHeight() * 2.0 - 1.0;

        final GameRenderer gameRenderer = minecraft.gameRenderer;
        final float fov = gameRenderer.mainCamera().getFov();
        final Matrix4f proj = new Matrix4f().setPerspective(
                (float) Math.toRadians(fov),
                (float) window.getScreenWidth() / (float) Math.max(1, window.getScreenHeight()),
                Camera.PROJECTION_Z_NEAR,
                1000.0F
        );

        final float yaw = player.getViewYRot(partialTicks);
        final float pitch = player.getViewXRot(partialTicks);

        this.mouseDir = getRay(proj, (float) xPos, (float) yPos).xRot((float) -Math.toRadians(pitch)).yRot((float) -Math.toRadians(yaw));
    }

    public void start() {
        final Minecraft minecraft = Minecraft.getInstance();
        minecraft.gui.setScreen(new GizmoScreen());
        this.enabled = true;
    }

    public void stop() {
        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gui.screen() instanceof GizmoScreen) {
            minecraft.gui.setScreen(null);
        }
        this.enabled = false;
    }

    public Vec3 getMouseDir() {
        return this.mouseDir;
    }
}
