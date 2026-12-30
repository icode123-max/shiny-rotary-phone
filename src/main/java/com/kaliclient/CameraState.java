package com.kaliclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import net.minecraft.client.option.Perspective;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public class CameraState {
    public static Vec3d pos;
    public static float yaw, pitch;
    private static boolean detached, xray;
    private static Perspective before;

    public static void tick(MinecraftClient mc) {
        boolean wantXray = KaliClient.active(KaliClient.Mod.XRAY);
        if (wantXray != xray && mc.world != null) { xray = wantXray; mc.worldRenderer.reload(); }

        boolean free = KaliClient.active(KaliClient.Mod.FREECAM);
        boolean want = mc.player != null && (free || KaliClient.active(KaliClient.Mod.FREELOOK));
        if (want && !detached) {
            detached = true;
            yaw = mc.player.getYaw();
            pitch = mc.player.getPitch();
            pos = mc.player.getEyePos();
            before = mc.options.getPerspective();
            mc.options.setPerspective(Perspective.THIRD_PERSON_BACK);
        } else if (!want && detached) {
            detached = false;
            mc.options.setPerspective(before);
            if (mc.player != null) mc.player.input = new KeyboardInput(mc.options);
        }
        if (!detached) return;
        if (!free) {
            if (!(mc.player.input instanceof KeyboardInput)) mc.player.input = new KeyboardInput(mc.options);
            pos = mc.player.getEyePos();
            return;
        }
        mc.player.input = new Input(); // body stands still
        if (mc.currentScreen != null) return;
        var o = mc.options;
        double f = axis(o.forwardKey.isPressed(), o.backKey.isPressed());
        double s = axis(o.leftKey.isPressed(), o.rightKey.isPressed());
        double u = axis(o.jumpKey.isPressed(), o.sneakKey.isPressed());
        double r = Math.toRadians(yaw);
        pos = pos.add((-Math.sin(r) * f + Math.cos(r) * s) * 0.8, u * 0.8, (Math.cos(r) * f + Math.sin(r) * s) * 0.8);
    }

    private static int axis(boolean plus, boolean minus) { return (plus ? 1 : 0) - (minus ? 1 : 0); }

    public static boolean detached() { return detached; }

    public static void look(double dx, double dy) {
        yaw += (float) dx * 0.15f;
        pitch = MathHelper.clamp(pitch + (float) dy * 0.15f, -90, 90);
    }
}
