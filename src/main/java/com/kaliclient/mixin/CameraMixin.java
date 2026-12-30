package com.kaliclient.mixin;

import com.kaliclient.*;
import net.minecraft.client.render.Camera;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow protected abstract void setRotation(float yaw, float pitch);
    @Shadow protected abstract void setPos(Vec3d pos);
    @Shadow protected abstract void moveBy(float x, float y, float z);

    @Inject(method = "update", at = @At("TAIL"))
    private void kali$camera(CallbackInfo ci) {
        if (!CameraState.detached()) return;
        setRotation(CameraState.yaw, CameraState.pitch);
        setPos(CameraState.pos);
        if (!KaliClient.active(KaliClient.Mod.FREECAM)) moveBy(-4, 0, 0);
    }
}
