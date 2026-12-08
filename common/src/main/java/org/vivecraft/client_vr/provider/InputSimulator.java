package org.vivecraft.client_vr.provider;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import org.vivecraft.client.utils.ClientUtils;
import org.vivecraft.client_vr.ClientDataHolderVR;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Simulates GLFW inputs and keeps track of them
 */
public class InputSimulator {
    private static final Set<Integer> PRESSED_KEYS = new HashSet<>();
    private static final Map<Integer, Integer> PRESSED_MODIFIERS = new HashMap<>();

    public static boolean isKeyDown(int key) {
        return PRESSED_KEYS.contains(key) || (PRESSED_MODIFIERS.getOrDefault(key, 0) > 0);
    }

    private static void handleKeyAction(int key, int modifiers, int action) {
        int scancode = 0;
        // try to get the scancode for the specified key
        if (key != GLFW.GLFW_KEY_UNKNOWN) {
            // -1 is returned for unsupported keys, so ignore it
            scancode = Math.max(0, GLFW.glfwGetKeyScancode(key));
        }

        Minecraft.getInstance().keyboardHandler.keyPress(Minecraft.getInstance().getWindow().handle(), action,
            new KeyEvent(key, scancode, modifiers));
    }

    public static void pressKey(int key, int modifiers) {
        PRESSED_KEYS.add(key);
        handleKeyAction(key, modifiers, GLFW.GLFW_PRESS);
    }

    public static void pressKey(int key) {
        pressKey(key, 0);
    }

    public static void releaseKey(int key, int modifiers) {
        PRESSED_KEYS.remove(key);
        handleKeyAction(key, modifiers, GLFW.GLFW_RELEASE);
    }

    public static void releaseKey(int key) {
        releaseKey(key, 0);
    }

    public static void pressModifier(int key, int modifiers) {
        PRESSED_MODIFIERS.merge(key, 1, Integer::sum);
        handleKeyAction(key, modifiers, GLFW.GLFW_PRESS);
    }

    public static void pressModifier(int key) {
        pressModifier(key, 0);
    }

    public static void releaseModifier(int key, int modifiers) {
        PRESSED_MODIFIERS.merge(key, -1, Integer::sum);
        handleKeyAction(key, modifiers, GLFW.GLFW_RELEASE);
    }

    public static void releaseModifier(int key) {
        releaseModifier(key, 0);
    }

    public static void typeChar(char character, int modifiers) {
        Minecraft.getInstance().keyboardHandler.charTyped(Minecraft.getInstance().getWindow().getWindow(), character,
            modifiers);
    }

    public static void typeChar(char character) {
        typeChar(character, 0);
    }

    public static void pressMouse(int button, int modifiers) {
        Minecraft.getInstance().mouseHandler.onPress(Minecraft.getInstance().getWindow().getWindow(), button, 1,
            modifiers);
    }

    public static void pressMouse(int button) {
        pressMouse(button, 0);
    }

    public static void releaseMouse(int button, int modifiers) {
        Minecraft.getInstance().mouseHandler.onPress(Minecraft.getInstance().getWindow().getWindow(), button, 0,
            modifiers);
    }

    public static void releaseMouse(int button) {
        releaseMouse(button, 0);
    }

    public static void setMousePos(double x, double y) {
        Minecraft.getInstance().mouseHandler.onMove(Minecraft.getInstance().getWindow().getWindow(), x, y);
    }

    public static void scrollMouse(double xOffset, double yOffset) {
        Minecraft.getInstance().mouseHandler.onScroll(Minecraft.getInstance().getWindow().getWindow(), xOffset,
            yOffset);
    }

    public static void typeChars(CharSequence characters) {
        for (int i = 0; i < characters.length(); i++) {
            char character = characters.charAt(i);
            typeChar(character);
        }
    }

    private static long AIR_TYPING_WARNING_TIME;

    public static void pressKeyForBind(int code) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientDataHolderVR dataHolder = ClientDataHolderVR.getInstance();

        if (dataHolder.vrSettings.keyboardPressBinds) {
            if (code != GLFW.GLFW_KEY_UNKNOWN) {
                pressKey(code);
            }
        } else if (minecraft.screen == null && ClientUtils.milliTime() - AIR_TYPING_WARNING_TIME >= 30000) {
            ClientUtils.addChatMessage(Component.translatable("vivecraft.messages.airtypingwarning"));
            AIR_TYPING_WARNING_TIME = ClientUtils.milliTime();
        }
    }


    public static void releaseKeyForBind(int code) {
        ClientDataHolderVR dataHolder = ClientDataHolderVR.getInstance();

        if (dataHolder.vrSettings.keyboardPressBinds && code != GLFW.GLFW_KEY_UNKNOWN) {
            releaseKey(code);
        }
    }
}
