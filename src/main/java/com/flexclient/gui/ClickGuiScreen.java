package com.flexclient.gui;

import java.awt.Color;
import java.util.Locale;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import com.flexclient.FlexClientClient;
import com.flexclient.config.Config;
import com.flexclient.module.AimAssist;
import com.flexclient.module.Highlighter;
import com.flexclient.module.FallAlert;
import com.flexclient.module.EntitySelection;
import com.flexclient.module.Hitbox;
import com.flexclient.module.Module;
import com.flexclient.module.NpcAssist;
import com.flexclient.module.Modules;

/** The menu: a list of modules, and a settings page for modules that have one. */
public class ClickGuiScreen extends Screen {
	private static final int WIDTH = 336;
	private static final int HEADER = 38;
	private static final int PADDING = 10;
	private static final int ROW = 38;
	private static final int MAX_LIST_HEIGHT = 220;

	private static final int PANEL = 0xD914151B;
	private static final int PANEL_EDGE = 0x665F626C;
	private static final int CARD = 0x55383A43;
	private static final int CARD_HOVER = 0x88585B66;
	private static final int TEXT = 0xFFF4F4F5;
	private static final int MUTED = 0xFF929297;
	private static final int TRACK_OFF = 0xFF45454A;
	private static final int HAIRLINE = 0x665F626C;

	private static final float[][] PRESETS = {
			{Highlighter.DEFAULT_HUE, Highlighter.DEFAULT_SATURATION, Highlighter.DEFAULT_BRIGHTNESS}, // orchid
			{0.50F, 0.70F, 1.0F}, // aqua
			{0.60F, 0.65F, 1.0F}, // sky
			{0.36F, 0.65F, 1.0F}, // mint
			{0.13F, 0.75F, 1.0F}, // amber
			{0.98F, 0.65F, 1.0F}, // coral
			{0.0F, 0.0F, 1.0F}, // white
	};

	/** The module whose settings are showing, or null for the module list. */
	private Module selected;
	/** 0-2 = highlighter, 3-4 = NPC, 5-7 = Aim Assist range/speed/FOV, -1 = idle. */
	private int dragging = -1;
	private int scroll;
	private static final long OPEN_MS = 260L;
	private static final long CLOSE_MS = 240L;
	private static final long CLICK_MS = 260L;
	private long openedAt = System.currentTimeMillis();
	private long closingAt = -1L;
	private long clickAt = -1L;
	private double clickX, clickY;
	private boolean moving;
	private double moveOffsetX, moveOffsetY;
	private float panelX = Float.NaN, panelY = Float.NaN;
	private float targetX = Float.NaN, targetY = Float.NaN;

	public ClickGuiScreen() {
		super(Component.literal("Flex Client"));
	}

	/** Grows with the number of modules, then scrolls. */
	private int listHeight() {
		return Math.min(MAX_LIST_HEIGHT, HEADER + 8 + Modules.ALL.size() * ROW);
	}

	private int panelHeight() {
		if (selected == null) return listHeight();
		if (selected instanceof AimAssist) return 420;
		if (selected instanceof NpcAssist) return 350;
		if (selected instanceof Hitbox) return 270;
		if (selected instanceof FallAlert) return 190;
		return 250;
	}

	private int left() {
		if (Float.isNaN(panelX)) return (width - WIDTH) / 2;
		return Math.round(panelX);
	}

	private int top() {
		if (Float.isNaN(panelY)) return (height - panelHeight()) / 2;
		return Math.round(panelY);
	}

	private float animationProgress() {
		long now = System.currentTimeMillis();
		if (closingAt >= 0L) return Math.max(0.0F, 1.0F - (now - closingAt) / (float) CLOSE_MS);
		return Math.min(1.0F, (now - openedAt) / (float) OPEN_MS);
	}

	private static float easeOutCubic(float t) {
		float inv = 1.0F - t;
		return 1.0F - inv * inv * inv;
	}

	@Override
	public void tick() {
		long now = System.currentTimeMillis();
		if (closingAt >= 0L && now - closingAt >= CLOSE_MS) {
			Minecraft.getInstance().gui.setScreen(null);
			return;
		}
		float ease = easeOutCubic(Math.min(1.0F, (now - openedAt) / (float) OPEN_MS));
		float desiredX = Float.isNaN(targetX) ? (width - WIDTH) / 2.0F : targetX;
		float desiredY = Float.isNaN(targetY) ? (height - panelHeight()) / 2.0F : targetY;
		if (Float.isNaN(panelX)) panelX = desiredX;
		if (Float.isNaN(panelY)) panelY = desiredY;
		float follow = moving ? 0.42F : 0.28F;
		panelX += (desiredX - panelX) * follow;
		panelY += (desiredY - panelY) * follow;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
		// Keep vanilla's backdrop blur, then tint it for a cool frosted-glass finish.
		super.extractBackground(graphics, mouseX, mouseY, partialTicks);
		graphics.fill(0, 0, width, height, 0x65070A10);
		graphics.fill(0, 0, width, height / 2, 0x10FFFFFF);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
		float progress = animationProgress();
		float eased = easeOutCubic(progress);
		int slide = Math.round((1.0F - eased) * 13.0F);
		int x = left();
		int y = top() + slide;
		int alpha = Math.max(0, Math.min(255, Math.round(255.0F * eased)));
		// Soft shadow, translucent glass body, top sheen and hairline border.
		rounded(graphics, x - 8, y - 8, WIDTH + 16, panelHeight() + 16, withAlpha(0x42000000, alpha));
		rounded(graphics, x - 2, y - 2, WIDTH + 4, panelHeight() + 4, withAlpha(0x285F6675, alpha));
		rounded(graphics, x, y, WIDTH, panelHeight(), withAlpha(PANEL, alpha));
		graphics.fill(x + 2, y + 2, x + WIDTH - 2, y + 3, withAlpha(0x30FFFFFF, alpha));
		rounded(graphics, x, y, WIDTH, panelHeight(), withAlpha(PANEL_EDGE, alpha));
		graphics.fill(x + 1, y + 1, x + WIDTH - 1, y + panelHeight() - 1, withAlpha(PANEL, alpha));
		graphics.fill(x + PADDING, y + HEADER - 1, x + WIDTH - PADDING, y + HEADER, withAlpha(HAIRLINE, alpha));
		graphics.fill(x + PADDING, y + HEADER, x + PADDING + 34, y + HEADER + 2, withAlpha(0xFFE7E7EB, alpha));

		if (selected == null) {
			drawList(graphics, mouseX, mouseY, x, y);
		} else {
			drawSettings(graphics, mouseX, mouseY, x, y);
		}
		drawClickPulse(graphics);
	}


	private void drawClickPulse(GuiGraphicsExtractor graphics) {
		if (clickAt < 0L) return;
		float t = Math.min(1.0F, (System.currentTimeMillis() - clickAt) / (float) CLICK_MS);
		if (t >= 1.0F) return;
		int radius = 5 + Math.round(t * 18.0F);
		int color = withAlpha(0xFFE8E8EF, Math.round((1.0F - t) * 110.0F));
		int x = (int) clickX;
		int y = (int) clickY;
		graphics.fill(x - radius, y - radius, x + radius, y - radius + 1, color);
		graphics.fill(x - radius, y + radius - 1, x + radius, y + radius, color);
		graphics.fill(x - radius, y - radius, x - radius + 1, y + radius, color);
		graphics.fill(x + radius - 1, y - radius, x + radius, y + radius, color);
	}

	private static int withAlpha(int color, int alpha) {
		int a = ((color >>> 24) * alpha) / 255;
		return (color & 0x00FFFFFF) | (a << 24);
	}

	private void drawList(GuiGraphicsExtractor graphics, int mouseX, int mouseY, int x, int y) {
		graphics.text(font, "FLEX CLIENT", x + PADDING, y + 8, TEXT, false);
		graphics.text(font, "CONTROL CENTER  /  MODULES", x + PADDING, y + 23, MUTED, false);
		String hint = "RIGHT CLICK  /  CONFIGURE";
		graphics.text(font, hint, x + WIDTH - PADDING - font.width(hint), y + 16, MUTED, false);

		int rowY = y + HEADER + 8 - scroll;
		graphics.enableScissor(x, y + HEADER, x + WIDTH, y + listHeight() - 6);

		for (Module module : Modules.ALL) {
			boolean hover = inside(mouseX, mouseY, x + PADDING, rowY, WIDTH - 2 * PADDING, ROW - 4);
			rounded(graphics, x + PADDING, rowY, WIDTH - 2 * PADDING, ROW - 4, hover ? CARD_HOVER : CARD);
			graphics.text(font, module.name().toUpperCase(Locale.ROOT), x + PADDING + 10, rowY + 5, TEXT, false);
			graphics.text(font, module.description(), x + PADDING + 10, rowY + 20, MUTED, false);

			if (module.hasSettings()) {
				graphics.text(font, "›", x + WIDTH - PADDING - 40, rowY + 11, hover ? TEXT : MUTED, false);
			}

			toggle(graphics, x + WIDTH - PADDING - 28, rowY + 10, module.isEnabled());
			rowY += ROW;
		}

		graphics.disableScissor();
	}

	private void drawSettings(GuiGraphicsExtractor graphics, int mouseX, int mouseY, int x, int y) {
		boolean backHover = inside(mouseX, mouseY, x + 4, y + 4, 24, 22);
		graphics.text(font, "‹", x + PADDING + 2, y + 14, backHover ? TEXT : MUTED, false);
		graphics.text(font, selected.name().toUpperCase(Locale.ROOT), x + PADDING + 16, y + 14, TEXT, false);
		graphics.text(font, "MODULE SETTINGS", x + PADDING + 16, y + 27, MUTED, false);
		String moveHint = "DRAG TO MOVE";
		graphics.text(font, moveHint, x + WIDTH - PADDING - font.width(moveHint) - 30, y + 16, MUTED, false);
		toggle(graphics, x + WIDTH - PADDING - 20, y + 10, selected.isEnabled());

		if (selected instanceof AimAssist aim) {
			graphics.text(font, "AIM MODE", x + PADDING, y + 46, MUTED, false);
			settingButton(graphics, mouseX, mouseY, y + 60, "Mode", aim.mode.label());
			graphics.text(font, "AIM SPEED", x + PADDING, y + 91, MUTED, false);
			doubleSlider(graphics, 6, aim.speed, AimAssist.MIN_SPEED, AimAssist.MAX_SPEED,
					String.format(Locale.ROOT, "%.2fx", aim.speed));
			graphics.text(font, "AIM RANGE", x + PADDING, y + 135, MUTED, false);
			doubleSlider(graphics, 5, aim.range, AimAssist.MIN_RANGE, AimAssist.MAX_RANGE,
					String.format(Locale.ROOT, "%.1f blocks", aim.range));
			graphics.text(font, "AIM FOV", x + PADDING, y + 181, MUTED, false);
			doubleSlider(graphics, 7, aim.fov, AimAssist.MIN_FOV, AimAssist.MAX_FOV,
					String.format(Locale.ROOT, "%.0f°", aim.fov));
			option(graphics, mouseX, mouseY, y + 230, "Silent Aim", aim.silentAim);
			graphics.text(font, "TARGET ENTITIES  /  SINGLE-PLAYER ONLY", x + PADDING, y + 267, MUTED, false);
			drawTargetSelector(graphics, mouseX, mouseY, aim.targets, y + 286);
			return;
		}

		if (selected instanceof Hitbox hitbox) {
			graphics.text(font, "HITBOX SIZE", x + PADDING, y + 48, MUTED, false);
			doubleSlider(graphics, 8, hitbox.size, Hitbox.MIN_SIZE, Hitbox.MAX_SIZE,
					String.format(Locale.ROOT, "%.2fx", hitbox.size));
			graphics.text(font, "1.00x = vanilla size", x + PADDING, y + 98, MUTED, false);
			graphics.text(font, "TARGET ENTITIES  /  SINGLE-PLAYER ONLY", x + PADDING, y + 120, MUTED, false);
			drawTargetSelector(graphics, mouseX, mouseY, hitbox.targets, y + 146);
			return;
		}

		if (selected instanceof NpcAssist npc) {
			graphics.text(font, "ATTACK RANGE", x + PADDING, y + 48, MUTED, false);
			doubleSlider(graphics, 3, npc.range, NpcAssist.MIN_RANGE, NpcAssist.MAX_RANGE,
					String.format(Locale.ROOT, "%.1f blocks", npc.range));
			graphics.text(font, "MINIMUM CHARGE", x + PADDING, y + 98, MUTED, false);
			doubleSlider(graphics, 4, npc.chargeThreshold, NpcAssist.MIN_CHARGE, NpcAssist.MAX_CHARGE,
					String.format(Locale.ROOT, "%.0f%%", npc.chargeThreshold * 100.0F));
			graphics.text(font, "ATTACK SPEED", x + PADDING, y + 150, MUTED, false);
			graphics.text(font, "Vanilla · held item attributes", x + PADDING, y + 164, TEXT, false);
			graphics.text(font, "COOLDOWN", x + PADDING, y + 184, MUTED, false);
			graphics.text(font, "Vanilla · synced automatically", x + WIDTH - PADDING - font.width("Vanilla · synced automatically"), y + 184, TEXT, false);
			graphics.text(font, "TARGET ENTITIES  /  SINGLE-PLAYER ONLY", x + PADDING, y + 210, MUTED, false);
			drawTargetSelector(graphics, mouseX, mouseY, npc.targets, y + 230);
			return;
		}

		if (selected instanceof FallAlert fall) {
			graphics.text(font, "MINIMUM FALL DISTANCE", x + PADDING, y + 52, MUTED, false);
			doubleSlider(graphics, 9, fall.minimumDistance, FallAlert.MIN_DISTANCE, FallAlert.MAX_DISTANCE,
					String.format(Locale.ROOT, "%.1f blocks", fall.minimumDistance));
			graphics.text(font, "Displays a warning while you are falling.", x + PADDING, y + 100, TEXT, false);
			return;
		}

		if (selected instanceof Highlighter h) {
			for (int i = 0; i < PRESETS.length; i++) {
				int sx = swatchX(i);
				int color = argb(PRESETS[i][0], PRESETS[i][1], PRESETS[i][2]);
				if (color == h.color()) rounded(graphics, sx - 2, y + 38, 20, 20, TEXT);
				rounded(graphics, sx, y + 40, 16, 16, color);
			}
			slider(graphics, 0, "Hue", h.hue);
			slider(graphics, 1, "Saturation", h.saturation);
			slider(graphics, 2, "Brightness", h.brightness);
			String hex = String.format(Locale.ROOT, "#%06X", h.color() & 0xFFFFFF);
			graphics.text(font, hex, x + PADDING, y + 144, MUTED, false);
			String reset = "reset";
			boolean resetHover = inside(mouseX, mouseY, x + WIDTH - PADDING - 34, y + 140, 34, 16);
			graphics.text(font, reset, x + WIDTH - PADDING - font.width(reset), y + 144, resetHover ? TEXT : MUTED, false);
			option(graphics, mouseX, mouseY, y + 160, "Tracer lines", h.tracers);
			option(graphics, mouseX, mouseY, y + 184, "Player counter", h.counter);
		}
	}

	private void drawTargetSelector(GuiGraphicsExtractor graphics, int mouseX, int mouseY, EntitySelection targets, int y) {
		String[] labels = {"Players", "Hostile mobs", "Passive mobs", "Ambient mobs", "Aquatic mobs", "Other living"};
		boolean[] enabled = {targets.players, targets.hostile, targets.passive, targets.ambient, targets.aquatic, targets.other};
		int gap = 6;
		int cellWidth = (WIDTH - 2 * PADDING - gap) / 2;
		for (int i = 0; i < labels.length; i++) {
			int col = i % 2;
			int row = i / 2;
			int cx = left() + PADDING + col * (cellWidth + gap);
			int cy = y + row * 26;
			boolean hover = inside(mouseX, mouseY, cx, cy, cellWidth, 22);
			rounded(graphics, cx, cy, cellWidth, 22, hover ? CARD_HOVER : CARD);
			rounded(graphics, cx + 7, cy + 7, 8, 8, enabled[i] ? 0xFFE8E8EC : TRACK_OFF);
			if (enabled[i]) graphics.fill(cx + 9, cy + 9, cx + 13, cy + 13, 0xFF17181D);
			graphics.text(font, labels[i], cx + 21, cy + 7, enabled[i] ? TEXT : MUTED, false);
		}
	}

	private EntitySelection selectedTargets() {
		if (selected instanceof AimAssist aim) return aim.targets;
		if (selected instanceof Hitbox hitbox) return hitbox.targets;
		if (selected instanceof NpcAssist npc) return npc.targets;
		return null;
	}

	private boolean clickTargetSelector(double mx, double my, EntitySelection targets, int y) {
		int gap = 6;
		int cellWidth = (WIDTH - 2 * PADDING - gap) / 2;
		for (int i = 0; i < 6; i++) {
			int cx = left() + PADDING + (i % 2) * (cellWidth + gap);
			int cy = y + (i / 2) * 26;
			if (!inside(mx, my, cx, cy, cellWidth, 22)) continue;
			switch (i) {
				case 0 -> targets.players = !targets.players;
				case 1 -> targets.hostile = !targets.hostile;
				case 2 -> targets.passive = !targets.passive;
				case 3 -> targets.ambient = !targets.ambient;
				case 4 -> targets.aquatic = !targets.aquatic;
				case 5 -> targets.other = !targets.other;
			}
			Config.save();
			return true;
		}
		return false;
	}

	private void slider(GuiGraphicsExtractor graphics, int index, String label, float value) {
		Highlighter h = Modules.HIGHLIGHTER;
		int x = left() + PADDING;
		int y = sliderY(index);
		int trackWidth = WIDTH - 2 * PADDING;
		graphics.text(font, label, x, y, MUTED, false);

		// The track is a live gradient showing what each position would look like.
		for (int i = 0; i < trackWidth; i++) {
			float t = i / (float) (trackWidth - 1);
			int color = switch (index) {
				case 0 -> argb(t, h.saturation, h.brightness);
				case 1 -> argb(h.hue, t, h.brightness);
				default -> argb(h.hue, h.saturation, t);
			};
			graphics.fill(x + i, y + 12, x + i + 1, y + 18, color);
		}

		int knob = x + Math.round(value * (trackWidth - 4));
		rounded(graphics, knob, y + 10, 4, 10, TEXT);
	}


	private void doubleSlider(GuiGraphicsExtractor graphics, int index, double value, double min, double max, String display) {
		int x = left() + PADDING;
		int y = switch (index) {
			case 3 -> top() + 68;
			case 4 -> top() + 118;
			case 5 -> top() + 158;
			case 7 -> top() + 204;
			case 8 -> top() + 74;
			case 9 -> top() + 68;
			default -> top() + 114;
		};
		int trackWidth = WIDTH - 2 * PADDING;
		graphics.text(font, display, x + trackWidth - font.width(display), y - 20, TEXT, false);
		rounded(graphics, x, y, trackWidth, 5, TRACK_OFF);
		float fraction = (float) ((value - min) / (max - min));
		graphics.fill(x, y, x + Math.round(fraction * trackWidth), y + 5, 0xFFE5E5E8);
		int knob = x + Math.round(fraction * (trackWidth - 8));
		rounded(graphics, knob, y - 3, 8, 11, TEXT);
	}

	private void option(GuiGraphicsExtractor graphics, int mouseX, int mouseY, int y, String label, boolean on) {
		int x = left() + PADDING;
		boolean hover = inside(mouseX, mouseY, x, y, WIDTH - 2 * PADDING, 20);
		rounded(graphics, x, y, WIDTH - 2 * PADDING, 22, hover ? CARD_HOVER : CARD);
		graphics.text(font, label, x + 10, y + 7, TEXT, false);
		toggle(graphics, x + WIDTH - 2 * PADDING - 30, y + 5, on);
	}

	private void settingButton(GuiGraphicsExtractor graphics, int mouseX, int mouseY, int y, String label, String value) {
		int x = left() + PADDING;
		boolean hover = inside(mouseX, mouseY, x, y, WIDTH - 2 * PADDING, 24);
		rounded(graphics, x, y, WIDTH - 2 * PADDING, 24, hover ? CARD_HOVER : CARD);
		graphics.text(font, label, x + 10, y + 8, TEXT, false);
		graphics.text(font, value + "  ›", x + WIDTH - 2 * PADDING - font.width(value + "  ›") - 9, y + 8, TEXT, false);
	}

	private void toggle(GuiGraphicsExtractor graphics, int x, int y, boolean on) {
		long phase = (System.nanoTime() / 1_000_000L) % 1200L;
		int glow = on ? 0xFFE5E5E8 : TRACK_OFF;
		if (on && phase < 600L) glow = 0xFFF5F5F6;
		rounded(graphics, x, y, 22, 12, glow);
		rounded(graphics, on ? x + 12 : x + 2, y + 2, 8, 8, on ? 0xFF111113 : 0xFFB7B7BC);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x();
		double my = event.y();
		boolean leftClick = event.button() == InputConstants.MOUSE_BUTTON_LEFT;
		boolean rightClick = event.button() == InputConstants.MOUSE_BUTTON_RIGHT;
		if (!leftClick && !rightClick) return false;
		clickAt = System.currentTimeMillis();
		clickX = mx;
		clickY = my;
		if (leftClick && inside(mx, my, left() + 34, top() + 3, WIDTH - PADDING - 66, HEADER - 5)) {
			moving = true;
			moveOffsetX = mx - left();
			moveOffsetY = my - top();
			targetX = left();
			targetY = top();
			return true;
		}
		return selected == null ? clickList(mx, my, rightClick) : leftClick && clickSettings(mx, my);
	}

	private boolean clickList(double mx, double my, boolean rightClick) {
		int x = left();
		int y = top();
		if (my < y + HEADER || my >= y + listHeight() - 6) return false;

		int rowY = y + HEADER + 8 - scroll;

		for (Module module : Modules.ALL) {
			if (inside(mx, my, x + PADDING, rowY, WIDTH - 2 * PADDING, ROW - 4)) {

				if (module.hasSettings() && rightClick) {
					selected = module;
				} else if (!rightClick) {
					module.setEnabled(!module.isEnabled());
					Config.save();
				}

				return true;
			}

			rowY += ROW;
		}

		return false;
	}

	private boolean clickSettings(double mx, double my) {
		int x = left();
		int y = top();

		if (inside(mx, my, x + 4, y + 4, 24, 22)) {
			back();
			return true;
		}

		if (inside(mx, my, x + WIDTH - PADDING - 22, y + 8, 24, 14)) {
			selected.setEnabled(!selected.isEnabled());
			Config.save();
			return true;
		}

		EntitySelection targets = selectedTargets();
		if (targets != null) {
			int selectorY = selected instanceof AimAssist ? y + 286 : selected instanceof Hitbox ? y + 146 : y + 230;
			if (clickTargetSelector(mx, my, targets, selectorY)) return true;
		}

		if (selected instanceof AimAssist aim) {
			if (inside(mx, my, x + PADDING, y + 60, WIDTH - 2 * PADDING, 24)) {
				AimAssist.AimMode[] modes = AimAssist.AimMode.values();
				aim.mode = modes[(aim.mode.ordinal() + 1) % modes.length];
				Config.save();
				return true;
			}
			if (inside(mx, my, x + PADDING, y + 152, WIDTH - 2 * PADDING, 16)) {
				dragging = 5;
				drag(mx);
				return true;
			}
			if (inside(mx, my, x + PADDING, y + 108, WIDTH - 2 * PADDING, 16)) {
				dragging = 6;
				drag(mx);
				return true;
			}
			if (inside(mx, my, x + PADDING, y + 198, WIDTH - 2 * PADDING, 16)) {
				dragging = 7;
				drag(mx);
				return true;
			}
			if (inside(mx, my, x + PADDING, y + 230, WIDTH - 2 * PADDING, 22)) {
				aim.silentAim = !aim.silentAim;
				Config.save();
				return true;
			}
			return false;
		}

		if (selected instanceof Hitbox) {
			if (inside(mx, my, x + PADDING, y + 64, WIDTH - 2 * PADDING, 16)) {
				dragging = 8;
				drag(mx);
				return true;
			}
			return false;
		}

		if (selected instanceof NpcAssist npc) {
			if (inside(mx, my, x + PADDING, y + 64, WIDTH - 2 * PADDING, 16)) {
				dragging = 3;
				drag(mx);
				return true;
			}
			if (inside(mx, my, x + PADDING, y + 114, WIDTH - 2 * PADDING, 16)) {
				dragging = 4;
				drag(mx);
				return true;
			}
			return false;
		}

		if (selected instanceof FallAlert) {
			if (inside(mx, my, x + PADDING, y + 64, WIDTH - 2 * PADDING, 16)) {
				dragging = 9;
				drag(mx);
				return true;
			}
			return false;
		}

		if (selected instanceof Highlighter h) {
			if (inside(mx, my, x + PADDING, y + 160, WIDTH - 2 * PADDING, 20)) {
				h.tracers = !h.tracers;
			} else if (inside(mx, my, x + PADDING, y + 184, WIDTH - 2 * PADDING, 20)) {
				h.counter = !h.counter;
			} else if (inside(mx, my, x + WIDTH - PADDING - 34, y + 140, 34, 16)) {
				applyPreset(PRESETS[0]);
			} else {
				for (int i = 0; i < PRESETS.length; i++) {
					if (inside(mx, my, swatchX(i), y + 40, 16, 16)) {
						applyPreset(PRESETS[i]);
						Config.save();
						return true;
					}
				}
				for (int i = 0; i < 3; i++) {
					if (inside(mx, my, x + PADDING, sliderY(i) + 9, WIDTH - 2 * PADDING, 12)) {
						dragging = i;
						drag(mx);
						return true;
					}
				}
			}
			Config.save();
			return true;
		}
		return false;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		if (moving) {
			targetX = (float) Math.max(8, Math.min(width - WIDTH - 8, event.x() - moveOffsetX));
			targetY = (float) Math.max(8, Math.min(height - panelHeight() - 8, event.y() - moveOffsetY));
			return true;
		}
		if (dragging < 0) return false;
		drag(event.x());
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		moving = false;
		if (dragging >= 0) {
			dragging = -1;
			Config.save();
		}

		return true;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
		int max = Math.max(0, Modules.ALL.size() * ROW - (listHeight() - HEADER - 12));
		scroll = Math.max(0, Math.min(max, scroll - (int) (vertical * 12)));
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (FlexClientClient.openMenuKey.matches(event)) {
			beginClose();
			return true;
		}

		if (event.key() == InputConstants.KEY_ESCAPE) {
			if (selected != null) back();
			else beginClose();
			return true;
		}

		return super.keyPressed(event);
	}

	@Override
	public void onClose() {
		beginClose();
	}

	private void beginClose() {
		if (closingAt < 0L) closingAt = System.currentTimeMillis();
	}

	@Override
	public void removed() {
		Config.save();
	}

	private void back() {
		selected = null;
		dragging = -1;
	}

	private void drag(double mouseX) {
		float value = (float) ((mouseX - left() - PADDING - 2) / (WIDTH - 2 * PADDING - 4));
		value = Math.max(0, Math.min(1, value));

		if (dragging >= 3 && selected instanceof NpcAssist npc) {
			if (dragging == 3) npc.range = NpcAssist.MIN_RANGE + value * (NpcAssist.MAX_RANGE - NpcAssist.MIN_RANGE);
			else npc.chargeThreshold = NpcAssist.MIN_CHARGE + value * (NpcAssist.MAX_CHARGE - NpcAssist.MIN_CHARGE);
			return;
		}

		if (selected instanceof Hitbox hitbox && dragging == 8) {
			hitbox.size = Hitbox.MIN_SIZE + value * (Hitbox.MAX_SIZE - Hitbox.MIN_SIZE);
			return;
		}

		if (selected instanceof AimAssist aim) {
			if (dragging == 5) aim.range = AimAssist.MIN_RANGE + value * (AimAssist.MAX_RANGE - AimAssist.MIN_RANGE);
			else if (dragging == 6) aim.speed = AimAssist.MIN_SPEED + value * (AimAssist.MAX_SPEED - AimAssist.MIN_SPEED);
			else if (dragging == 7) aim.fov = AimAssist.MIN_FOV + value * (AimAssist.MAX_FOV - AimAssist.MIN_FOV);
			return;
		}

		if (selected instanceof FallAlert fall && dragging == 9) {
			fall.minimumDistance = FallAlert.MIN_DISTANCE + value * (FallAlert.MAX_DISTANCE - FallAlert.MIN_DISTANCE);
			return;
		}

		Highlighter h = Modules.HIGHLIGHTER;
		switch (dragging) {
			case 0 -> h.hue = value;
			case 1 -> h.saturation = value;
			default -> h.brightness = value;
		}
	}

	private static void applyPreset(float[] preset) {
		Modules.HIGHLIGHTER.hue = preset[0];
		Modules.HIGHLIGHTER.saturation = preset[1];
		Modules.HIGHLIGHTER.brightness = preset[2];
	}

	private int swatchX(int index) {
		int gap = (WIDTH - 2 * PADDING - PRESETS.length * 16) / (PRESETS.length - 1);
		return left() + PADDING + index * (16 + gap);
	}

	private int sliderY(int index) {
		return top() + 64 + index * 25;
	}

	private static int argb(float hue, float saturation, float brightness) {
		return Color.HSBtoRGB(hue, saturation, brightness) | 0xFF000000;
	}

	private static boolean inside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	/** A rectangle with softened 2px corners. */
	private static void rounded(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int color) {
		graphics.fill(x + 2, y, x + w - 2, y + 1, color);
		graphics.fill(x + 1, y + 1, x + w - 1, y + 2, color);
		graphics.fill(x, y + 2, x + w, y + h - 2, color);
		graphics.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, color);
		graphics.fill(x + 2, y + h - 1, x + w - 2, y + h, color);
	}
}
