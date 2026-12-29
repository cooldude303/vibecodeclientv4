package com.flexclient.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.fabricmc.loader.api.FabricLoader;

import com.flexclient.FlexClient;
import com.flexclient.module.AimAssist;
import com.flexclient.module.Highlighter;
import com.flexclient.module.FallAlert;
import com.flexclient.module.EntitySelection;
import com.flexclient.module.Hitbox;
import com.flexclient.module.Module;
import com.flexclient.module.NpcAssist;
import com.flexclient.module.Modules;

/** Saves toggles and settings to config/flex-client.json. */
public final class Config {
	private static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve("flex-client.json");
	}

	public static void load() {
		if (!Files.exists(path())) return;

		try {
			JsonObject root = JsonParser.parseString(Files.readString(path())).getAsJsonObject();

			for (Module module : Modules.ALL) {
				if (!root.has(module.id())) continue;
				JsonObject json = root.getAsJsonObject(module.id());
				if (json.has("enabled")) module.setEnabled(json.get("enabled").getAsBoolean());

				if (module instanceof Highlighter h) {
					if (json.has("hue")) h.hue = json.get("hue").getAsFloat();
					if (json.has("saturation")) h.saturation = json.get("saturation").getAsFloat();
					if (json.has("brightness")) h.brightness = json.get("brightness").getAsFloat();
					if (json.has("tracers")) h.tracers = json.get("tracers").getAsBoolean();
					if (json.has("counter")) h.counter = json.get("counter").getAsBoolean();
				} else if (module instanceof AimAssist aim) {
					if (json.has("silentAim")) aim.silentAim = json.get("silentAim").getAsBoolean();
					if (json.has("mode")) {
						try { aim.mode = AimAssist.AimMode.valueOf(json.get("mode").getAsString().toUpperCase(java.util.Locale.ROOT)); }
						catch (IllegalArgumentException ignored) { aim.mode = AimAssist.AimMode.SMOOTH; }
					}
					if (json.has("speed")) aim.speed = (float) clamp(json.get("speed").getAsDouble(), AimAssist.MIN_SPEED, AimAssist.MAX_SPEED);
					if (json.has("range")) aim.range = clamp(json.get("range").getAsDouble(), AimAssist.MIN_RANGE, AimAssist.MAX_RANGE);
					if (json.has("fov")) aim.fov = clamp(json.get("fov").getAsDouble(), AimAssist.MIN_FOV, AimAssist.MAX_FOV);
					loadTargets(json, aim.targets);
				} else if (module instanceof Hitbox hitbox) {
					if (json.has("size")) hitbox.size = clamp(json.get("size").getAsDouble(), Hitbox.MIN_SIZE, Hitbox.MAX_SIZE);
					loadTargets(json, hitbox.targets);
				} else if (module instanceof FallAlert fall) {
					if (json.has("minimumDistance")) fall.minimumDistance = (float) clamp(json.get("minimumDistance").getAsDouble(), FallAlert.MIN_DISTANCE, FallAlert.MAX_DISTANCE);
				} else if (module instanceof NpcAssist npc) {
					if (json.has("range")) npc.range = clamp(json.get("range").getAsDouble(), NpcAssist.MIN_RANGE, NpcAssist.MAX_RANGE);
					if (json.has("chargeThreshold")) npc.chargeThreshold = (float) clamp(json.get("chargeThreshold").getAsDouble(), NpcAssist.MIN_CHARGE, NpcAssist.MAX_CHARGE);
					loadTargets(json, npc.targets);
				}
			}
		} catch (IOException | RuntimeException e) {
			FlexClient.LOGGER.warn("Could not read {}, using defaults", path(), e);
		}
	}

	private static void loadTargets(JsonObject json, EntitySelection targets) {
		if (json.has("targetPlayers")) targets.players = json.get("targetPlayers").getAsBoolean();
		if (json.has("targetHostile")) targets.hostile = json.get("targetHostile").getAsBoolean();
		if (json.has("targetPassive")) targets.passive = json.get("targetPassive").getAsBoolean();
		if (json.has("targetAmbient")) targets.ambient = json.get("targetAmbient").getAsBoolean();
		if (json.has("targetAquatic")) targets.aquatic = json.get("targetAquatic").getAsBoolean();
		if (json.has("targetOther")) targets.other = json.get("targetOther").getAsBoolean();
	}

	private static void saveTargets(JsonObject json, EntitySelection targets) {
		json.addProperty("targetPlayers", targets.players);
		json.addProperty("targetHostile", targets.hostile);
		json.addProperty("targetPassive", targets.passive);
		json.addProperty("targetAmbient", targets.ambient);
		json.addProperty("targetAquatic", targets.aquatic);
		json.addProperty("targetOther", targets.other);
	}

	private static double clamp(double value, double min, double max) {
		return Math.max(min, Math.min(max, value));
	}

	public static void save() {
		JsonObject root = new JsonObject();

		for (Module module : Modules.ALL) {
			JsonObject json = new JsonObject();
			json.addProperty("enabled", module.isEnabled());

			if (module instanceof Highlighter h) {
				json.addProperty("hue", h.hue);
				json.addProperty("saturation", h.saturation);
				json.addProperty("brightness", h.brightness);
				json.addProperty("tracers", h.tracers);
				json.addProperty("counter", h.counter);
			} else if (module instanceof AimAssist aim) {
				json.addProperty("silentAim", aim.silentAim);
				json.addProperty("mode", aim.mode.name().toLowerCase(java.util.Locale.ROOT));
				json.addProperty("speed", aim.speed);
				json.addProperty("range", aim.range);
				json.addProperty("fov", aim.fov);
				saveTargets(json, aim.targets);
			} else if (module instanceof Hitbox hitbox) {
				json.addProperty("size", hitbox.size);
				saveTargets(json, hitbox.targets);
			} else if (module instanceof FallAlert fall) {
				json.addProperty("minimumDistance", fall.minimumDistance);
			} else if (module instanceof NpcAssist npc) {
				json.addProperty("range", npc.range);
				json.addProperty("chargeThreshold", npc.chargeThreshold);
				json.addProperty("cooldownSync", "vanilla");
				saveTargets(json, npc.targets);
			}

			root.add(module.id(), json);
		}

		try {
			Files.writeString(path(), new GsonBuilder().setPrettyPrinting().create().toJson(root));
		} catch (IOException e) {
			FlexClient.LOGGER.warn("Could not save {}", path(), e);
		}
	}
}
