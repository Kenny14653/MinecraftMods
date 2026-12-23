package dev.effectmenu.client;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.mojang.blaze3d.platform.InputConstants;

import dev.effectmenu.EffectMenu;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;

public class EffectMenuClient implements ClientModInitializer {
	private static final Logger LOGGER = LoggerFactory.getLogger("effectmenu");
	private static KeyMapping openKey;

	@Override
	public void onInitializeClient() {
		KeyMapping.Category category =
				KeyMapping.Category.register(Identifier.fromNamespaceAndPath(EffectMenu.MOD_ID, "main"));

		openKey = KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key.effectmenu.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			// Keybinds only fire when no screen is open, so no extra screen check is needed.
			while (openKey.consumeClick()) {
				if (client.player != null) {
					openScreen(client, new EffectScreen());
				}
			}
		});
	}

	/**
	 * In Minecraft 26.2 setScreen is no longer on the Minecraft class, so find it by name:
	 * first on Minecraft itself, then on any object held in a Minecraft field (e.g. the Gui).
	 */
	private static void openScreen(Minecraft mc, Screen screen) {
		try {
			if (invokeSetScreen(mc, screen)) {
				return;
			}
			for (Field f : Minecraft.class.getDeclaredFields()) {
				if (Modifier.isStatic(f.getModifiers()) || f.getType().isPrimitive()) {
					continue;
				}
				f.setAccessible(true);
				Object value = f.get(mc);
				if (value != null && invokeSetScreen(value, screen)) {
					return;
				}
			}
		} catch (ReflectiveOperationException | RuntimeException e) {
			LOGGER.error("Effect Menu: failed to open screen", e);
			return;
		}
		LOGGER.error("Effect Menu: could not find a setScreen(Screen) method");
	}

	private static boolean invokeSetScreen(Object target, Screen screen) throws ReflectiveOperationException {
		for (Method m : target.getClass().getDeclaredMethods()) {
			if (m.getName().equals("setScreen") && m.getParameterCount() == 1
					&& m.getParameterTypes()[0].isAssignableFrom(screen.getClass())) {
				m.setAccessible(true);
				m.invoke(target, screen);
				return true;
			}
		}
		for (Method m : target.getClass().getMethods()) {
			if (m.getName().equals("setScreen") && m.getParameterCount() == 1
					&& m.getParameterTypes()[0].isAssignableFrom(screen.getClass())) {
				m.invoke(target, screen);
				return true;
			}
		}
		return false;
	}
}
