package com.flexclient.render;

import java.util.Comparator;
import java.util.List;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.Vec3;

import com.flexclient.module.Highlighter;
import com.flexclient.module.Modules;

/** The optional extras drawn on top of the outlines: tracer lines and the on-screen counter. */
public final class HighlighterRenderer {
	/** Only the nearest players get a line, so a huge crowd doesn't fill the screen or stall the game. */
	private static final int MAX_TRACERS = 300;

	public static void drawTracers() {
		Highlighter highlighter = Modules.HIGHLIGHTER;
		Minecraft client = Minecraft.getInstance();
		if (!highlighter.isEnabled() || !highlighter.tracers || client.level == null) return;

		float partialTicks = client.getDeltaTracker().getGameTimeDeltaPartialTick(true);
		Camera camera = client.gameRenderer.mainCamera();
		Vec3 eye = camera.position();
		// One block straight ahead of the camera, which is where the crosshair is.
		Vec3 start = eye.add(Vec3.directionFromRotation(camera.xRot(), camera.yRot()));
		int color = highlighter.color();

		List<AbstractClientPlayer> nearest = client.level.players().stream()
				.filter(highlighter::shouldHighlight)
				.sorted(Comparator.comparingDouble(p -> p.distanceToSqr(eye)))
				.limit(MAX_TRACERS)
				.toList();

		for (AbstractClientPlayer player : nearest) {
			Vec3 middle = player.getPosition(partialTicks).add(0, player.getBbHeight() / 2, 0);
			Gizmos.line(start, middle, color).setAlwaysOnTop();
		}
	}

	public static void drawCounter(GuiGraphicsExtractor graphics) {
		Highlighter highlighter = Modules.HIGHLIGHTER;
		Minecraft client = Minecraft.getInstance();
		if (!highlighter.isEnabled() || !highlighter.counter || client.level == null || client.player == null) return;

		int count = 0;
		double nearestSqr = Double.MAX_VALUE;

		for (AbstractClientPlayer player : client.level.players()) {
			if (!highlighter.shouldHighlight(player)) continue;
			count++;
			nearestSqr = Math.min(nearestSqr, player.distanceToSqr(client.player.position()));
		}

		String text = count == 0 ? "No players loaded"
				: count + (count == 1 ? " player" : " players") + "  ·  nearest " + Math.round(Math.sqrt(nearestSqr)) + "m";

		graphics.fill(4, 4, 16 + client.font.width(text), 18, 0xB0101014);
		graphics.fill(4, 4, 6, 18, highlighter.color());
		graphics.text(client.font, text, 11, 7, 0xFFEDEDF2, false);
	}

	private HighlighterRenderer() {
	}
}
