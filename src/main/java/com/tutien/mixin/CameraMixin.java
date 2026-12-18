package com.tutien.mixin;

import com.tutien.client.CameraController;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Cho phép camera điện ảnh (quỹ đạo / nhìn từ trên trời) ghi đè vị trí camera sau khi vanilla tính xong. */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    protected abstract void setPos(double x, double y, double z);

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "update", at = @At("TAIL"))
    private void tutien$override(BlockView area, Entity focusedEntity, boolean thirdPerson, boolean inverseView,
                                 float tickDelta, CallbackInfo ci) {
        Camera self = (Camera) (Object) this;
        double[] o = CameraController.compute(tickDelta, self.getPos(), self.getYaw(), self.getPitch());
        if (o != null) {
            this.setRotation((float) o[3], (float) o[4]);
            this.setPos(o[0], o[1], o[2]);
        }
    }
}
