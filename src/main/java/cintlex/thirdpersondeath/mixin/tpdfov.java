package cintlex.thirdpersondeath.mixin;
import cintlex.thirdpersondeath.ThirdPersonDeath;
import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public class tpdfov {
	@Shadow private boolean detached;
	@Shadow private Vec3 position;
	@Shadow private net.minecraft.world.entity.Entity entity;

	// 26.4 bakes FOV into the projection matrix inside calculateFov; getFov() only reads that field.
	@Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
	private void scalefovondeathscreen(float partialTick, CallbackInfoReturnable<Float> cir) {
		if (ThirdPersonDeath.isZoom()) {
			float progress = ThirdPersonDeath.zoomprogress();
			float fovs = 90.0f;
			float fove = 115.0f;
			float playerfov = fovs + (fove - fovs) * progress;
			cir.setReturnValue(playerfov);
		}
	}

	// setRotation writes the view quaternion from its arguments. Changing the fields afterwards
	// no longer moves the camera, so the lean has to be applied to the angles themselves.
	@ModifyVariable(method = "setRotation", at = @At("HEAD"), ordinal = 0, argsOnly = true)
	private float tiltDeathYaw(float yRot) {
		if (ThirdPersonDeath.isZoom() && this.detached) {
			return yRot + ThirdPersonDeath.getTilt() * 0.85f;
		}
		return yRot;
	}

	@ModifyVariable(method = "setRotation", at = @At("HEAD"), ordinal = 1, argsOnly = true)
	private float tiltDeathPitch(float xRot) {
		if (ThirdPersonDeath.isZoom() && this.detached) {
			return xRot + ThirdPersonDeath.getTilt() * 0.2f;
		}
		return xRot;
	}

	@Inject(method = "update", at = @At("RETURN"))
	private void applySmoothDeathCamPullback(net.minecraft.client.DeltaTracker delta, CallbackInfo ci) {
		if (ThirdPersonDeath.isZoom()) {
			float dist = ThirdPersonDeath.deathCamDist();
			if (dist > 0.01f && this.entity != null) {
				// Force detached for 3p body view
				this.detached = true;
				// Calculate eye position
				Vec3 entityPos = this.entity.position();
				float eyeH = this.entity.getEyeHeight();
				Vec3 eye = entityPos.add(0, eyeH, 0);
				// Look direction (forward)
				Vec3 look = this.entity.getViewVector(1.0f);
				// Pull camera back from eye along -look
				Vec3 newPos = eye.add(look.scale(-dist));
				this.position = newPos;
			}
		}
	}
}
