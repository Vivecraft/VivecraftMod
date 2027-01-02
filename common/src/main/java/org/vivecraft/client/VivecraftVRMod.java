package org.vivecraft.client;

import net.minecraft.SharedConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.apache.commons.lang3.ArrayUtils;
import org.lwjgl.sdl.SDLScancode;
import org.vivecraft.client_vr.gameplay.screenhandlers.GuiHandler;
import org.vivecraft.client_vr.provider.control.HandedKeyBinding;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;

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

    private Set<KeyMapping> vanillaBindingSet;

    public final KeyMapping.Category categoryClimbey = KeyMapping.Category.register(
        Identifier.fromNamespaceAndPath("vivecraft", "key.category.climbey"));

    public final KeyMapping.Category categoryGui = KeyMapping.Category.register(
        Identifier.fromNamespaceAndPath("vivecraft", "key.category.gui"));

    public final KeyMapping.Category categoryKeyboard = KeyMapping.Category.register(
        Identifier.fromNamespaceAndPath("vivecraft", "key.category.keyboard"));

    public final HandedKeyBinding keyClimbeyGrab = new HandedKeyBinding("vivecraft.key.climbeyGrab",
        SDLScancode.SDL_SCANCODE_UNKNOWN, this.categoryClimbey);
    public final HandedKeyBinding keyClimbeyJump = new HandedKeyBinding("vivecraft.key.climbeyJump",
        SDLScancode.SDL_SCANCODE_UNKNOWN, this.categoryClimbey);
    public final KeyMapping keyExportWorld = new KeyMapping("vivecraft.key.exportWorld",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.MISC);
    public final KeyMapping keyFreeMoveRotate = new KeyMapping("vivecraft.key.freeMoveRotate",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.MOVEMENT);
    public final KeyMapping keyFreeMoveStrafe = new KeyMapping("vivecraft.key.freeMoveStrafe",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.MOVEMENT);
    public final KeyMapping keyHotbarNext = new KeyMapping("vivecraft.key.hotbarNext",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.INVENTORY);
    public final KeyMapping keyHotbarPrev = new KeyMapping("vivecraft.key.hotbarPrev",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.INVENTORY);
    public final KeyMapping keyHotbarScroll = new KeyMapping("vivecraft.key.hotbarScroll",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.INVENTORY);
    public final KeyMapping keyHotbarSwipeX = new KeyMapping("vivecraft.key.hotbarSwipeX",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.INVENTORY);
    public final KeyMapping keyHotbarSwipeY = new KeyMapping("vivecraft.key.hotbarSwipeY",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.INVENTORY);
    public final KeyMapping keyMenuButton = new KeyMapping("vivecraft.key.ingameMenuButton",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.MISC);
    public final KeyMapping keyMoveThirdPersonCam = new KeyMapping("vivecraft.key.moveThirdPersonCam",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.MISC);
    public final KeyMapping keyQuickHandheldCam = new KeyMapping("vivecraft.key.quickHandheldCam",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.MISC);
    public final KeyMapping keyQuickCommand1 = new KeyMapping("vivecraft.key.quickcommand1",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.MISC);
    public final KeyMapping keyQuickCommand2 = new KeyMapping("vivecraft.key.quickcommand2",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.MISC);
    public final KeyMapping keyQuickCommand3 = new KeyMapping("vivecraft.key.quickcommand3",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.MISC);
    public final KeyMapping keyQuickCommand4 = new KeyMapping("vivecraft.key.quickcommand4",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.MISC);
    public final KeyMapping keyQuickCommand5 = new KeyMapping("vivecraft.key.quickcommand5",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.MISC);
    public final KeyMapping keyQuickCommand6 = new KeyMapping("vivecraft.key.quickcommand6",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.MISC);
    public final KeyMapping keyQuickCommand7 = new KeyMapping("vivecraft.key.quickcommand7",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.MISC);
    public final KeyMapping keyQuickCommand8 = new KeyMapping("vivecraft.key.quickcommand8",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.MISC);
    public final KeyMapping keyQuickCommand9 = new KeyMapping("vivecraft.key.quickcommand9",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.MISC);
    public final KeyMapping keyQuickCommand10 = new KeyMapping("vivecraft.key.quickcommand10",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.MISC);
    public final KeyMapping keyQuickCommand11 = new KeyMapping("vivecraft.key.quickcommand11",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.MISC);
    public final KeyMapping keyQuickCommand12 = new KeyMapping("vivecraft.key.quickcommand12",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.MISC);
    public final KeyMapping[] keyQuickCommands = new KeyMapping[]{
        this.keyQuickCommand1, this.keyQuickCommand2, this.keyQuickCommand3, this.keyQuickCommand4,
        this.keyQuickCommand5, this.keyQuickCommand6, this.keyQuickCommand7, this.keyQuickCommand8,
        this.keyQuickCommand9, this.keyQuickCommand10, this.keyQuickCommand11, this.keyQuickCommand12
    };
    public final KeyMapping keyQuickTorch = new KeyMapping("vivecraft.key.quickTorch",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.GAMEPLAY);
    public final KeyMapping keyQuickSwap = new KeyMapping("vivecraft.key.quickSwap",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.INVENTORY);
    public final KeyMapping keyRadialMenu = new KeyMapping("vivecraft.key.radialMenu",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.MISC);
    public final KeyMapping keyRotateAxis = new KeyMapping("vivecraft.key.rotateAxis",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.MOVEMENT);
    public final KeyMapping keyFlickStick = new KeyMapping("vivecraft.key.flickStick",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.MOVEMENT);
    public final KeyMapping keyRotateFree = new KeyMapping("vivecraft.key.rotateFree",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.MOVEMENT);
    public final KeyMapping keyRotateLeft = new KeyMapping("vivecraft.key.rotateLeft",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.MOVEMENT);
    public final KeyMapping keyRotateRight = new KeyMapping("vivecraft.key.rotateRight",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.MOVEMENT);
    public final KeyMapping keySwapMirrorView = new KeyMapping("vivecraft.key.swapMirrorView",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.MISC);
    public final KeyMapping keyTeleport = new KeyMapping("vivecraft.key.teleport",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.MOVEMENT);
    public final KeyMapping keyTeleportFallback = new KeyMapping("vivecraft.key.teleportFallback",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.MOVEMENT);
    public final KeyMapping keyToggleHandheldCam = new KeyMapping("vivecraft.key.toggleHandheldCam",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.MISC);
    public final KeyMapping keyToggleKeyboard = new KeyMapping("vivecraft.key.toggleKeyboard",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.MISC);
    public final KeyMapping keyToggleMovement = new KeyMapping("vivecraft.key.toggleMovement",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.MOVEMENT);
    public final KeyMapping keyToggleWalkUpBlocks = new KeyMapping("vivecraft.key.toggleWalkUp",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.MOVEMENT);
    public final KeyMapping keyTogglePlayerList = new KeyMapping("vivecraft.key.togglePlayerList",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.MULTIPLAYER);
    public final HandedKeyBinding keyTrackpadTouch = new HandedKeyBinding("vivecraft.key.trackpadTouch",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.MISC);
    public final HandedKeyBinding keyVRInteract = new HandedKeyBinding("vivecraft.key.vrInteract",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.GAMEPLAY);
    public final KeyMapping keyWalkabout = new KeyMapping("vivecraft.key.walkabout",
        SDLScancode.SDL_SCANCODE_UNKNOWN, KeyMapping.Category.MOVEMENT);

    // vanilla debug keys that are not rebindable
    public final KeyMapping keyChunkSectionPaths = new KeyMapping("vivecraft.key.vanillaDebugChunkSectionPaths",
        SDLScancode.SDL_SCANCODE_E, KeyMapping.Category.DEBUG);
    public final KeyMapping keyToggleFog = new KeyMapping("vivecraft.key.vanillaDebugToggleFog",
        SDLScancode.SDL_SCANCODE_F, KeyMapping.Category.DEBUG);
    public final KeyMapping keySmartCull = new KeyMapping("vivecraft.key.vanillaDebugSmartCull",
        SDLScancode.SDL_SCANCODE_L, KeyMapping.Category.DEBUG);
    public final KeyMapping keyMultiDraw = new KeyMapping("vivecraft.key.vanillaDebugMultiDraw",
        SDLScancode.SDL_SCANCODE_M, KeyMapping.Category.DEBUG);
    public final KeyMapping keyChunkSectionOctree = new KeyMapping("vivecraft.key.vanillaDebugChunkSectionOctree",
        SDLScancode.SDL_SCANCODE_O, KeyMapping.Category.DEBUG);
    public final KeyMapping keyCaptureFrustum = new KeyMapping("vivecraft.key.vanillaDebugCaptureFrustum",
        SDLScancode.SDL_SCANCODE_U, KeyMapping.Category.DEBUG);
    public final KeyMapping keyChunkSectionVisibility = new KeyMapping(
        "vivecraft.key.vanillaDebugChunkSectionVisibility",
        SDLScancode.SDL_SCANCODE_V, KeyMapping.Category.DEBUG);
    public final KeyMapping keyWireFrame = new KeyMapping("vivecraft.key.vanillaDebugWireFrame",
        SDLScancode.SDL_SCANCODE_W, KeyMapping.Category.DEBUG);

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

            if (SharedConstants.DEBUG_HOTKEYS) {
                // add keybinds for the vanilla debug keys
                this.vanillaDebugBindingSet.add(this.keyChunkSectionPaths);
                this.vanillaDebugBindingSet.add(this.keyToggleFog);
                this.vanillaDebugBindingSet.add(this.keySmartCull);
                this.vanillaDebugBindingSet.add(this.keyMultiDraw);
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
