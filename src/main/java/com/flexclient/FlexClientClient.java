package com.flexclient;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;

import com.flexclient.config.Config;
import com.flexclient.gui.ClickGuiScreen;
import com.flexclient.render.HighlighterRenderer;
import com.flexclient.module.Modules;

public class FlexClientClient implements ClientModInitializer {
	/** Opens and closes the menu. Rebindable under Options > Controls. */
	public static KeyMapping openMenuKey;

	@Override
	public void onInitializeClient() {
		Config.load();

		KeyMapping.Category category = KeyMapping.Category.register(FlexClient.id("main"));
		openMenuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.flex-client.open_menu", InputConstants.Type.KEYBOARD, InputConstants.KEY_RALT, category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			Modules.AIM_ASSIST.tick(client);
			Modules.NPC_ASSIST.tick(client);
			Modules.FALL_ALERT.tick(client);
			while (openMenuKey.consumeClick()) {
				if (client.gui.screen() == null) {
					client.gui.setScreen(new ClickGuiScreen());
				}
			}
		});

		LevelRenderEvents.BEFORE_GIZMOS.register(context -> HighlighterRenderer.drawTracers());
		HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR, FlexClient.id("highlighter_counter"),
				(graphics, deltaTracker) -> HighlighterRenderer.drawCounter(graphics));
		HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR, FlexClient.id("fall_alert"),
				(graphics, deltaTracker) -> {
					Minecraft client = Minecraft.getInstance();
					if (Modules.FALL_ALERT.shouldWarn()) {
						String warning = "FALL WARNING";
						int x = (client.getWindow().getGuiScaledWidth() - client.font.width(warning)) / 2;
						graphics.fill(x - 6, 8, x + client.font.width(warning) + 6, 24, 0xCC541C1C);
						graphics.text(client.font, warning, x, 12, 0xFFFFDADA, false);
					}
				});
	}
}
