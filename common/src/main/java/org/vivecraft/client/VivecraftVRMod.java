package org.vivecraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.SharedConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.apache.commons.lang3.ArrayUtils;
import org.lwjgl.glfw.GLFW;
import org.vivecraft.client_vr.gameplay.screenhandlers.GuiHandler;
import org.vivecraft.client_vr.provider.HandedKeyBinding;

import java.util.*;

public class VivecraftVRMod {

    private static final Minecraft MC = Minecraft.getInstance();

    public static final VivecraftVRMod INSTANCE = new VivecraftVRMod();

    private Set<KeyMapping> allKeyBindingSet;

    // key binds that are settable by the user
    private Set<KeyMapping> userKeyBindingSet;

    // key binds that are needed internally, but are not required to be set by the user
    private Set<KeyMapping> hiddenKeyBindingSet;

    // dummy keybinds that activate hardcoded vanilla debug features
    private Set<KeyMapping> vanillaDebugBindingSet;
    // override map, since these debug keybinds would block regular inputs
    private final Map<KeyMapping, Integer> vanillaDebugKeyOverride = new HashMap<>();

    private Set<KeyMapping> vanillaBindingSet;

    public final String categoryClimbey = "vivecraft.key.category.climbey";

    public final String categoryGui = "vivecraft.key.category.gui";

    public final String categoryKeyboard = "vivecraft.key.category.keyboard";

    public final String categoryDebug = "vivecraft.key.category.debug";

    public final HandedKeyBinding keyClimbeyGrab = new HandedKeyBinding("vivecraft.key.climbeyGrab",
        GLFW.GLFW_KEY_UNKNOWN, this.categoryClimbey);
    public final HandedKeyBinding keyClimbeyJump = new HandedKeyBinding("vivecraft.key.climbeyJump",
        GLFW.GLFW_KEY_UNKNOWN, this.categoryClimbey);
    public final KeyMapping keyExportWorld = new KeyMapping("vivecraft.key.exportWorld",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MISC);
    public final KeyMapping keyFreeMoveRotate = new KeyMapping("vivecraft.key.freeMoveRotate",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MOVEMENT);
    public final KeyMapping keyFreeMoveStrafe = new KeyMapping("vivecraft.key.freeMoveStrafe",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MOVEMENT);
    public final KeyMapping keyHotbarNext = new KeyMapping("vivecraft.key.hotbarNext",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_INVENTORY);
    public final KeyMapping keyHotbarPrev = new KeyMapping("vivecraft.key.hotbarPrev",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_INVENTORY);
    public final KeyMapping keyHotbarScroll = new KeyMapping("vivecraft.key.hotbarScroll",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_INVENTORY);
    public final KeyMapping keyHotbarSwipeX = new KeyMapping("vivecraft.key.hotbarSwipeX",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_INVENTORY);
    public final KeyMapping keyHotbarSwipeY = new KeyMapping("vivecraft.key.hotbarSwipeY",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_INVENTORY);
    public final KeyMapping keyMenuButton = new KeyMapping("vivecraft.key.ingameMenuButton",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MISC);
    public final KeyMapping keyMoveThirdPersonCam = new KeyMapping("vivecraft.key.moveThirdPersonCam",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MISC);
    public final KeyMapping keyQuickHandheldCam = new KeyMapping("vivecraft.key.quickHandheldCam",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MISC);
    public final KeyMapping keyQuickCommand1 = new KeyMapping("vivecraft.key.quickcommand1",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MISC);
    public final KeyMapping keyQuickCommand2 = new KeyMapping("vivecraft.key.quickcommand2",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MISC);
    public final KeyMapping keyQuickCommand3 = new KeyMapping("vivecraft.key.quickcommand3",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MISC);
    public final KeyMapping keyQuickCommand4 = new KeyMapping("vivecraft.key.quickcommand4",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MISC);
    public final KeyMapping keyQuickCommand5 = new KeyMapping("vivecraft.key.quickcommand5",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MISC);
    public final KeyMapping keyQuickCommand6 = new KeyMapping("vivecraft.key.quickcommand6",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MISC);
    public final KeyMapping keyQuickCommand7 = new KeyMapping("vivecraft.key.quickcommand7",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MISC);
    public final KeyMapping keyQuickCommand8 = new KeyMapping("vivecraft.key.quickcommand8",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MISC);
    public final KeyMapping keyQuickCommand9 = new KeyMapping("vivecraft.key.quickcommand9",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MISC);
    public final KeyMapping keyQuickCommand10 = new KeyMapping("vivecraft.key.quickcommand10",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MISC);
    public final KeyMapping keyQuickCommand11 = new KeyMapping("vivecraft.key.quickcommand11",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MISC);
    public final KeyMapping keyQuickCommand12 = new KeyMapping("vivecraft.key.quickcommand12",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MISC);
    public final KeyMapping[] keyQuickCommands = new KeyMapping[]{
        this.keyQuickCommand1, this.keyQuickCommand2, this.keyQuickCommand3, this.keyQuickCommand4,
        this.keyQuickCommand5, this.keyQuickCommand6, this.keyQuickCommand7, this.keyQuickCommand8,
        this.keyQuickCommand9, this.keyQuickCommand10, this.keyQuickCommand11, this.keyQuickCommand12
    };
    public final KeyMapping keyQuickTorch = new KeyMapping("vivecraft.key.quickTorch",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_GAMEPLAY);
    public final KeyMapping keyQuickSwap = new KeyMapping("vivecraft.key.quickSwap",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_INVENTORY);
    public final KeyMapping keyRadialMenu = new KeyMapping("vivecraft.key.radialMenu",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MISC);
    public final KeyMapping keyRotateAxis = new KeyMapping("vivecraft.key.rotateAxis",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MOVEMENT);
    public final KeyMapping keyFlickStick = new KeyMapping("vivecraft.key.flickStick",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MOVEMENT);
    public final KeyMapping keyRotateFree = new KeyMapping("vivecraft.key.rotateFree",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MOVEMENT);
    public final KeyMapping keyRotateLeft = new KeyMapping("vivecraft.key.rotateLeft",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MOVEMENT);
    public final KeyMapping keyRotateRight = new KeyMapping("vivecraft.key.rotateRight",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MOVEMENT);
    public final KeyMapping keySwapMirrorView = new KeyMapping("vivecraft.key.swapMirrorView",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MISC);
    public final KeyMapping keyTeleport = new KeyMapping("vivecraft.key.teleport",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MOVEMENT);
    public final KeyMapping keyTeleportFallback = new KeyMapping("vivecraft.key.teleportFallback",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MOVEMENT);
    public final KeyMapping keyToggleHandheldCam = new KeyMapping("vivecraft.key.toggleHandheldCam",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MISC);
    public final KeyMapping keyToggleKeyboard = new KeyMapping("vivecraft.key.toggleKeyboard",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MISC);
    public final KeyMapping keyToggleMovement = new KeyMapping("vivecraft.key.toggleMovement",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MOVEMENT);
    public final KeyMapping keyToggleWalkUpBlocks = new KeyMapping("vivecraft.key.toggleWalkUp",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MOVEMENT);
    public final KeyMapping keyTogglePlayerList = new KeyMapping("vivecraft.key.togglePlayerList",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MULTIPLAYER);
    public final HandedKeyBinding keyTrackpadTouch = new HandedKeyBinding("vivecraft.key.trackpadTouch",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MISC);
    public final HandedKeyBinding keyVRInteract = new HandedKeyBinding("vivecraft.key.vrInteract",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_GAMEPLAY);
    public final KeyMapping keyWalkabout = new KeyMapping("vivecraft.key.walkabout",
        GLFW.GLFW_KEY_UNKNOWN, KeyMapping.CATEGORY_MOVEMENT);

    // vanilla debug keys that are not rebindable
    public final KeyMapping keyChunkSectionPaths = addOverrideFor(GLFW.GLFW_KEY_E,
        new KeyMapping("vivecraft.key.vanillaDebugChunkSectionPaths", GLFW.GLFW_KEY_UNKNOWN, this.categoryDebug));
    public final KeyMapping keyToggleFog = addOverrideFor(GLFW.GLFW_KEY_F,
        new KeyMapping("vivecraft.key.vanillaDebugToggleFog", GLFW.GLFW_KEY_UNKNOWN, this.categoryDebug));
    public final KeyMapping keySmartCull = addOverrideFor(GLFW.GLFW_KEY_L,
        new KeyMapping("vivecraft.key.vanillaDebugSmartCull", GLFW.GLFW_KEY_UNKNOWN, this.categoryDebug));
    public final KeyMapping keyChunkSectionOctree = addOverrideFor(GLFW.GLFW_KEY_O,
        new KeyMapping("vivecraft.key.vanillaDebugChunkSectionOctree", GLFW.GLFW_KEY_UNKNOWN, this.categoryDebug));
    public final KeyMapping keyCaptureFrustum = addOverrideFor(GLFW.GLFW_KEY_U,
        new KeyMapping("vivecraft.key.vanillaDebugCaptureFrustum", GLFW.GLFW_KEY_UNKNOWN, this.categoryDebug));
    public final KeyMapping keyChunkSectionVisibility = addOverrideFor(GLFW.GLFW_KEY_V,
        new KeyMapping("vivecraft.key.vanillaDebugChunkSectionVisibility", GLFW.GLFW_KEY_UNKNOWN, this.categoryDebug));
    public final KeyMapping keyWireFrame = addOverrideFor(GLFW.GLFW_KEY_W,
        new KeyMapping("vivecraft.key.vanillaDebugWireFrame", GLFW.GLFW_KEY_UNKNOWN, this.categoryDebug));

    // vanilla debug keys that are not rebindable
    public final KeyMapping keyClearChat = addOverrideFor(GLFW.GLFW_KEY_D,
        new KeyMapping("vivecraft.key.vanillaDebugClearChat", GLFW.GLFW_KEY_UNKNOWN, this.categoryDebug));
    public final KeyMapping keyCopyPosition = addOverrideFor(GLFW.GLFW_KEY_C,
        new KeyMapping("vivecraft.key.vanillaDebugCopyLocation", GLFW.GLFW_KEY_UNKNOWN, this.categoryDebug));
    public final KeyMapping keyCopyData = addOverrideFor(GLFW.GLFW_KEY_I,
        new KeyMapping("vivecraft.key.vanillaDebugCopyRecreateCommand", GLFW.GLFW_KEY_UNKNOWN, this.categoryDebug));
    public final KeyMapping keyDumpTextures = addOverrideFor(GLFW.GLFW_KEY_S,
        new KeyMapping("vivecraft.key.vanillaDebugDumpDynamicTextures", GLFW.GLFW_KEY_UNKNOWN, this.categoryDebug));
    public final KeyMapping keyDumpVersion = addOverrideFor(GLFW.GLFW_KEY_V,
        new KeyMapping("vivecraft.key.vanillaDebugDumpVersion", GLFW.GLFW_KEY_UNKNOWN, this.categoryDebug));
    public final KeyMapping keyFocusPause = addOverrideFor(GLFW.GLFW_KEY_P,
        new KeyMapping("vivecraft.key.vanillaDebugFocusPause", GLFW.GLFW_KEY_UNKNOWN, this.categoryDebug));
    public final KeyMapping keyFpsChart = addOverrideFor(GLFW.GLFW_KEY_2,
        new KeyMapping("vivecraft.key.vanillaDebugFpsCharts", GLFW.GLFW_KEY_UNKNOWN, this.categoryDebug));
    public final KeyMapping keyNetworkChart = addOverrideFor(GLFW.GLFW_KEY_3,
        new KeyMapping("vivecraft.key.vanillaDebugNetworkCharts", GLFW.GLFW_KEY_UNKNOWN, this.categoryDebug));
    public final KeyMapping keyOverlay = addOverrideFor(GLFW.GLFW_KEY_F3,
        new KeyMapping("vivecraft.key.vanillaDebugOverlay", GLFW.GLFW_KEY_UNKNOWN, this.categoryDebug));
    public final KeyMapping keyProfiling = addOverrideFor(GLFW.GLFW_KEY_L,
        new KeyMapping("vivecraft.key.vanillaDebugProfiling", GLFW.GLFW_KEY_UNKNOWN, this.categoryDebug));
    public final KeyMapping keyProfileChart = addOverrideFor(GLFW.GLFW_KEY_1,
        new KeyMapping("vivecraft.key.vanillaDebugProfilingChart", GLFW.GLFW_KEY_UNKNOWN, this.categoryDebug));
    public final KeyMapping keyReloadChunks = addOverrideFor(GLFW.GLFW_KEY_A,
        new KeyMapping("vivecraft.key.vanillaDebugReloadChunk", GLFW.GLFW_KEY_UNKNOWN, this.categoryDebug));
    public final KeyMapping keyReloadResourcepacks = addOverrideFor(GLFW.GLFW_KEY_T,
        new KeyMapping("vivecraft.key.vanillaDebugReloadResourcePacks", GLFW.GLFW_KEY_UNKNOWN, this.categoryDebug));
    public final KeyMapping keyAdvancedTooltips = addOverrideFor(GLFW.GLFW_KEY_H,
        new KeyMapping("vivecraft.key.vanillaDebugShowAdvancedTooltips", GLFW.GLFW_KEY_UNKNOWN, this.categoryDebug));
    public final KeyMapping keyChunkBorders = addOverrideFor(GLFW.GLFW_KEY_G,
        new KeyMapping("vivecraft.key.vanillaDebugShowChunkBorders", GLFW.GLFW_KEY_UNKNOWN, this.categoryDebug));
    public final KeyMapping keyShowHitboxes = addOverrideFor(GLFW.GLFW_KEY_B,
        new KeyMapping("vivecraft.key.vanillaDebugShowHitboxes", GLFW.GLFW_KEY_UNKNOWN, this.categoryDebug));
    public final KeyMapping keySpectate = addOverrideFor(GLFW.GLFW_KEY_N,
        new KeyMapping("vivecraft.key.vanillaDebugSpectate", GLFW.GLFW_KEY_UNKNOWN, this.categoryDebug));

    private KeyMapping addOverrideFor(int override, KeyMapping keyMapping) {
        this.vanillaDebugKeyOverride.put(keyMapping, override);
        return keyMapping;
    }

    public InputConstants.Key getOverrideFor(KeyMapping keyMapping) {
        Integer keyCode = this.vanillaDebugKeyOverride.get(keyMapping);
        if (keyCode != null && keyCode != GLFW.GLFW_KEY_UNKNOWN) {
            return InputConstants.Type.KEYSYM.getOrCreate(keyCode);
        } else {
            return keyMapping.key;
        }
    }

    /**
     * initializes the Vivecraft KeyMapping sets, if they aren't set yet
     */
    private void setupKeybindingSets() {
        if (this.userKeyBindingSet == null || this.hiddenKeyBindingSet == null) {
            this.userKeyBindingSet = new LinkedHashSet<>();
            this.hiddenKeyBindingSet = new LinkedHashSet<>();
            this.allKeyBindingSet = new LinkedHashSet<>();
            this.vanillaDebugBindingSet = new LinkedHashSet<>();

            this.userKeyBindingSet.add(this.keyRotateLeft);
            this.userKeyBindingSet.add(this.keyRotateRight);
            this.userKeyBindingSet.add(this.keyTeleport);
            this.userKeyBindingSet.add(this.keyTeleportFallback);
            this.userKeyBindingSet.add(this.keyToggleMovement);
            this.userKeyBindingSet.add(this.keyQuickTorch);
            this.userKeyBindingSet.add(this.keyQuickSwap);
            this.userKeyBindingSet.add(this.keySwapMirrorView);
            this.userKeyBindingSet.add(this.keyExportWorld);
            this.userKeyBindingSet.add(this.keyMoveThirdPersonCam);
            this.userKeyBindingSet.add(this.keyTogglePlayerList);
            this.userKeyBindingSet.add(this.keyToggleHandheldCam);
            this.userKeyBindingSet.add(this.keyQuickHandheldCam);
            this.userKeyBindingSet.add(this.keyToggleKeyboard);
            this.userKeyBindingSet.add(this.keyQuickCommand1);
            this.userKeyBindingSet.add(this.keyQuickCommand2);
            this.userKeyBindingSet.add(this.keyQuickCommand3);
            this.userKeyBindingSet.add(this.keyQuickCommand4);
            this.userKeyBindingSet.add(this.keyQuickCommand5);
            this.userKeyBindingSet.add(this.keyQuickCommand6);
            this.userKeyBindingSet.add(this.keyQuickCommand7);
            this.userKeyBindingSet.add(this.keyQuickCommand8);
            this.userKeyBindingSet.add(this.keyQuickCommand9);
            this.userKeyBindingSet.add(this.keyQuickCommand10);
            this.userKeyBindingSet.add(this.keyQuickCommand11);
            this.userKeyBindingSet.add(this.keyQuickCommand12);
            this.userKeyBindingSet.add(this.keyToggleWalkUpBlocks);

            this.hiddenKeyBindingSet.add(GuiHandler.KEY_LEFT_CLICK);
            this.hiddenKeyBindingSet.add(GuiHandler.KEY_RIGHT_CLICK);
            this.hiddenKeyBindingSet.add(GuiHandler.KEY_MIDDLE_CLICK);
            this.hiddenKeyBindingSet.add(GuiHandler.KEY_SHIFT);
            this.hiddenKeyBindingSet.add(GuiHandler.KEY_CTRL);
            this.hiddenKeyBindingSet.add(GuiHandler.KEY_ALT);
            this.hiddenKeyBindingSet.add(GuiHandler.KEY_SCROLL_UP);
            this.hiddenKeyBindingSet.add(GuiHandler.KEY_SCROLL_DOWN);
            this.hiddenKeyBindingSet.add(GuiHandler.KEY_SCROLL_AXIS);
            this.hiddenKeyBindingSet.add(GuiHandler.KEY_KEYBOARD_CLICK);
            this.hiddenKeyBindingSet.add(GuiHandler.KEY_KEYBOARD_SHIFT);
            this.hiddenKeyBindingSet.add(this.keyClimbeyGrab);
            this.hiddenKeyBindingSet.add(this.keyClimbeyJump);
            this.hiddenKeyBindingSet.add(this.keyMenuButton);
            this.hiddenKeyBindingSet.add(this.keyRadialMenu);
            this.hiddenKeyBindingSet.add(this.keyHotbarSwipeX);
            this.hiddenKeyBindingSet.add(this.keyHotbarSwipeY);
            this.hiddenKeyBindingSet.add(this.keyTrackpadTouch);

            this.hiddenKeyBindingSet.add(this.keyRotateAxis);
            this.hiddenKeyBindingSet.add(this.keyFlickStick);
            this.hiddenKeyBindingSet.add(this.keyRotateFree);
            this.hiddenKeyBindingSet.add(this.keyFreeMoveRotate);
            this.hiddenKeyBindingSet.add(this.keyFreeMoveStrafe);
            this.hiddenKeyBindingSet.add(this.keyHotbarNext);
            this.hiddenKeyBindingSet.add(this.keyHotbarPrev);
            this.hiddenKeyBindingSet.add(this.keyHotbarScroll);
            this.hiddenKeyBindingSet.add(this.keyVRInteract);
            this.hiddenKeyBindingSet.add(this.keyWalkabout);

            this.vanillaDebugBindingSet.add(this.keyOverlay);
            this.vanillaDebugBindingSet.add(this.keyClearChat);
            this.vanillaDebugBindingSet.add(this.keyCopyPosition);
            this.vanillaDebugBindingSet.add(this.keyCopyData);
            this.vanillaDebugBindingSet.add(this.keyDumpTextures);
            this.vanillaDebugBindingSet.add(this.keyDumpVersion);
            this.vanillaDebugBindingSet.add(this.keyFocusPause);
            this.vanillaDebugBindingSet.add(this.keyFpsChart);
            this.vanillaDebugBindingSet.add(this.keyNetworkChart);
            this.vanillaDebugBindingSet.add(this.keyProfiling);
            this.vanillaDebugBindingSet.add(this.keyProfileChart);
            this.vanillaDebugBindingSet.add(this.keyReloadChunks);
            this.vanillaDebugBindingSet.add(this.keyReloadResourcepacks);
            this.vanillaDebugBindingSet.add(this.keyAdvancedTooltips);
            this.vanillaDebugBindingSet.add(this.keyChunkBorders);
            this.vanillaDebugBindingSet.add(this.keyShowHitboxes);
            this.vanillaDebugBindingSet.add(this.keySpectate);

            if (SharedConstants.DEBUG_HOTKEYS) {
                // add keybinds for the vanilla debug keys
                this.vanillaDebugBindingSet.add(this.keyChunkSectionPaths);
                this.vanillaDebugBindingSet.add(this.keyToggleFog);
                this.vanillaDebugBindingSet.add(this.keySmartCull);
                this.vanillaDebugBindingSet.add(this.keyChunkSectionOctree);
                this.vanillaDebugBindingSet.add(this.keyCaptureFrustum);
                this.vanillaDebugBindingSet.add(this.keyChunkSectionVisibility);
                this.vanillaDebugBindingSet.add(this.keyWireFrame);
            }

            this.allKeyBindingSet.addAll(this.userKeyBindingSet);
            this.allKeyBindingSet.addAll(this.hiddenKeyBindingSet);
        }
    }

    /**
     * @return a set with all Vivecraft bindings that are added to the Minecraft settings
     */
    public Set<KeyMapping> getUserKeyBindings() {
        setupKeybindingSets();
        return this.userKeyBindingSet;
    }

    /**
     * @return a set with all Vivecraft bindings that are hidden from the Minecraft settings
     */
    public Set<KeyMapping> getHiddenKeyBindings() {
        setupKeybindingSets();
        return this.hiddenKeyBindingSet;
    }

    /**
     * @return a set with containing user changeable keybinds and the hardcoded debug keybinds
     */
    public Set<KeyMapping> getNonHiddenKeybinds() {
        setupKeybindingSets();
        Set<KeyMapping> combindSet = new HashSet<>(this.vanillaDebugBindingSet);
        combindSet.addAll(Arrays.asList(Minecraft.getInstance().options.keyMappings));
        return combindSet;
    }

    /**
     * @return a set with all Vivecraft bindings
     */
    public Set<KeyMapping> getAllKeyBindings() {
        setupKeybindingSets();
        return this.allKeyBindingSet;
    }

    /**
     * sets the vanilla KeyMappings, adds the Vivecraft KeyMapping categories
     * and adds the Vivecraft user KeyMappings to the KeyMapping array
     *
     * @param keyBindings array with the Vanilla KeyMappings
     * @return combined array with the Vanilla and Vivecraft user KeyMappings
     */
    public KeyMapping[] initializeBindings(KeyMapping[] keyBindings) {
        for (KeyMapping keyMapping : this.getUserKeyBindings()) {
            keyBindings = ArrayUtils.add(keyBindings, keyMapping);
        }

        // Copy the bindings array here, so we know which ones are from mods
        this.setVanillaBindings(keyBindings);

        Map<String, Integer> map = KeyMapping.CATEGORY_SORT_ORDER;
        map.put(this.categoryGui, 8);
        map.put(this.categoryClimbey, 9);
        map.put(this.categoryKeyboard, 10);
        map.put(this.categoryDebug, 11);
        return keyBindings;
    }

    /**
     * sets the Vanilla bindings
     *
     * @param bindings array with the vanilla KeyMappings
     */
    public void setVanillaBindings(KeyMapping[] bindings) {
        this.vanillaBindingSet = new HashSet<>(Arrays.asList(bindings));
        // add hidden keys, since those are not in there
        this.vanillaBindingSet.addAll(this.hiddenKeyBindingSet);
    }

    /**
     * checks if the given KeyMapping is from vivecraft or not
     *
     * @param keyMapping KeyMapping to check
     * @return true if it's a vivecraft key
     */
    public boolean isSafeBinding(KeyMapping keyMapping) {
        return this.getAllKeyBindings().contains(keyMapping) || keyMapping == MC.options.keyChat ||
            keyMapping == MC.options.keyInventory;
    }

    /**
     * checks if the given KeyMapping is from another mod
     *
     * @param keyMapping KeyMapping to check
     * @return true if it's from another mod
     */
    public boolean isModBinding(KeyMapping keyMapping) {
        return !this.vanillaBindingSet.contains(keyMapping) && keyMapping != MC.options.keyUse;
    }
}
