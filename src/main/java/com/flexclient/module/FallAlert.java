package com.flexclient.module;

import net.minecraft.client.Minecraft;

/** Warns when the player's current fall distance reaches a configured threshold. */
public final class FallAlert extends Module {
    public static final float MIN_DISTANCE = 2.0F;
    public static final float MAX_DISTANCE = 40.0F;
    public float minimumDistance = 8.0F;
    private boolean warning;

    FallAlert() {
        super("fall_alert", "Fall Alert", "Shows a warning when a fall reaches the configured distance");
    }

    @Override
    public boolean hasSettings() {
        return true;
    }

    public void tick(Minecraft client) {
        if (!isEnabled() || client.player == null || client.level == null || client.gui.screen() != null) {
            warning = false;
            return;
        }
        warning = !client.player.onGround() && !client.player.isFallFlying()
                && client.player.fallDistance >= minimumDistance;
    }

    public boolean shouldWarn() {
        return isEnabled() && warning;
    }
}
