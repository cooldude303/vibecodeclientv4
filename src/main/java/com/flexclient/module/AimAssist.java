package com.flexclient.module;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Configurable aim assistance for selected living-entity categories in single-player only. */
public final class AimAssist extends Module {
	public static final double MIN_RANGE = 1.0D;
	public static final double MAX_RANGE = 6.0D;
	public static final float MIN_SPEED = 0.25F;
	public static final float MAX_SPEED = 3.0F;
	public static final double MIN_FOV = 10.0D;
	public static final double MAX_FOV = 360.0D;
	private static final long REACTION_MIN_NANOS = 105_000_000L;
	private static final long REACTION_MAX_NANOS = 165_000_000L;
	private static final long LEGIT_REACTION_MIN_NANOS = 220_000_000L;
	private static final long LEGIT_REACTION_MAX_NANOS = 360_000_000L;
	private static final float MAX_YAW_SPEED = 7.0F;
	private static final float MAX_PITCH_SPEED = 5.0F;
	private static final float YAW_ACCELERATION = 1.15F;
	private static final float PITCH_ACCELERATION = 0.9F;
	private static final float DEAD_ZONE = 0.12F;

	public enum AimMode {
		LEGIT("Legit"), SMOOTH("Smooth"), INSTANT("Instant");

		private final String label;
		AimMode(String label) { this.label = label; }
		public String label() { return label; }
	}

	/** Existing defaults preserve the original smooth 3.5-block behavior. */
	public boolean silentAim;
	public final EntitySelection targets = new EntitySelection();
	public AimMode mode = AimMode.SMOOTH;
	public float speed = 1.0F;
	public double range = 3.5D;
	/** Full cone angle in degrees; 120 preserves the original 120-degree field of view. */
	public double fov = 120.0D;

	private int targetId = -1;
	private long targetAcquiredAt;
	private long reactionDelay;
	private float yawVelocity;
	private float pitchVelocity;

	AimAssist() {
		super("aim_assist", "Aim Assist", "Aim at selected living entities");
	}

	@Override
	public boolean hasSettings() { return true; }

	public void tick(Minecraft client) {
		if (!isEnabled() || client.player == null || client.level == null
				|| client.gui.screen() != null || !client.hasSingleplayerServer()) {
			reset();
			return;
		}

		Vec3 eye = client.player.getEyePosition();
		Vec3 look = client.player.getLookAngle().normalize();
		LivingEntity bestTarget = null;
		double viewDotThreshold = Math.cos(Math.toRadians(fov * 0.5D));
		double bestDot = viewDotThreshold;
		double bestDistance = Double.MAX_VALUE;

		for (Entity entity : client.level.entitiesForRendering()) {
			if (!(entity instanceof LivingEntity target) || !targets.allows(target, client.player)) continue;
			Vec3 offset = target.getBoundingBox().getCenter().subtract(eye);
			double distanceSquared = offset.lengthSqr();
			if (distanceSquared > range * range || distanceSquared < 1.0E-6D) continue;
			double dot = look.dot(offset.normalize());
			if (dot < viewDotThreshold) continue;
			if (dot > bestDot || (Math.abs(dot - bestDot) < 1.0E-5D && distanceSquared < bestDistance)) {
				bestTarget = target;
				bestDot = dot;
				bestDistance = distanceSquared;
			}
		}

		if (bestTarget == null) { reset(); return; }

		long now = System.nanoTime();
		if (bestTarget.getId() != targetId) {
			targetId = bestTarget.getId();
			targetAcquiredAt = now;
			long minDelay = mode == AimMode.LEGIT ? LEGIT_REACTION_MIN_NANOS : REACTION_MIN_NANOS;
			long maxDelay = mode == AimMode.LEGIT ? LEGIT_REACTION_MAX_NANOS : REACTION_MAX_NANOS;
			reactionDelay = minDelay + Math.floorMod((long) targetId * 31_337L + now / 1_000_000L, maxDelay - minDelay);
			yawVelocity = 0.0F;
			pitchVelocity = 0.0F;
		}
		if (mode != AimMode.INSTANT && now - targetAcquiredAt < reactionDelay) return;

		Vec3 aim = bestTarget.getBoundingBox().getCenter().subtract(eye);
		double horizontal = Math.sqrt(aim.x * aim.x + aim.z * aim.z);
		float targetYaw = (float) (Math.toDegrees(Math.atan2(aim.z, aim.x)) - 90.0D);
		float targetPitch = (float) -Math.toDegrees(Math.atan2(aim.y, horizontal));
		float currentYaw = silentAim ? client.player.getYHeadRot() : client.player.getYRot();
		float currentPitch = client.player.getXRot();
		float yawError = Mth.wrapDegrees(targetYaw - currentYaw);
		float pitchError = targetPitch - currentPitch;

		if (mode == AimMode.INSTANT) {
			applyRotation(client, targetYaw, targetPitch);
			yawVelocity = pitchVelocity = 0.0F;
			return;
		}

		float modeScale = mode == AimMode.LEGIT ? 0.45F : 1.0F;
		float maxYaw = MAX_YAW_SPEED * speed * modeScale;
		float maxPitch = MAX_PITCH_SPEED * speed * modeScale;
		yawVelocity = easeVelocity(yawVelocity, yawError, maxYaw, YAW_ACCELERATION * speed * modeScale);
		pitchVelocity = easeVelocity(pitchVelocity, pitchError, maxPitch, PITCH_ACCELERATION * speed * modeScale);
		applyRotation(client, currentYaw + yawVelocity,
				Mth.clamp(currentPitch + pitchVelocity, -90.0F, 90.0F));
	}

	private void applyRotation(Minecraft client, float yaw, float pitch) {
		if (silentAim) {
			// Silent Aim deliberately leaves camera yaw/pitch unchanged.
			client.player.setYHeadRot(yaw);
			client.player.setYBodyRot(yaw);
		} else {
			client.player.setYRot(yaw);
			client.player.setXRot(pitch);
			client.player.setYHeadRot(yaw);
		}
	}

	private static float easeVelocity(float velocity, float error, float maxSpeed, float acceleration) {
		if (Math.abs(error) <= DEAD_ZONE) return approach(velocity, 0.0F, acceleration);
		float direction = Math.signum(error);
		float brakingSpeed = (float) Math.sqrt(2.0F * acceleration * Math.abs(error));
		float desired = direction * Math.min(maxSpeed, brakingSpeed);
		return approach(velocity, desired, acceleration);
	}

	private static float approach(float value, float target, float step) {
		if (value < target) return Math.min(value + step, target);
		return Math.max(value - step, target);
	}

	private void reset() {
		targetId = -1;
		targetAcquiredAt = 0L;
		reactionDelay = 0L;
		yawVelocity = 0.0F;
		pitchVelocity = 0.0F;
	}
}
