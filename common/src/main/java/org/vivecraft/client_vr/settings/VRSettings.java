/**
 * Copyright 2013 Mark Browning, StellaArtois
 * Licensed under the LGPL 3.0 or later (See LICENSE.md for details)
 */
package org.vivecraft.client_vr.settings;

import com.google.gson.*;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import org.apache.commons.lang3.tuple.Pair;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.sdl.SDLKeyboard;
import org.lwjgl.sdl.SDLScancode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.vivecraft.Xloader;
import org.vivecraft.api.client.Tracker;
import org.vivecraft.api.client.data.CloseKeyboardContext;
import org.vivecraft.api.client.data.OpenKeyboardContext;
import org.vivecraft.client.VivecraftVRMod;
import org.vivecraft.client.render.VRPlayerRenderer;
import org.vivecraft.client.render.armor.VRArmorLayer;
import org.vivecraft.client.utils.ClientUtils;
import org.vivecraft.client.utils.LangHelper;
import org.vivecraft.client.utils.StencilHelper;
import org.vivecraft.client_vr.ClientDataHolderVR;
import org.vivecraft.client_vr.VRState;
import org.vivecraft.client_vr.gameplay.VRPlayer;
import org.vivecraft.client_vr.gameplay.screenhandlers.GuiHandler;
import org.vivecraft.client_vr.gameplay.screenhandlers.KeyboardHandler;
import org.vivecraft.client_vr.gameplay.trackers.DebugRenderTracker;
import org.vivecraft.client_vr.gui.keyboard.KeyboardTheme;
import org.vivecraft.client_vr.provider.ControllerTransform;
import org.vivecraft.client_vr.provider.MCVR;
import org.vivecraft.client_vr.render.VRShaders;
import org.vivecraft.common.utils.math.AngleOrder;
import org.vivecraft.mod_compat_vr.shaders.ShadersHelper;

import javax.annotation.Nullable;
import java.awt.*;
import java.io.*;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public class VRSettings {
    public static final int VERSION = 2;
    public static final Logger LOGGER = LoggerFactory.getLogger("Vivecraft");
    public static VRSettings INSTANCE;

    public static final int UNKNOWN_VERSION = 0;
    public static final String DEGREE = "\u00b0";

    public enum InertiaFactor implements OptionEnum<InertiaFactor> {
        NONE(1f / 0.01f),
        NORMAL(1f),
        LARGE(1f / 4f),
        MASSIVE(1f / 16f);

        private final float factor;

        InertiaFactor(float factor) {
            this.factor = factor;
        }

        public float getFactor() {
            return this.factor;
        }
    }

    public enum BowMode implements OptionEnum<BowMode> {
        OFF,
        VANILLA,
        ON
    }

    public enum RenderPointerElement implements OptionEnum<RenderPointerElement> {
        ALWAYS,
        WITH_HUD,
        NEVER
    }

    public enum ChatNotifications implements OptionEnum<ChatNotifications> {
        NONE,
        HAPTIC,
        SOUND,
        BOTH
    }

    public enum MirrorMode implements OptionEnum<MirrorMode> {
        OFF,
        CROPPED,
        SINGLE,
        DUAL,
        FIRST_PERSON,
        THIRD_PERSON,
        MIXED_REALITY,
        GUI
    }

    public enum MirrorGui implements OptionEnum<MirrorGui> {
        OFF,
        HUD_ONLY,
        ALWAYS
    }

    public enum MixedRealityGui implements OptionEnum<MixedRealityGui> {
        FIRST,
        THIRD,
        BOTH,
        SEPARATE
    }

    public enum HUDLock implements OptionEnum<HUDLock> {
        WRIST,
        HAND,
        HEAD
    }

    public enum FreeMove implements OptionEnum<FreeMove> {
        CONTROLLER,
        HMD,
        RUN_IN_PLACE,
        ROOM,
        WAIST,
        AUTO // only for flying
    }

    public enum RealisticJump implements OptionEnum<RealisticJump> {
        OFF,
        ON,
        AUTO
    }

    public enum MenuWorld implements OptionEnum<MenuWorld> {
        BOTH,
        CUSTOM,
        OFFICIAL,
        NONE
    }

    public enum WeaponCollision implements OptionEnum<WeaponCollision> {
        OFF,
        ON,
        AUTO
    }

    public enum RightClickDelay implements OptionEnum<RightClickDelay> {
        VANILLA,
        SLOW,
        SLOWER,
        SLOWEST
    }

    public enum ShaderGUIRender implements OptionEnum<ShaderGUIRender> {
        BEFORE_TRANSLUCENT_SOLID,
        AFTER_TRANSLUCENT,
        AFTER_SHADER
    }

    public enum VRProvider implements OptionEnum<VRProvider> {
        OPENVR,
        OPENXR,
        NULLVR
    }

    public enum ChatServerMessage implements OptionEnum<ChatServerMessage>, BooleanSupplier {
        ALWAYS {
            @Override
            public boolean getAsBoolean() {
                return true;
            }
        },
        SERVER_ONLY {
            @Override
            public boolean getAsBoolean() {
                return !Minecraft.getInstance().isLocalServer();
            }
        },
        NEVER {
            @Override
            public boolean getAsBoolean() {
                return false;
            }
        }
    }

    public enum UpdateType implements OptionEnum<UpdateType> {
        RELEASE,
        BETA,
        ALPHA
    }

    public enum AutoOpenKeyboard implements OptionEnum<AutoOpenKeyboard> {
        OFF,
        CHAT,
        ON
    }

    public enum PlayerModelType implements OptionEnum<PlayerModelType> {
        VANILLA,
        SPLIT_ARMS,
        SPLIT_ARMS_LEGS
    }

    public enum ModelArmsMode implements OptionEnum<ModelArmsMode> {
        OFF,
        SHOULDERS,
        COMPLETE
    }

    public enum DataSource implements OptionEnum<DataSource> {
        REALTIME,
        LOCAL,
        SERVER
    }

    public enum AimDevice implements OptionEnum<AimDevice> {
        CONTROLLER,
        HMD
    }

    @SettingField
    public int version = UNKNOWN_VERSION;

    @SettingField(VrOptions.VR_PLUGIN)
    public VRProvider stereoProviderPluginID = VRProvider.OPENVR;
    public boolean storeDebugAim = false;
    @SettingField
    public int smoothRunTickCount = 20;
    @SettingField
    public boolean smoothTick = false;

    @SettingField(VrOptions.NULLVR_HAPTICS)
    public boolean nullvrHaptics = true;
    @SettingField(VrOptions.NULLVR_IPD)
    public float nullvrIPD = 0.1F;
    @SettingField(VrOptions.NULLVR_EYE_ANGLE)
    public float nullvrEyeAngle = 2F;
    @SettingField(VrOptions.NULLVR_FOV)
    public float nullvrFOV = 110F;
    // Jrbudda's Options

    @SettingField(config = "QUICKCOMMAND", separate = true)
    public String[] vrQuickCommands = getQuickCommandsDefaults();
    @SettingField(config = "RADIAL", separate = true)
    public String[] vrRadialItems = getRadialItemsDefault();
    @SettingField(config = "RADIALALT", separate = true)
    public String[] vrRadialItemsAlt = getRadialItemsAltDefault();
    @SettingField(fixedSize = false)
    public String[] vrServerBlacklist = getServerBlacklistDefault();

    @SettingField(fixedSize = false)
    public int[] keyboardCodes = getKeyboardCodesDefault();

    // Control
    @SettingField(VrOptions.REVERSE_HANDS)
    public boolean reverseHands = false;
    @SettingField(VrOptions.SWAP_CONTROLS)
    public boolean swapControls = true;
    @SettingField(VrOptions.REVERSE_BOW)
    public boolean reverseShootingEye = false;
    @SettingField(VrOptions.AIM_DEVICE)
    public AimDevice aimDevice = AimDevice.CONTROLLER;
    @SettingField(value = VrOptions.WORLD_SCALE)
    public float worldScale = 1.0f;
    @SettingField(value = VrOptions.WORLD_ROTATION)
    public float worldRotation = 0f;
    public float worldRotationCached;
    @SettingField(value = VrOptions.WORLD_ROTATION_INCREMENT, config = "vrWorldRotationIncrement")
    public float worldRotationIncrement = 45f;
    @SettingField(VrOptions.WORLD_ROTATION_X_SENSITIVITY)
    public float worldRotationXSensitivity = 1f;
    @SettingField(VrOptions.X_SENSITIVITY)
    public float xSensitivity = 1f;
    @SettingField(VrOptions.Y_SENSITIVITY)
    public float ySensitivity = 1f;
    @SettingField(VrOptions.KEYHOLE)
    public float keyholeX = 15;
    @SettingField
    public double headToHmdLength = 0.10f;
    @SettingField
    public float autoCalibration = -1;
    @SettingField
    public float manualCalibration = -1;
    @SettingField
    public boolean fbtCalibrated = false;
    @SettingField
    public boolean fbtExtendedCalibrated = false;
    @SettingField
    public boolean unlabeledTrackersUsed = false;
    @SettingField(VrOptions.OSC_TRACKER_PORT)
    public int oscTrackerPort = 9000;
    @SettingField(config = "FBTOFFSETS")
    public Vector3f[] fbtOffsets = getFbtOffsetDefault();
    @SettingField(config = "FBTROTATIONS")
    public Quaternionf[] fbtRotations = getFbtRotationsDefault();
    @SettingField
    public boolean alwaysSimulateKeyboard = false;
    @SettingField(VrOptions.BOW_MODE)
    public BowMode bowMode = BowMode.ON;

    public int currentKeyboardLayout = 0;
    public final Map<String, KeyboardLayout> keyboardLayouts = getDefaultKeyboardLayouts();
    @SettingField(fixedSize = false) // custom is by default first to not break old settings
    public String[] keyboardLayoutOrder = new String[]{"custom", "en_us"};

    @SettingField
    public String keyboardKeys = this.keyboardLayouts.get("en_us").regular.get();
    @SettingField
    public String keyboardKeysShift = this.keyboardLayouts.get("en_us").shift.get();

    @SettingField(VrOptions.HRTF_SELECTION)
    public int hrtfSelection = 0;
    @SettingField(VrOptions.RIGHT_CLICK_DELAY)
    public RightClickDelay rightclickDelay = RightClickDelay.VANILLA;
    @SettingField(VrOptions.INGAME_BINDINGS_IN_GUI)
    public boolean ingameBindingsInGui = false;
    @SettingField(VrOptions.THIRDPERSON_ITEMTRANSFORMS)
    public boolean thirdPersonItems = false;
    @SettingField(VrOptions.THIRDPERSON_ITEMTRANSFORMS_CUSTOM)
    public boolean thirdPersonItemsCustom = true;
    //

    // Locomotion
    @SettingField(VrOptions.INERTIA_FACTOR)
    public InertiaFactor inertiaFactor = InertiaFactor.NORMAL;
    @SettingField(VrOptions.WALK_UP_BLOCKS)
    public boolean walkUpBlocks = true;     // VIVE default to enable climbing
    @SettingField(VrOptions.SIMULATE_FALLING)
    public boolean simulateFalling = true;  // VIVE if HMD is over empty space, fall
    @SettingField(value = VrOptions.WEAPON_COLLISION, config = "weaponCollisionNew")
    public WeaponCollision weaponCollision = WeaponCollision.AUTO;  // VIVE weapon hand collides with blocks/enemies
    @SettingField(VrOptions.FEET_COLLISION)
    public boolean feetCollision = true;  // VIVE weapon feet collides with blocks/enemies
    @SettingField(VrOptions.BLOCK_COLLISION)
    public boolean blockCollision = true;
    @SettingField(VrOptions.ENTITY_COLLISION)
    public boolean entityCollision = true;
    @SettingField(VrOptions.SWORD_BLOCK_COLLISION)
    public boolean swordBlockCollision = true;
    @SettingField(VrOptions.ONLY_SWORD_COLLISION)
    public boolean onlySwordCollision = false;
    @SettingField(VrOptions.REDUCED_PLAYER_REACH)
    public boolean reducedPlayerReach = true;
    @SettingField(VrOptions.ALLOW_BREAKING_CLIMBABLE)
    public boolean allowBreakingClimbable = true;
    @SettingField(VrOptions.ROOMSCALE_SPEAR_LUNGE)
    public boolean roomscaleSpearLunge = true;
    @SettingField(VrOptions.MOVEMENT_MULTIPLIER)
    public float movementSpeedMultiplier = 1.0f;   // VIVE - use full speed by default
    @SettingField(VrOptions.SPRINT_MOVEMENT_MULTIPLIER)
    public float sprintMovementSpeedMultiplier = 0f;   // values under 0.15 will use the same as regular movement multiplieer
    @SettingField(VrOptions.FREEMOVE_MODE)
    public FreeMove vrFreeMoveMode = FreeMove.CONTROLLER;
    @SettingField(VrOptions.FREEMOVE_FLY_MODE)
    public FreeMove vrFreeMoveFlyMode = FreeMove.AUTO;
    @SettingField(value = VrOptions.LIMIT_TELEPORT, config = "limitedTeleport")
    public boolean vrLimitedSurvivalTeleport = true;

    @SettingField(value = VrOptions.TELEPORT_UP_LIMIT, config = "teleportLimitUp")
    public int vrTeleportUpLimit = 1;
    @SettingField(value = VrOptions.TELEPORT_DOWN_LIMIT, config = "teleportLimitDown")
    public int vrTeleportDownLimit = 4;
    @SettingField(value = VrOptions.TELEPORT_HORIZ_LIMIT, config = "teleportLimitHoriz")
    public int vrTeleportHorizLimit = 16;

    @SettingField(VrOptions.PLAY_MODE_SEATED)
    public boolean seated = false;
    @SettingField(value = VrOptions.SEATED_HMD, config = "seatedhmd")
    public boolean seatedUseHMD = false;
    @SettingField
    public float jumpThreshold = 0.05f;
    @SettingField
    public float sneakThreshold = 0.4f;
    @SettingField
    public float crawlThreshold = 0.82f;
    @SettingField(VrOptions.REALISTIC_JUMP)
    public RealisticJump realisticJumpEnabled = RealisticJump.AUTO;
    @SettingField(VrOptions.REALISTIC_SNEAK)
    public boolean realisticSneakEnabled = true;
    @SettingField(VrOptions.REALISTIC_CLIMB)
    public boolean realisticClimbEnabled = true;
    @SettingField(VrOptions.REALISTIC_CLIMB_AUTOGRAB)
    public boolean climbingAutoGrab = true;
    @SettingField(VrOptions.VANILLA_CLIMBING)
    public boolean vanillaClimbing = true;
    @SettingField(VrOptions.REALISTIC_SWIM)
    public boolean realisticSwimEnabled = true;
    @SettingField(VrOptions.REALISTIC_ROW)
    public boolean realisticRowEnabled = true;
    @SettingField(VrOptions.REALISTIC_DISMOUNT)
    public boolean realisticDismountEnabled = true;
    @SettingField(VrOptions.REALISTIC_BLOCK_INTERACT)
    public boolean realisticBlockInteractEnabled = true;
    @SettingField(VrOptions.REALISTIC_ENTITY_INTERACT)
    public boolean realisticEntityInteractEnabled = true;
    @SettingField(VrOptions.REALISTIC_OPENING)
    public boolean doorHitting = true;
    @SettingField(VrOptions.BACKPACK_SWITCH)
    public boolean backpackSwitching = true;
    @SettingField(VrOptions.BACKPACK_SWITCH_MAIN_HAND)
    public String backpackMainHandKeybind = VivecraftVRMod.INSTANCE.keyQuickSwap.getName();
    @SettingField(VrOptions.BACKPACK_SWITCH_OFFHAND)
    public String backpackOffhandKeybind = Minecraft.getInstance().options.keySwapOffhand.getName();
    @SettingField(VrOptions.PHYSICAL_GUI)
    public boolean physicalGuiEnabled = false;
    @SettingField(VrOptions.WALK_MULTIPLIER)
    public float walkMultiplier = 1;
    @SettingField(VrOptions.ALLOW_CRAWLING)
    public boolean allowCrawling = true;
    @SettingField(value = VrOptions.BCB_ON, config = "bcbOn")
    public boolean vrShowBlueCircleBuddy = true;
    @SettingField(value = VrOptions.FEET_BODY_POSITION)
    public boolean feetBodyPosition = true;
    @SettingField(VrOptions.VEHICLE_ROTATION)
    public boolean vehicleRotation = true;
    @SettingField(VrOptions.ANALOG_MOVEMENT)
    public boolean analogMovement = true;
    @SettingField(VrOptions.DIGITAL_MOVEMENT_DEADZONE)
    public float digitalMovementDeadzone = 0.5F;
    @SettingField(VrOptions.AUTO_SPRINT)
    public boolean autoSprint = true;
    @SettingField(VrOptions.AUTO_SPRINT_THRESHOLD)
    public float autoSprintThreshold = 0.9f;
    @SettingField
    public Vector3f originOffset = new Vector3f(0.0F, 0.0F, 0.0F);
    @SettingField(VrOptions.ALLOW_STANDING_ORIGIN_OFFSET)
    public boolean allowStandingOriginOffset = false;
    @SettingField(VrOptions.SEATED_FREE_MOVE)
    public boolean seatedFreeMove = false;
    @SettingField(VrOptions.FORCE_STANDING_FREE_MOVE)
    public boolean forceStandingFreeMove = false;
    //

    // Rendering
    @SettingField(VrOptions.FSAA)
    public boolean useFsaa = false;   // default to off
    @SettingField(value = VrOptions.LOW_HEALTH_INDICATOR, config = "low_health_indicator")
    public boolean lowHealthIndicator = true;   // default to on
    @SettingField(VrOptions.HIT_INDICATOR)
    public boolean hitIndicator = true;   // default to on
    @SettingField(VrOptions.WATER_EFFECT)
    public boolean waterEffect = true;   // default to on
    @SettingField(VrOptions.PORTAL_EFFECT)
    public boolean portalEffect = true;   // default to on
    @SettingField(VrOptions.FREEZE_EFFECT)
    public boolean freezeEffect = true;   // default to on
    @SettingField(VrOptions.PUMPKIN_EFFECT)
    public boolean pumpkinEffect = true;   // default to on
    @SettingField(VrOptions.SLEEP_EFFECT)
    public boolean sleepEffect = true;   // default to on
    @SettingField(value = VrOptions.FOV_REDUCTION, config = "fovReduction")
    public boolean useFOVReduction = false;   // default to off
    @SettingField(VrOptions.FOV_REDUCTION_OFFSET)
    public float fovRedutioncOffset = 0.1f; // nice typo
    @SettingField(VrOptions.FOV_REDUCTION_MIN)
    public float fovReductionMin = 0.25f;
    @SettingField(value = VrOptions.STENCIL_ON, config = "stencilOn")
    public boolean vrUseStencil = true;
    @SettingField(VrOptions.STENCIL_BUFFER_DISABLE)
    public boolean stencilBufferDisable = false;
    @SettingField
    public boolean insideBlockSolidColor = false; // unused
    @SettingField(VrOptions.RENDER_SCALEFACTOR)
    public float renderScaleFactor = 1.0f;
    @SettingField(VrOptions.MIRROR_DISPLAY)
    public MirrorMode displayMirrorMode = MirrorMode.CROPPED;
    @SettingField(VrOptions.MIRROR_CROP)
    public float mirrorCrop = 0.15F;
    @SettingField(VrOptions.MIRROR_DUAL_SWAP)
    public boolean dualMirrorSwap = false;
    @SettingField(VrOptions.MIRROR_DUAL_CROP)
    public boolean dualMirrorCrop = false;
    @SettingField(VrOptions.MIRROR_EYE)
    public boolean displayMirrorLeftEye = false;
    @SettingField(VrOptions.MIRROR_CENTER_SMOOTH)
    public float displayMirrorCenterSmooth = 0.0F;
    @SettingField(VrOptions.MIRROR_SCREENSHOT_CAMERA)
    public boolean displayMirrorUseScreenshotCamera = false;
    @SettingField(VrOptions.MIRROR_OFF_TEXT)
    public boolean showMirrorOffText = true;
    @SettingField(VrOptions.MIRROR_GUI)
    public MirrorGui guiOnMirror = MirrorGui.OFF;
    @SettingField(VrOptions.SHOW_PLAYER_MODEL)
    public boolean shouldRenderSelf = false;
    @SettingField(VrOptions.MAIN_PLAYER_DATA)
    public DataSource mainPlayerDataSource = DataSource.REALTIME;
    @SettingField(VrOptions.PLAYER_MODEL_TYPE)
    public PlayerModelType playerModelType = PlayerModelType.VANILLA;
    @SettingField(VrOptions.SHOW_PLAYER_MODEL_ARMS)
    public ModelArmsMode modelArmsMode = ModelArmsMode.COMPLETE;
    @SettingField(VrOptions.SHOW_PLAYER_HANDS)
    public boolean showPlayerHands = true;
    @SettingField(VrOptions.PLAYER_LIMBS_CONNECTED)
    public boolean playerLimbsConnected = true;
    @SettingField(VrOptions.PLAYER_LIMBS_LIMIT)
    public boolean playerLimbsLimit = false;
    @SettingField(VrOptions.PLAYER_WALK_ANIM)
    public boolean playerWalkAnim = true;
    @SettingField(VrOptions.PLAYER_ARM_ANIM)
    public boolean playerArmAnim = true;
    @SettingField(VrOptions.PLAYER_MODEL_ARMS_SCALE)
    public float playerModelArmsScale = 0.5F;
    @SettingField(VrOptions.PLAYER_MODEL_BODY_SCALE)
    public float playerModelBodyScale = 1.0F;
    @SettingField(VrOptions.PLAYER_MODEL_LEGS_SCALE)
    public float playerModelLegScale = 1.0F;
    @SettingField(VrOptions.APPLY_PLAYER_WORLDSCALE)
    public boolean applyPlayerWorldscale = false;
    @SettingField(VrOptions.MENU_WORLD_SELECTION)
    public MenuWorld menuWorldSelection = MenuWorld.BOTH;
    @SettingField(VrOptions.MENU_WORLD_FALLBACK)
    public boolean menuWorldFallbackPanorama = true;

    // debug render settings
    @SettingField(VrOptions.RENDER_DEBUG_HEAD_HITBOX)
    public boolean renderHeadHitbox = false;
    @SettingField(VrOptions.RENDER_DEBUG_DEVICE_AXES)
    public boolean renderDeviceAxes = false;
    @SettingField(VrOptions.RENDER_DEBUG_PLAYER_AXES)
    public boolean renderVrPlayerAxes = false;
    @SettingField(VrOptions.RENDER_DEBUG_TRACKERS)
    public boolean renderTrackerPositions = false;
    @SettingField(VrOptions.RENDER_DEBUG_GAMEPLAY_TRACKER)
    public boolean renderGameplayTrackers = false;
    @SettingField(VrOptions.GAMEPLAY_TRACKER_TO_RENDER)
    public String gameplayTrackerToRender = "";
    @SettingField(VrOptions.RENDER_DEBUG_ALL_PASSES)
    public boolean renderAllPasses = false;

    // other debug settings
    @SettingField(VrOptions.CONTROLLER_TRANSFORM)
    public ControllerTransform controllerTransform = ControllerTransform.AUTO;

    //

    // Mixed Reality
    @SettingField(VrOptions.MIXED_REALITY_KEY_COLOR)
    public Color mixedRealityKeyColor = new Color(0, 0, 0);
    public float mixedRealityAspectRatio = 16F / 9F;
    @SettingField(VrOptions.MIXED_REALITY_RENDER_HANDS)
    public boolean mixedRealityRenderHands = false;
    @SettingField(VrOptions.MIXED_REALITY_UNITY_LIKE)
    public boolean mixedRealityUnityLike = true;
    @SettingField(VrOptions.MIXED_REALITY_UNDISTORTED)
    public boolean mixedRealityUndistorted = true;
    @SettingField(VrOptions.MIXED_REALITY_ALPHA_MASK)
    public boolean mixedRealityAlphaMask = false;
    @SettingField(VrOptions.MIXED_REALITY_FOV)
    public float mixedRealityFov = 40;
    @SettingField(separate = true)
    public Vector3f vrFixedCampos = new Vector3f(-1.0F, 2.5F, 2.7F);
    @SettingField(config = "vrFixedCamrot", separate = true)
    public Quaternionf vrFixedCamrotQuat = new Quaternionf(-.125f, -.239f, -.041f, .962f);
    @SettingField(separate = true)
    public Vector3f mrMovingCamOffset = new Vector3f(0F, 0F, 0F);
    @SettingField(config = "mrMovingCamOffsetRot", separate = true)
    public Quaternionf mrMovingCamOffsetRotQuat = new Quaternionf();
    @SettingField
    public AngleOrder externalCameraAngleOrder = AngleOrder.XZY;
    @SettingField(VrOptions.HANDHELD_CAMERA_FOV)
    public float handCameraFov = 70;
    @SettingField(VrOptions.HANDHELD_CAMERA_RENDER_SCALE)
    public float handCameraResScale = 1.0f;
    @SettingField(VrOptions.MIXED_REALITY_RENDER_CAMERA_MODEL)
    public boolean mixedRealityRenderCameraModel = true;
    @SettingField(VrOptions.MIXED_REALITY_GUI)
    public MixedRealityGui mixedRealityGui = MixedRealityGui.FIRST;
    //

    // HUD/GUI
    @SettingField(VrOptions.TOUCH_HOTBAR)
    public boolean vrTouchHotbar = true;
    @SettingField(value = VrOptions.HUD_SCALE, config = "headHudScale")
    public float hudScale = 1.0f;
    @SettingField(VrOptions.HUD_DISTANCE)
    public float hudDistance = 1.25f;
    @SettingField
    public float hudPitchOffset = -2f;
    @SettingField
    public float hudYawOffset = 0.0f;
    public boolean floatInventory = true; // false not working yet, have to account for rotation and tilt in MCOpenVR>processGui()
    @SettingField(VrOptions.MENU_ALWAYS_FOLLOW_FACE)
    public boolean menuAlwaysFollowFace;
    @SettingField(VrOptions.HUD_LOCK_TO)
    public HUDLock vrHudLockMode = HUDLock.WRIST;
    @SettingField(VrOptions.HUD_WRIST_OFFSET)
    public float vrHudWristOffset = 1F;
    @SettingField(VrOptions.FORCE_GUI_TO_HUD)
    public boolean forceGuiToHUD = false;
    @SettingField(VrOptions.HUD_OCCLUSION)
    public boolean hudOcclusion = true;
    @SettingField(VrOptions.CROSSHAIR_SCALE)
    public float crosshairScale = 1.0f;
    @SettingField(VrOptions.CROSSHAIR_SCALES_WITH_DISTANCE)
    public boolean crosshairScalesWithDistance = false;
    @SettingField(VrOptions.RENDER_CROSSHAIR_MODE)
    public RenderPointerElement renderInGameCrosshairMode = RenderPointerElement.ALWAYS;
    @SettingField(VrOptions.RENDER_BLOCK_OUTLINE_MODE)
    public RenderPointerElement renderBlockOutlineMode = RenderPointerElement.ALWAYS;
    @SettingField(VrOptions.HUD_OPACITY)
    public float hudOpacity = 1f;
    @SettingField(VrOptions.RENDER_MENU_BACKGROUND)
    public boolean menuBackground = false;
    @SettingField(VrOptions.MENU_CROSSHAIR_SCALE)
    public float menuCrosshairScale = 1f;
    @SettingField(VrOptions.CROSSHAIR_OCCLUSION)
    public boolean useCrosshairOcclusion = true;
    @SettingField(VrOptions.SEATED_HUD_XHAIR)
    public boolean seatedHudAltMode = true;
    @SettingField(VrOptions.AUTO_OPEN_KEYBOARD)
    public AutoOpenKeyboard autoOpenKeyboard = AutoOpenKeyboard.OFF;
    @SettingField(VrOptions.AUTO_CLOSE_KEYBOARD)
    public boolean autoCloseKeyboard = true;
    @SettingField
    public int forceHardwareDetection = 0; // 0 = off, 1 = vive, 2 = oculus
    @SettingField(VrOptions.RADIAL_MODE_HOLD)
    public boolean radialModeHold = true;
    @SettingField(VrOptions.RADIAL_REPEAT)
    public boolean radialRepeat = true;
    @SettingField(VrOptions.RADIAL_SHOW_ITEMS)
    public boolean radialShowItems = true;
    @SettingField(VrOptions.RADIAL_NUMBER)
    public int vrRadialButtons = 8;
    @SettingField(VrOptions.PHYSICAL_KEYBOARD)
    public boolean physicalKeyboard = true;
    @SettingField(VrOptions.PHYSICAL_KEYBOARD_SCALE)
    public float physicalKeyboardScale = 1.0f;
    @SettingField(VrOptions.PHYSICAL_KEYBOARD_THEME)
    public KeyboardTheme physicalKeyboardTheme = KeyboardTheme.DEFAULT;
    @SettingField(VrOptions.KEYBOARD_PRESS_BINDS)
    public boolean keyboardPressBinds = false;
    @SettingField(VrOptions.KEYBOARD_SHOW_LAYOUT_SELECT)
    public boolean keyboardShowLayoutSelect = true;
    @SettingField(VrOptions.ALLOW_ADVANCED_BINDINGS)
    public boolean allowAdvancedBindings = false;
    @SettingField(VrOptions.CHAT_NOTIFICATIONS)
    public ChatNotifications chatNotifications = ChatNotifications.NONE; // 0 = off, 1 = haptic, 2 = sound, 3 = both
    @SettingField(VrOptions.CHAT_NOTIFICATION_SOUND)
    public String chatNotificationSound = "block.note_block.bell";
    @SettingField(VrOptions.GUI_APPEAR_OVER_BLOCK)
    public boolean guiAppearOverBlock = true;
    @SettingField(VrOptions.SHADER_GUI_RENDER)
    public ShaderGUIRender shaderGUIRender = ShaderGUIRender.AFTER_SHADER;
    @SettingField(VrOptions.SHADER_SHADOW_MODEL_LIMB_SCALE)
    public boolean shaderFullSizeShadowLimbs = true;
    @SettingField(VrOptions.SHADER_SLOW)
    public boolean disableShaderOptimization = false;
    @SettingField(VrOptions.SHADER_PATCHING)
    public boolean shaderPatching = true;
    @SettingField(VrOptions.DOUBLE_GUI_RESOLUTION)
    public boolean doubleGUIResolution = false;
    @SettingField(VrOptions.GUI_SCALE)
    public int guiScale = 0;
    @SettingField(VrOptions.HUD_MAX_GUI_SCALE)
    public boolean hudMaxScale = false;
    @SettingField(VrOptions.GUI_MIPMAPS)
    public boolean guiMipmaps;
    @SettingField(VrOptions.GUI_ANISOTROPIC_FILTERING)
    public boolean guiAnisotropicFiltering = true;
    @SettingField(VrOptions.SHOW_UPDATES)
    public boolean alwaysShowUpdates = true;
    @SettingField
    public String lastUpdate = "";
    @SettingField(VrOptions.UPDATE_TYPE)
    public UpdateType updateType = UpdateType.RELEASE;
    @SettingField(VrOptions.SHOW_PLUGIN)
    public ChatServerMessage showServerPluginMessage = ChatServerMessage.SERVER_ONLY;
    @SettingField(VrOptions.SHOW_PLUGIN_MISSING)
    public boolean showServerPluginMissingMessageAlways = true;
    @SettingField(VrOptions.SHOW_SERVER_VR_CHANGES)
    public ChatServerMessage showServerVrChangesMessage = ChatServerMessage.SERVER_ONLY;
    @SettingField(VrOptions.CHAT_MESSAGE_STENCIL)
    public boolean showChatMessageStencil = true;
    @SettingField(value = VrOptions.VR_ENABLED, config = "vrEnabled")
    public boolean vrEnabled = false;
    @SettingField(VrOptions.VR_CLOSE_WITH_RUNTIME)
    public boolean closeWithRuntime = true;
    @SettingField(VrOptions.VR_REMEMBER_ENABLED)
    public boolean rememberVr = true;
    @SettingField(VrOptions.VR_HOTSWITCH)
    public boolean vrHotswitchingEnabled = true;
    @SettingField(VrOptions.VR_TOGGLE_BUTTON_VISIBLE)
    public boolean vrToggleButtonEnabled = true;
    @SettingField(VrOptions.VR_SETTINGS_BUTTON_VISIBLE)
    public boolean vrSettingsButtonEnabled = true;
    @SettingField(VrOptions.VR_SETTINGS_BUTTON_POSITION)
    public boolean vrSettingsButtonPositionLeft = true;
    @SettingField(VrOptions.COMMANDS_BUTTON_ICON)
    public boolean commandsButtonIcon = true;
    @SettingField(VrOptions.MODIFY_PAUSE_MENU)
    public boolean modifyPauseMenu = true;
    @SettingField(VrOptions.FULL_RELOAD_ON_INIT)
    public boolean fullReloadOnInit = false;
    @SettingField(VrOptions.SEARCH_TYPE)
    public boolean useFuzzySearch = true;
    @SettingField
    public boolean disableGarbageCollectorMessage = false;
    @SettingField
    public boolean selfButtSparklesInFirstPerson = false;
    @SettingField
    public boolean blockIntelWindows = true;

    // debug settings
    @SettingField
    // when set attaches the 3rd person camera tracker to the right controller
    public boolean debugCameraTracker;

    // required vulkan stuff for vr, requested by the runtime
    @SettingField
    public String requiredVulkanInstanceExtensions = "";

    @SettingField
    public String requiredVulkanDeviceExtensions = "";

    @SettingField
    public String requiredVulkanMinAPIVersion = "";

    @SettingField
    public String requiredVulkanDeviceUUID = "";

    /**
     * This isn't actually used, it's only a dummy field to save the value from vanilla Options.
     */
    @SettingField(VrOptions.HUD_HIDE)
    @Deprecated
    public boolean hideGUI;
    /**
     * This isn't actually used, it's only a dummy field to set the value in vanilla Options.
     */
    @SettingField(VrOptions.MONO_FOV)
    @Deprecated
    public float monoFOV;
    //

    public ServerOverrides overrides = new ServerOverrides();

    private final Map<VrOptions, ConfigEntry> fieldEnumMap = new EnumMap<>(VrOptions.class);
    private final Map<String, ConfigEntry> fieldConfigMap = new HashMap<>();

    // This map is only here to preserve old settings, not intended for general use
    private Map<String, String> preservedSettingMap;

    private final File vrCfgFile;

    // holds the default settings during runtime
    private final Map<String, String> defaultsMap = new HashMap<>();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    public VRSettings() {
        this.vrCfgFile = Xloader.INSTANCE.getConfigPath("vivecraft-client-config.json").toFile();

        // Need to do this in the instance because array sizes aren't known until instantiation
        initializeFieldInfo();

        // Assumes GameSettings (and hence optifine's settings) have been read first
        INSTANCE = this;

        // Store our class defaults to a member variable for later use
        storeDefaults();

        // Load settings from the file
        this.loadOptions();

        // reset fbt if general trackers were used last time
        if (this.unlabeledTrackersUsed) {
            this.unlabeledTrackersUsed = false;
            this.fbtCalibrated = false;
            this.fbtExtendedCalibrated = false;
        }

        // load external camera config
        VRHotkeys.loadExternalCameraConfig(this);
    }

    /**
     * checks which settings are defined with the {@link SettingField} annotation
     */
    private void initializeFieldInfo() {
        try {
            for (Field field : VRSettings.class.getFields()) {
                SettingField ann = field.getAnnotation(SettingField.class);
                if (ann != null) {

                    String config = ann.config().isEmpty() ? field.getName() : ann.config();

                    ConfigEntry configEntry = new ConfigEntry(field, ann.value(), config, ann.separate(),
                        ann.fixedSize());
                    if (ann.value() != VrOptions.DUMMY) {
                        if (this.fieldEnumMap.containsKey(ann.value())) {
                            throw new RuntimeException("duplicate enum in setting field: " + field.getName());
                        }
                        this.fieldEnumMap.put(ann.value(), configEntry);
                        // validate the option type
                        if ((field.getType() == Boolean.TYPE) != (ann.value().getType() == OptionType.BOOLEAN)) {
                            throw new RuntimeException(
                                "wrong setting type for " + ann.value().name() + ": expected " + ann.value().getType() +
                                    " actual type: " + field.getType());
                        }
                    }

                    if (ann.separate() && field.getType().isArray()) {
                        int len = Array.getLength(field.get(this));
                        IntStream.range(0, len).forEach(i -> this.fieldConfigMap.put(config + "_" + i, configEntry));
                    } else if (ann.separate() && Quaternionf.class.isAssignableFrom(field.getType())) {
                        Stream.of('W', 'X', 'Y', 'Z')
                            .forEach(suffix -> this.fieldConfigMap.put(config + suffix, configEntry));
                    } else if (ann.separate() && Vector3f.class.isAssignableFrom(field.getType())) {
                        Stream.of('X', 'Y', 'Z')
                            .forEach(suffix -> this.fieldConfigMap.put(config + suffix, configEntry));
                    } else {
                        this.fieldConfigMap.put(config, configEntry);
                    }
                }
            }
        } catch (ReflectiveOperationException ex) {
            throw new RuntimeException(ex);
        }
    }

    /**
     * parses {@code value} into an Object of type {@code type}
     *
     * @param name         name of the stored setting, used to correctly parse multi component settings
     * @param value        value as a String to parse
     * @param currentValue for multi component settings this holds the object to update
     * @param option       option for custom handling
     * @param type         target type of the setting
     * @param separate     if multi component types are stored in individual strings, or a comma separated string
     * @return parsed setting
     * @throws ReflectiveOperationException if an error happens parsing the value of an Enum type option
     */
    private Object loadOption(
        String name, String value, Object currentValue, VrOptions option, Class<?> type,
        boolean separate) throws ReflectiveOperationException
    {
        // First try to convert the option from a legacy value
        Object obj = option.convertOption(value);
        // If that got nothing, try the custom handler
        if (obj == null) {
            obj = option.loadOption(value);
        }
        if (obj != null) {
            return obj;
        }

        // Generic handlers
        if (type == String.class) {
            return value;
        } else if (type == Boolean.TYPE) {
            return value.equals("true");
        } else if (type == Integer.TYPE) {
            return Integer.parseInt(value);
        } else if (type == Long.TYPE) {
            return Long.parseLong(value);
        } else if (type == Float.TYPE) {
            return Float.parseFloat(value);
        } else if (type == Double.TYPE) {
            return Double.parseDouble(value);
        } else if (type.isEnum()) {
            Method m = type.getMethod("valueOf", String.class);
            return m.invoke(null, value);
        } else if (Quaternionf.class.isAssignableFrom(type)) {
            Quaternionf quat = new Quaternionf((Quaternionf) currentValue);
            if (separate) {
                float f = Float.parseFloat(value);
                switch (name.charAt(name.length() - 1)) {
                    case 'W' -> quat.w = f;
                    case 'X' -> quat.x = -f;
                    case 'Y' -> quat.y = -f;
                    case 'Z' -> quat.z = -f;
                }
            } else {
                String[] split = value.split(",");
                quat.w = Float.parseFloat(split[0]);
                quat.x = Float.parseFloat(split[1]);
                quat.y = Float.parseFloat(split[2]);
                quat.z = Float.parseFloat(split[3]);
            }
            return quat;
        } else if (Vector3f.class.isAssignableFrom(type)) {
            Vector3f vec = new Vector3f((Vector3f) currentValue);
            if (separate) {
                float f = Float.parseFloat(value);
                switch (name.charAt(name.length() - 1)) {
                    case 'X' -> vec.x = f;
                    case 'Y' -> vec.y = f;
                    case 'Z' -> vec.z = f;
                }
            } else {
                String[] split = value.split(",");
                vec.x = Float.parseFloat(split[0]);
                vec.y = Float.parseFloat(split[1]);
                vec.z = Float.parseFloat(split[2]);
            }
            return vec;
        }

        // If we get here, the value wasn't interpreted
        LOGGER.warn("Vivecraft: Don't know how to load VR option {} with type {}", name, type.getSimpleName());
        return null;
    }

    /**
     * saves the value of {@code obj} to a string
     *
     * @param name     name of the setting to store, is used to identify the component when {@code separate}is true
     * @param obj      settings value to store
     * @param option   option to check for a custom storage string
     * @param type     type of {@code obj}
     * @param separate if multi component settings should be separated by component or one comma separated string
     * @return String to save the value as
     */
    private String saveOption(String name, Object obj, VrOptions option, Class<?> type, boolean separate) {
        // Try the custom handler first
        String value = option.saveOption(obj);
        if (value != null) {
            return value;
        }

        // Generic handlers
        if (type == String.class) {
            return (String) obj;
        } else if (type == Boolean.TYPE || type == Integer.TYPE || type == Long.TYPE || type == Float.TYPE ||
            type == Double.TYPE)
        {
            return obj.toString();
        } else if (type.isEnum()) {
            return ((Enum<?>) obj).name();
        } else if (Quaternionf.class.isAssignableFrom(type)) {
            Quaternionf quat = (Quaternionf) obj;
            if (separate) {
                return Float.toString(switch (name.charAt(name.length() - 1)) {
                    case 'W' -> quat.w;
                    case 'X' -> -quat.x;
                    case 'Y' -> -quat.y;
                    case 'Z' -> -quat.z;
                    default -> 0; // shouldn't happen
                });
            } else {
                return quat.w + "," + quat.x + "," + quat.y + "," + quat.z;
            }
        } else if (Vector3f.class.isAssignableFrom(type)) {
            Vector3f vec = (Vector3f) obj;
            if (separate) {
                return Float.toString(switch (name.charAt(name.length() - 1)) {
                    case 'X' -> vec.x;
                    case 'Y' -> vec.y;
                    case 'Z' -> vec.z;
                    default -> 0; // shouldn't happen
                });
            } else {
                return vec.x + "," + vec.y + "," + vec.z;
            }
        }

        // If we get here, the object wasn't interpreted
        LOGGER.warn("Vivecraft: Don't know how to save VR option {} with type {}", name, type.getSimpleName());
        return null;
    }

    /**
     * loads the default value of the setting with the given {@code name}
     *
     * @param name        name of the setting to load
     * @param value       value to load/parse, if null it gets retrieved from the {@code settingsMap}
     * @param option      option to check for a custom default value
     * @param type        object type of the setting
     * @param separate    if multi component types are stored in individual strings, or a comma separated string
     * @param settingsMap map of settings to get the default from
     * @return default value of the setting with the given {@code name}
     * @throws ReflectiveOperationException if an error happens reading the default of an Enum type option
     */
    private Object loadDefault(
        String name, String value, VrOptions option, Class<?> type, boolean separate,
        Map<String, String> settingsMap) throws ReflectiveOperationException
    {
        if (value == null) {
            value = settingsMap.get(name);
        }

        // Try the custom handler first
        Object obj = option.loadOption(value);
        if (obj != null) {
            return obj;
        }

        // Generic handlers
        if (type == String.class) {
            return value;
        } else if (type == Boolean.TYPE) {
            return value.equals("true");
        } else if (type == Integer.TYPE) {
            return Integer.parseInt(value);
        } else if (type == Long.TYPE) {
            return Long.parseLong(value);
        } else if (type == Float.TYPE) {
            return Float.parseFloat(value);
        } else if (type == Double.TYPE) {
            return Double.parseDouble(value);
        } else if (type.isEnum()) {
            Method m = type.getMethod("valueOf", String.class);
            return m.invoke(null, value);
        } else if (Quaternionf.class.isAssignableFrom(type)) {
            Quaternionf quat = new Quaternionf();
            if (separate) {
                Stream.of('W', 'X', 'Y', 'Z').forEach(suffix -> {
                    String str = settingsMap.get(name + suffix);
                    float f = Float.parseFloat(str);
                    switch (suffix) {
                        case 'W' -> quat.w = f;
                        case 'X' -> quat.x = -f;
                        case 'Y' -> quat.y = -f;
                        case 'Z' -> quat.z = -f;
                    }
                });
            } else {
                String[] split = value.split(",");
                quat.w = Float.parseFloat(split[0]);
                quat.x = Float.parseFloat(split[1]);
                quat.y = Float.parseFloat(split[2]);
                quat.z = Float.parseFloat(split[3]);
            }
            return quat;
        } else if (Vector3f.class.isAssignableFrom(type)) {
            Vector3f vec = new Vector3f();
            if (separate) {
                Stream.of('X', 'Y', 'Z').forEach(suffix -> {
                    String str = settingsMap.get(name + suffix);
                    float f = Float.parseFloat(str);
                    switch (suffix) {
                        case 'X' -> vec.x = f;
                        case 'Y' -> vec.y = f;
                        case 'Z' -> vec.z = f;
                    }
                });
            } else {
                String[] split = value.split(",");
                vec.x = Float.parseFloat(split[0]);
                vec.y = Float.parseFloat(split[1]);
                vec.z = Float.parseFloat(split[2]);
            }
            return vec;
        }

        // If we get here, the value wasn't interpreted
        LOGGER.warn("Vivecraft: Don't know how to load default VR option {} with type {}", name, type.getSimpleName());
        return null;
    }

    /**
     * resets the given setting to its default value
     *
     * @param option setting to reset
     */
    public void loadDefault(VrOptions option) {
        try {
            var mapping = this.fieldEnumMap.get(option);
            if (mapping == null) {
                return;
            }
            Field field = mapping.field;
            Class<?> type = field.getType();
            String name = mapping.configName;

            if (type.isArray()) {
                Object arr = field.get(this);
                int len = Array.getLength(arr);
                if (mapping.separate) {
                    for (int i = 0; i < len; i++) {
                        Object obj = Objects.requireNonNull(
                            loadDefault(name + "_" + i, null, option, type.getComponentType(), false,
                                this.defaultsMap));
                        Array.set(arr, i, obj);
                    }
                } else {
                    String str = this.defaultsMap.get(name);
                    String[] split = str.split(";", -1); // Avoid conflicting with other comma-delimited types
                    for (int i = 0; i < len; i++) {
                        Object obj = Objects.requireNonNull(
                            loadDefault(name, split[i], option, type.getComponentType(), false, this.defaultsMap));
                        Array.set(arr, i, obj);
                    }
                }
            } else {
                Object obj = Objects.requireNonNull(
                    loadDefault(name, null, option, type, mapping.separate, this.defaultsMap));
                field.set(this, obj);
            }
            option.onOptionChange();
        } catch (Exception exception) {
            LOGGER.warn("Vivecraft: Failed to load default VR option: {}", option, exception);
        }
    }

    /**
     * checks if the given setting has its default value
     *
     * @return if the setting is on the default value
     */
    public boolean isDefault(VrOptions option) {
        try {
            var mapping = this.fieldEnumMap.get(option);
            if (mapping == null) {
                return true;
            }
            Field field = mapping.field;
            Class<?> type = field.getType();
            String name = mapping.configName;

            if (type.isArray()) {
                Object arr = field.get(this);
                int len = Array.getLength(arr);
                boolean equal = true;
                if (mapping.separate) {
                    for (int i = 0; i < len; i++) {
                        Object obj = Objects.requireNonNull(
                            loadDefault(name + "_" + i, null, option, type.getComponentType(), false,
                                this.defaultsMap));
                        equal &= Objects.equals(Array.get(arr, i), obj);
                    }
                } else {
                    String str = this.defaultsMap.get(name);
                    String[] split = str.split(";", -1); // Avoid conflicting with other comma-delimited types
                    for (int i = 0; i < len; i++) {
                        Object obj = Objects.requireNonNull(
                            loadDefault(name, split[i], option, type.getComponentType(), false, this.defaultsMap));
                        equal &= Objects.equals(Array.get(arr, i), obj);
                    }
                }
                return equal;
            } else {
                Object obj = Objects.requireNonNull(
                    loadDefault(name, null, option, type, mapping.separate, this.defaultsMap));
                return Objects.equals(field.get(this), obj);
            }
        } catch (Exception exception) {
            LOGGER.warn("Vivecraft: Failed to get default VR option: {}", option, exception);
        }
        return true;
    }

    /**
     * @return if the setting has a value
     */
    public boolean hasValue(VrOptions option) {
        return this.fieldEnumMap.containsKey(option);
    }

    /**
     * reads the config json and stores its contents in a map
     *
     * @return map containing stored contents
     */
    private Map<String, String> loadSettingsFile() {
        Map<String, String> data = new HashMap<>();
        try {
            File legacyFile = null;
            boolean fileExists = true;
            if (!this.vrCfgFile.exists()) {
                this.vrCfgFile.createNewFile();
                // check if there is a legacy file
                legacyFile = new File(Minecraft.getInstance().gameDirectory, "optionsviveprofiles.txt");
                if (legacyFile.exists()) {
                    VRSettings.LOGGER.info("Vivecraft: Legacy Vivecraft settings File found, converting.");
                } else {
                    fileExists = false;
                    legacyFile = null;
                }
            }

            JsonObject currentConfig = new JsonObject();

            if (fileExists) {
                InputStreamReader inputstreamreader = new InputStreamReader(
                    new FileInputStream(legacyFile == null ? this.vrCfgFile : legacyFile), StandardCharsets.UTF_8);

                try {
                    currentConfig = JsonParser.parseReader(inputstreamreader).getAsJsonObject();
                } catch (Exception exception) {
                    VRSettings.LOGGER.error("Vivecraft: Error reading settings file:", exception);
                }

                inputstreamreader.close();
            }

            // check for legacy settings
            if (legacyFile != null && currentConfig.has("Profiles")) {
                currentConfig = currentConfig
                    .getAsJsonObject("Profiles")
                    .getAsJsonObject("Default")
                    .getAsJsonObject("Vr");
            }

            for (String key : currentConfig.keySet()) {
                data.put(key, currentConfig.get(key).getAsString());
            }
        } catch (Exception exception) {
            VRSettings.LOGGER.error("Vivecraft: FAILED to read Vivecraft settings:", exception);
        }
        return data;
    }

    /**
     * loads the settings from the config file
     */
    public void loadOptions() {
        Map<String, String> settings = loadSettingsFile();

        for (Map.Entry<String, String> entry : settings.entrySet()) {
            String name = entry.getKey();
            String value = entry.getValue() != null ? entry.getValue() : "";
            try {
                var mapping = this.fieldConfigMap.get(name);

                if (mapping == null) continue;

                Field field = mapping.field;
                Class<?> type = field.getType();
                Object currentValue = field.get(this);

                if (type.isArray()) {
                    if (mapping.separate) {
                        int index = Integer.parseInt(name.substring(name.lastIndexOf('_') + 1));

                        Object obj = Objects.requireNonNull(
                            loadOption(name.substring(0, name.lastIndexOf('_')), value, Array.get(currentValue, index),
                                mapping.vrOption, type.getComponentType(), false));
                        Array.set(currentValue, index, obj);
                    } else {
                        int len = Array.getLength(currentValue);
                        String[] split = value.split(";", -1); // Avoid conflicting with other comma-delimited types
                        if (split.length != len && !mapping.fixedSize) {
                            Object newValue = Array.newInstance(type.getComponentType(), split.length);
                            System.arraycopy(currentValue, 0, newValue, 0, Math.min(len, split.length));
                            field.set(this, newValue);
                            currentValue = newValue;
                            len = split.length;
                        }
                        for (int i = 0; i < len; i++) {
                            Object obj = Objects.requireNonNull(
                                loadOption(name, split[i], Array.get(currentValue, i), mapping.vrOption,
                                    type.getComponentType(), false));
                            Array.set(currentValue, i, obj);
                        }
                    }
                } else {
                    Object obj = Objects.requireNonNull(
                        loadOption(name, value, currentValue, mapping.vrOption, type, mapping.separate));
                    field.set(this, obj);
                }
            } catch (Exception exception) {
                LOGGER.warn("Vivecraft: Skipping bad VR option: {}:{}", name, value, exception);
            }
        }

        this.preservedSettingMap = settings;
    }

    /**
     * saves the current settings to disk
     */
    public synchronized void saveOptions() {
        Map<String, String> data = new HashMap<>();
        saveOptions(data);

        JsonObject jsonStorage = new JsonObject();
        data.forEach((key, value) -> jsonStorage.add(key, new JsonPrimitive(value)));
        try {
            OutputStreamWriter writer = new OutputStreamWriter(new FileOutputStream(this.vrCfgFile),
                StandardCharsets.UTF_8);
            writer.write(GSON.toJson(jsonStorage));
            writer.flush();
            writer.close();
        } catch (IOException ioException) {
            LOGGER.error("Vivecraft: Failed to save VR options to disk:", ioException);
        }
    }

    /**
     * stores the current settings in the {@code defaultsMap}
     */
    private synchronized void storeDefaults() {
        saveOptions(this.defaultsMap);
    }

    /**
     * writes the current settings to the given map
     */
    private void saveOptions(Map<String, String> data) {
        try {

            if (this.preservedSettingMap != null) {
                data.putAll(this.preservedSettingMap);
            }

            for (var entry : this.fieldConfigMap.entrySet()) {
                String name = entry.getKey();
                var mapping = entry.getValue();
                Field field = mapping.field;
                Class<?> type = field.getType();
                Object obj = field.get(this);

                try {
                    if (type.isArray()) {
                        if (mapping.separate) {
                            int index = Integer.parseInt(name.substring(name.lastIndexOf('_') + 1));
                            String value = Objects.requireNonNull(
                                saveOption(name.substring(0, name.lastIndexOf('_')), Array.get(obj, index),
                                    mapping.vrOption, type.getComponentType(), mapping.separate));
                            data.put(name, value);
                        } else {
                            StringJoiner joiner = new StringJoiner(";");
                            int len = Array.getLength(obj);
                            for (int i = 0; i < len; i++) {
                                String value = Objects.requireNonNull(
                                    saveOption(name, Array.get(obj, i), mapping.vrOption, type.getComponentType(),
                                        mapping.separate));
                                joiner.add(value);
                            }
                            data.put(name, joiner.toString());
                        }
                    } else {
                        String value = Objects.requireNonNull(
                            saveOption(name, obj, mapping.vrOption, type, mapping.separate));
                        data.put(name, value);
                    }
                } catch (Exception exception) {
                    LOGGER.error("Vivecraft: Failed to save VR option: {}", name, exception);
                }
            }
        } catch (Exception exception) {
            LOGGER.error("Vivecraft: Failed to save VR options:", exception);
        }
    }

    /**
     * convenience method to get the display string with option name
     */
    public String getButtonDisplayString(VrOptions vrOption) {
        return getButtonDisplayString(vrOption, false);
    }

    /**
     * constructs the display string, of label and value. optionally only the value
     *
     * @param vrOption  option to get the string for
     * @param valueOnly of only the value should be in the string
     * @return string containing name and value of the option
     */
    public String getButtonDisplayString(VrOptions vrOption, boolean valueOnly) {
        String name = I18n.get("vivecraft.options." + vrOption.name());

        String label = valueOnly ? "" : name + ": ";

        try {
            var mapping = this.fieldEnumMap.get(vrOption);
            if (mapping == null) {
                return name;
            }

            Field field = mapping.field;
            Class<?> type = field.getType();

            Object obj = field.get(this);
            if (this.overrides.hasSetting(vrOption)) {
                obj = this.overrides.getSetting(vrOption).getValue();
            }

            String str = vrOption.getDisplayString(label, obj);
            if (str != null) {
                return str;
            } else if (type == Boolean.TYPE) {
                var langKeys = vrOption.getBooleanLangKeys();
                return (boolean) obj ? label + I18n.get(langKeys.getLeft()) : label + I18n.get(langKeys.getRight());
            } else if (type == Float.TYPE || type == Double.TYPE) {
                if (vrOption.getDecimalPlaces() < 0) {
                    return label + Math.round(((Number) obj).floatValue() * 100) + "%";
                } else {
                    return label + String.format("%." + vrOption.getDecimalPlaces() + "f", ((Number) obj).floatValue());
                }
            } else if (OptionEnum.class.isAssignableFrom(type)) {
                return label + I18n.get(((OptionEnum<?>) obj).getLangKey());
            } else {
                return label + obj.toString();
            }
        } catch (Exception exception) {
            LOGGER.error("Vivecraft: Failed to get VR option display string: {}", vrOption, exception);
        }

        return name;
    }

    /**
     * gets the float value of the option, with server overrides accounted for
     *
     * @param vrOption option to get
     * @return value of the option, or 0 if unknown
     */
    public float getOptionFloatValue(VrOptions vrOption) {
        try {
            var mapping = this.fieldEnumMap.get(vrOption);
            if (mapping == null) {
                return 0.0F;
            }

            Field field = mapping.field;

            float value = ((Number) field.get(this)).floatValue();
            if (this.overrides.hasSetting(vrOption)) {
                value = this.overrides.getSetting(vrOption).getFloat();
            }

            return Objects.requireNonNullElse(vrOption.getOptionFloatValue(value), value);
        } catch (Exception exception) {
            LOGGER.error("Vivecraft: Failed to get VR option float value: {}", vrOption, exception);
        }

        return 0.0F;
    }

    /**
     * For non-float options. Toggles the option on/off, or cycles through the list i.e. render distances.
     *
     * @param vrOption option to set
     */
    public void setOptionValue(VrOptions vrOption) {
        setOptionValue(vrOption, null);
    }

    /**
     * For non-float options. Sets the option to the given value, or advances it if no value is provided
     *
     * @param vrOption option to toggle
     * @param newValue value to set
     */
    public void setOptionValue(VrOptions vrOption, @Nullable Object newValue) {
        try {
            var mapping = this.fieldEnumMap.get(vrOption);
            if (mapping != null) {
                Field field = mapping.field;
                Class<?> type = field.getType();

                if (newValue != null && !type.isAssignableFrom(newValue.getClass())) {
                    throw new RuntimeException(
                        "Vivecraft: tried to set incorrect type to vr option: got: " + newValue.getClass() +
                            ", but expected: " + field.getType());
                }

                Object obj = newValue;
                if (obj == null) {
                    obj = vrOption.setOptionValue(field.get(this));
                }
                if (obj != null) {
                    field.set(this, obj);
                } else if (type == Boolean.TYPE) {
                    field.set(this, !(boolean) field.get(this));
                } else if (OptionEnum.class.isAssignableFrom(type)) {
                    field.set(this, ((OptionEnum<?>) field.get(this)).getNext());
                } else {
                    LOGGER.warn("Vivecraft: Don't know how to set VR option {} with type {}", mapping.configName,
                        type.getSimpleName());
                    return;
                }
            }
            // always call option change even nothing was done
            vrOption.onOptionChange();
            this.saveOptions();
        } catch (Exception exception) {
            LOGGER.error("Vivecraft: Failed to set VR option: {}", vrOption, exception);
        }
    }

    /**
     * For float options, accounts for server override limits when setting the value
     *
     * @param vrOption option to set
     * @param newValue new value that wants to be set
     */
    public void setOptionFloatValue(VrOptions vrOption, float newValue) {
        try {
            var mapping = this.fieldEnumMap.get(vrOption);
            if (mapping == null) return;

            Field field = mapping.field;
            Class<?> type = field.getType();

            float actualValue = Objects.requireNonNullElse(vrOption.setOptionFloatValue(newValue), newValue);
            if (this.overrides.hasSetting(vrOption)) {
                actualValue = Math.clamp(actualValue, this.overrides.getSetting(vrOption).getValueMin(),
                    this.overrides.getSetting(vrOption).getValueMax());
            }

            if (type == Integer.TYPE) {
                field.set(this, (int) actualValue);
            } else if (type == Long.TYPE) {
                field.set(this, (long) actualValue);
            } else {
                field.set(this, actualValue);
            }

            vrOption.onOptionChange();
            this.saveOptions();
        } catch (Exception exception) {
            LOGGER.error("Vivecraft: Failed to set VR option float value: {}", vrOption, exception);
        }
    }

    /**
     * selects the right FreeMove mode (flying/regular)
     *
     * @param flySwimming if the player is swimming/fall flying
     * @return the active FreeMove mode
     */
    public FreeMove getVrFreeMoveMode(boolean flySwimming) {
        return flySwimming && this.vrFreeMoveFlyMode != FreeMove.AUTO ? this.vrFreeMoveFlyMode : this.vrFreeMoveMode;
    }

    /**
     * returns the currently active keyboard layout
     *
     * @return the active keyboard layout
     */
    public KeyboardLayout getKeyboardLayout() {
        if (this.keyboardLayoutOrder.length == 0 || this.currentKeyboardLayout >= this.keyboardLayoutOrder.length) {
            return this.keyboardLayouts.get("en_us");
        }
        return this.keyboardLayouts.get(this.keyboardLayoutOrder[this.currentKeyboardLayout]);
    }

    /**
     * switches to the next keyboard layout
     */
    public void nextKeyboardLayout() {
        this.currentKeyboardLayout++;
        this.currentKeyboardLayout = this.currentKeyboardLayout % this.keyboardLayoutOrder.length;
        KeyboardHandler.reinitKeyboard();
    }

    record ConfigEntry(Field field, VrOptions vrOption, String configName, boolean separate, boolean fixedSize) {}

    public enum VrOptions {
        DUMMY(OptionType.BOOLEAN), // Dummy
        VR_PLUGIN { // vr plugin to use

            @Override
            public boolean isChangeable() {
                return !VRState.VR_INITIALIZED;
            }
        },
        VR_ENABLED(OptionType.BOOLEAN) { // vr or nonvr

            @Override
            void onOptionChange() {
                VRState.VR_ENABLED = ClientDataHolderVR.getInstance().vrSettings.vrEnabled;
            }
        },
        VR_CLOSE_WITH_RUNTIME(OptionType.BOOLEAN), // closes the game when getting the quit/close event
        VR_REMEMBER_ENABLED(OptionType.BOOLEAN), // restore vr state on startup
        HUD_SCALE(0.35f, 2.5f, 0.01f, -1), // Head HUD Size
        HUD_DISTANCE(0.25f, 5.0f, 0.01f, 2) { // Head HUD Distance

            @Override
            String getDisplayString(String prefix, Object value) {
                return prefix + String.format("%.2f", (float) value) + "m";
            }
        },
        HUD_LOCK_TO { // HUD Orientation Lock

            @Override
            Object convertOption(String value) {
                // TODO: remove conversion in the future
                try {
                    int ord = Integer.parseInt(value);
                    return HUDLock.values()[3 - ord];
                } catch (NumberFormatException ex) {
                    return null;
                }
            }
        },
        FORCE_GUI_TO_HUD(OptionType.BOOLEAN) { // puts any screen to the HUD Lock position, instead of fixed in the room

            @Override
            void onOptionChange() {
                GuiHandler.GUI_SCALE = 1F;
                GuiHandler.onScreenChanged(null, Minecraft.getInstance().gui.screen(), false);
            }
        },
        HUD_WRIST_OFFSET(0.0f, 4.0f, 0.25f, -1), // HUD Offset to the arm
        HUD_OPACITY(0.15f, 1.0f, 0.05f, -1) { // HUD Opacity

            @Override
            String getDisplayString(String prefix, Object value) {
                if ((float) value > 0.99) {
                    return prefix + I18n.get("vivecraft.options.opaque");
                }
                return null;
            }
        },
        HUD_HIDE(OptionType.BOOLEAN) { // Hide HUD (F1)

            @Override
            Object loadOption(String value) {
                boolean hidden = value.equals("true");
                // is null during first init
                if (Minecraft.getInstance().gui != null) {
                    if (hidden != Minecraft.getInstance().gui.hud.isHidden()) {
                        Minecraft.getInstance().gui.hud.toggle();
                    }
                }
                return hidden;
            }

            @Override
            String saveOption(Object value) {
                return Boolean.toString(isHiddenWithFallback((boolean) value));
            }

            @Override
            String getDisplayString(String prefix, Object value) {
                return isHiddenWithFallback((boolean) value) ? prefix + LangHelper.getYes() :
                    prefix + LangHelper.getNo();
            }

            @Override
            Object setOptionValue(Object value) {
                if (Minecraft.getInstance().gui != null) {
                    Minecraft.getInstance().gui.hud.toggle();
                }
                return isHiddenWithFallback((boolean) value);
            }

            private boolean isHiddenWithFallback(boolean fallback) {
                return Minecraft.getInstance().gui != null ? Minecraft.getInstance().gui.hud.isHidden() : fallback;
            }
        },
        RENDER_MENU_BACKGROUND(OptionType.BOOLEAN), // HUD/GUI Background
        HUD_OCCLUSION(OptionType.BOOLEAN), // HUD Occlusion
        MENU_ALWAYS_FOLLOW_FACE("vivecraft.options.always",
            "vivecraft.options.seated") { // Main Menu Follow

            @Override
            void onOptionChange() {
                // update screen pos
                GuiHandler.onScreenChanged(Minecraft.getInstance().gui.screen(), Minecraft.getInstance().gui.screen(),
                    false);
            }
        },
        CROSSHAIR_OCCLUSION(OptionType.BOOLEAN), // Crosshair Occlusion
        CROSSHAIR_SCALE(0.25f, 1.0f, 0.01f, -1), // Crosshair Size
        MENU_CROSSHAIR_SCALE(0.25f, 2.5f, 0.05f, -1), // Menu Crosshair Size
        RENDER_CROSSHAIR_MODE { // Show Crosshair

            @Override
            Object convertOption(String value) {
                // TODO: remove conversion in the future
                try {
                    int ord = Integer.parseInt(value);
                    return RenderPointerElement.values()[ord];
                } catch (NumberFormatException ex) {
                    return null;
                }
            }
        },
        CHAT_NOTIFICATIONS { // Chat Notifications

            @Override
            Object convertOption(String value) {
                // TODO: remove conversion in the future
                try {
                    int ord = Integer.parseInt(value);
                    return ChatNotifications.values()[ord];
                } catch (NumberFormatException ex) { // new method
                    return null;
                }
            }
        },
        CHAT_NOTIFICATION_SOUND { // Notification Sound

            @Override
            String getDisplayString(String prefix, Object value) {
                try {
                    SoundEvent se = BuiltInRegistries.SOUND_EVENT.get(Identifier.parse((String) value)).get()
                        .value();
                    return prefix + ClientUtils.getNameFromSoundEvent(se.location()).getString();
                } catch (Exception e) {
                    return prefix + "unknown sound: " + value;
                }
            }

            @Override
            Object setOptionValue(Object value) {
                SoundEvent se = BuiltInRegistries.SOUND_EVENT.get(Identifier.parse((String) value)).get().value();
                int i = BuiltInRegistries.SOUND_EVENT.getId(se);
                if (++i >= BuiltInRegistries.SOUND_EVENT.keySet().size()) {
                    i = 0;
                }
                return BuiltInRegistries.SOUND_EVENT.byId(i).location().getPath();
            }
        },
        CROSSHAIR_SCALES_WITH_DISTANCE(OptionType.BOOLEAN), // Crosshair Scaling
        RENDER_BLOCK_OUTLINE_MODE { // Show Block Outline

            @Override
            Object convertOption(String value) {
                // TODO: remove conversion in the future
                try {
                    int ord = Integer.parseInt(value);
                    return RenderPointerElement.values()[ord];
                } catch (NumberFormatException ex) {
                    return null;
                }
            }
        },
        SHOW_UPDATES("vivecraft.options.always", "vivecraft.options.once"),
        UPDATE_TYPE,
        SHOW_PLUGIN,
        SHOW_PLUGIN_MISSING("vivecraft.options.always", "vivecraft.options.once"),
        CHAT_MESSAGE_STENCIL(OptionType.BOOLEAN), // warning for other mod using stencil
        SHOW_SERVER_VR_CHANGES, // message when server changes some behaviour settings
        AUTO_OPEN_KEYBOARD, // Always Open Keyboard
        AUTO_CLOSE_KEYBOARD(OptionType.BOOLEAN), // Close Keyboard on Screenchange
        RADIAL_MODE_HOLD("vivecraft.options.hold", "vivecraft.options.press"), // Radial Menu Mode
        RADIAL_REPEAT(OptionType.BOOLEAN), // repeat last radial action
        RADIAL_SHOW_ITEMS(OptionType.BOOLEAN), // show item names on hotbar slot buttons
        RADIAL_NUMBER(4, 14, 2, 0), // number of radial buttons
        PHYSICAL_KEYBOARD("vivecraft.options.keyboard.physical",
            "vivecraft.options.keyboard.pointer") { // Keyboard Type

            @Override
            void onOptionChange() {
                boolean showing = KeyboardHandler.SHOWING;
                KeyboardHandler.hideOverlay(CloseKeyboardContext.FORCE);
                if (showing) {
                    KeyboardHandler.showOverlay(OpenKeyboardContext.FORCE);
                }
            }
        },
        PHYSICAL_KEYBOARD_SCALE(0.75f, 1.5f, 0.01f, -1) { // Keyboard Size

            @Override
            void onOptionChange() {
                KeyboardHandler.PHYSICAL_KEYBOARD.setScale(
                    ClientDataHolderVR.getInstance().vrSettings.physicalKeyboardScale);
            }
        },
        PHYSICAL_KEYBOARD_THEME(OptionType.OTHER) { // Keyboard Theme

            @Override
            void onOptionChange() {
                KeyboardHandler.reinitKeyboard();
            }
        },
        KEYBOARD_SHOW_LAYOUT_SELECT(OptionType.BOOLEAN) {
            // show a shortcut to the language selection screen on the keyboard

            @Override
            void onOptionChange() {
                KeyboardHandler.reinitKeyboard();
            }
        },
        KEYBOARD_PRESS_BINDS(OptionType.BOOLEAN), // Keyboard Presses Bindings
        GUI_APPEAR_OVER_BLOCK(OptionType.BOOLEAN), // Appear Over Block
        SHADER_GUI_RENDER(OptionType.OTHER), // Shaders GUI
        SHADER_SHADOW_MODEL_LIMB_SCALE(
            OptionType.BOOLEAN), // Shaders if player shadows should use full size limbs or first person size
        SHADER_SLOW("options.off",
            "vivecraft.options.disableshaderoptimization.auto") { // disables shader optimizations

            @Override
            void onOptionChange() {
                if (VRState.VR_INITIALIZED) {
                    ShadersHelper.maybeReloadShaders();
                }
            }
        },
        SHADER_PATCHING(OptionType.BOOLEAN), // automatic shader patching for known incompatibilites
        DOUBLE_GUI_RESOLUTION(OptionType.BOOLEAN) { // 1440p GUI

            @Override
            void onOptionChange() {
                if (VRState.VR_INITIALIZED) {
                    ClientDataHolderVR.getInstance().vrRenderer.resizeFrameBuffers("Gui Res Changed");
                }
            }
        },
        GUI_MIPMAPS(OptionType.BOOLEAN) { // gui rendering with mipmaps

            @Override
            void onOptionChange() {
                if (VRState.VR_INITIALIZED) {
                    ClientDataHolderVR.getInstance().vrRenderer.resizeFrameBuffers("Gui Mips Changed");
                }
            }
        },
        GUI_ANISOTROPIC_FILTERING(OptionType.BOOLEAN) { // gui rendering with anisotropic filtering

            @Override
            void onOptionChange() {
                VRShaders.updateGuiSampler();
            }
        },
        GUI_SCALE(0, 6, 1, 0) { // GUI Scale

            @Override
            String getDisplayString(String prefix, Object value) {
                if ((int) value == 0) {
                    return prefix + I18n.get("options.guiScale.auto");
                } else {
                    if (ClientDataHolderVR.getInstance().vrSettings.doubleGUIResolution) {
                        return prefix + value;
                    } else {
                        return prefix + (int) Math.ceil((int) value * 0.5f);
                    }
                }
            }

            @Override
            void onOptionChange() {
                if (VRState.VR_INITIALIZED) {
                    ClientDataHolderVR.getInstance().vrRenderer.resizeFrameBuffers("");
                }
            }
        },
        HUD_MAX_GUI_SCALE(OptionType.BOOLEAN), // force HUD to render with max GUI scale
        VR_TOGGLE_BUTTON_VISIBLE(OptionType.BOOLEAN), // toggle in main menu
        VR_SETTINGS_BUTTON_VISIBLE(OptionType.BOOLEAN), // setting button in options
        VR_SETTINGS_BUTTON_POSITION("vivecraft.options.left",
            "vivecraft.options.right"), // setting button position
        COMMANDS_BUTTON_ICON(OptionType.BOOLEAN), // shows a command block icon for the commands button
        MODIFY_PAUSE_MENU(OptionType.BOOLEAN), // if the pause menu should be altered
        FULL_RELOAD_ON_INIT(OptionType.BOOLEAN) { // causes a full resource reload on reinit

            @Override
            void onOptionChange() {
                if (VRState.VR_INITIALIZED) {
                    ClientDataHolderVR.getInstance().vrRenderer.reinitFrameBuffers("Reload on init changed");
                }
            }
        },
        SEARCH_TYPE("vivecraft.options.searchtype.fuzzy", "vivecraft.options.searchtype.exact"),
        // HMD/render
        FSAA(OptionType.BOOLEAN) { // Lanczos Scaler

            @Override
            void onOptionChange() {
                if (VRState.VR_INITIALIZED) {
                    ClientDataHolderVR.getInstance().vrRenderer.reinitFrameBuffers("FSAA Setting Changed");
                }
            }
        },
        LOW_HEALTH_INDICATOR(OptionType.BOOLEAN), // red low health pulse
        HIT_INDICATOR(OptionType.BOOLEAN), // red flash when hit
        WATER_EFFECT(OptionType.BOOLEAN), // distortion when entering/exiting water
        PORTAL_EFFECT(OptionType.BOOLEAN), // distortion when standing in portal
        FREEZE_EFFECT(OptionType.BOOLEAN), // blue tint when freezing
        PUMPKIN_EFFECT(OptionType.BOOLEAN), // orange fov reduction for carved pumpkin
        SLEEP_EFFECT(OptionType.BOOLEAN), // screen dimming while sleeping
        MIRROR_DISPLAY { // Desktop Mirror

            @Override
            Object convertOption(String value) {
                // TODO: remove conversion in the future
                try {
                    int ord = Integer.parseInt(value);
                    return switch (ord) {
                        case 10 -> MirrorMode.OFF; // MIRROR_OFF
                        case 11 -> MirrorMode.DUAL; // MIRROR_ON_DUAL
                        case 12 -> MirrorMode.SINGLE; // MIRROR_ON_SINGLE
                        case 16 -> MirrorMode.CROPPED; // MIRROR_ON_CROPPED
                        default -> MirrorMode.values()[ord - 9];
                    };
                } catch (NumberFormatException ex) {
                    return null;
                }
            }

            @Override
            void onOptionChange() {
                if (VRState.VR_INITIALIZED) {
                    ClientDataHolderVR.getInstance().vrRenderer.reinitFrameBuffersMaybe("Mirror Setting Changed");
                }
            }
        },
        MIRROR_CROP(0.0f, 0.25f, 0.01f, -1), // crop amount for mirror,
        MIRROR_DUAL_SWAP(OptionType.BOOLEAN),
        MIRROR_DUAL_CROP(OptionType.BOOLEAN),
        MIRROR_EYE("vivecraft.options.left", "vivecraft.options.right"), // Mirror Eye
        MIRROR_CENTER_SMOOTH(0.0f, 1.0f, 0.1f, 1) {
            @Override
            String getDisplayString(String prefix, Object value) {
                if ((float) value == 0) {
                    return prefix + I18n.get(LangHelper.OFF_KEY);
                } else {
                    return prefix + String.format("%.1f", (float) value) + "s";
                }
            }
        },
        MIRROR_OFF_TEXT(OptionType.BOOLEAN), // if text should be shown when the mirror is off
        MIRROR_GUI, // if the gui should be overlaid on the mirror
        MIXED_REALITY_GUI, // where the gui should show on the mixed reality mirror
        MIRROR_SCREENSHOT_CAMERA(OptionType.BOOLEAN),
        MIXED_REALITY_KEY_COLOR(OptionType.OTHER) { // Key Color
            private static final List<Pair<Color, String>> COLORS;
            static {
                COLORS = new ArrayList<>();
                COLORS.add(Pair.of(new Color(0, 0, 0), "vivecraft.options.color.black"));
                COLORS.add(Pair.of(new Color(255, 0, 0), "vivecraft.options.color.red"));
                COLORS.add(Pair.of(new Color(255, 255, 0), "vivecraft.options.color.yellow"));
                COLORS.add(Pair.of(new Color(0, 255, 0), "vivecraft.options.color.green"));
                COLORS.add(Pair.of(new Color(0, 255, 255), "vivecraft.options.color.cyan"));
                COLORS.add(Pair.of(new Color(0, 0, 255), "vivecraft.options.color.blue"));
                COLORS.add(Pair.of(new Color(255, 0, 255), "vivecraft.options.color.magenta"));
            }

            @Override
            String getDisplayString(String prefix, Object value) {
                Color color = (Color) value;
                var p = COLORS.stream().filter(c -> c.getLeft().equals(color)).findFirst().orElse(null);
                return p != null ? prefix + I18n.get(p.getRight()) :
                    prefix + color.getRed() + " " + color.getGreen() + " " + color.getBlue();
            }

            @Override
            Object loadOption(String value) {
                String[] split = value.split(",");
                return new Color(Integer.parseInt(split[0]), Integer.parseInt(split[1]), Integer.parseInt(split[2]));
            }

            @Override
            String saveOption(Object value) {
                Color color = (Color) value;
                return color.getRed() + "," + color.getGreen() + "," + color.getBlue();
            }

            @Override
            Object setOptionValue(Object value) {
                int index = IntStream.range(0, COLORS.size()).filter(i -> COLORS.get(i).getLeft().equals(value))
                    .findFirst().orElse(-1);
                return index == -1 || index == COLORS.size() - 1 ? COLORS.get(0).getLeft() :
                    COLORS.get(index + 1).getLeft();
            }
        },
        MIXED_REALITY_RENDER_HANDS(OptionType.BOOLEAN), // Show Hands
        MIXED_REALITY_UNITY_LIKE("vivecraft.options.unity", "vivecraft.options.sidebyside") { // Layout

            @Override
            void onOptionChange() {
                // reinit, because of maybe new first person pass
                if (VRState.VR_INITIALIZED) {
                    ClientDataHolderVR.getInstance().vrRenderer.reinitFrameBuffersMaybe("MR Setting Changed");
                }
            }
        },
        MIXED_REALITY_UNDISTORTED(OptionType.BOOLEAN) { // Undistorted Pass

            @Override
            void onOptionChange() {
                // reinit, because of maybe new first person pass
                if (VRState.VR_INITIALIZED) {
                    ClientDataHolderVR.getInstance().vrRenderer.reinitFrameBuffersMaybe("MR Setting Changed");
                }
            }
        },
        MIXED_REALITY_ALPHA_MASK(OptionType.BOOLEAN), // Alpha Mask,
        MIXED_REALITY_FOV(0, 179, 1, 0) { // Third Person FOV

            @Override
            String getDisplayString(String prefix, Object value) {
                return prefix + String.format("%.0f" + DEGREE, (float) value);
            }
        },
        WALK_UP_BLOCKS(OptionType.BOOLEAN), // Walk up blocks
        // Movement/aiming controls
        MOVEMENT_MULTIPLIER(0.15f, 1.3f, 0.01f, 2), // Move. Speed Multiplier
        SPRINT_MOVEMENT_MULTIPLIER(0.14f, 1.3f, 0.01f, 2) { // sprint Move. Speed Multiplier

            @Override
            String getDisplayString(String prefix, Object value) {
                if ((float) value > 0.145F) {
                    return super.getDisplayString(prefix, value);
                } else {
                    return prefix + I18n.get("vivecraft.options.sprintmovementmultiplier.same");
                }
            }
        },
        INERTIA_FACTOR { // Player Inertia

            @Override
            Object convertOption(String value) {
                // TODO: remove conversion in the future
                try {
                    int ord = Integer.parseInt(value);
                    return InertiaFactor.values()[ord];
                } catch (NumberFormatException ex) {
                    return null;
                }
            }
        },
        // VIVE START - new options
        SIMULATE_FALLING(OptionType.BOOLEAN), // Simulate falling
        WEAPON_COLLISION { // Weapon collision

            @Override
            Object convertOption(String value) {
                // TODO: remove conversion in the future
                try {
                    int ord = Integer.parseInt(value);
                    return WeaponCollision.values()[ord];
                } catch (NumberFormatException ex) {
                    return null;
                }
            }
        },
        FEET_COLLISION(OptionType.BOOLEAN),
        BLOCK_COLLISION(OptionType.BOOLEAN), // physically swing at blocks
        ENTITY_COLLISION(OptionType.BOOLEAN), // physically swing at entities
        SWORD_BLOCK_COLLISION(OptionType.BOOLEAN), // lets swords hit blocks that can be mined or instabroken
        ONLY_SWORD_COLLISION(OptionType.BOOLEAN), // only let swords hit stuff
        REDUCED_PLAYER_REACH(OptionType.BOOLEAN), // reduces roomscale reach to hit players
        ALLOW_BREAKING_CLIMBABLE(OptionType.BOOLEAN), // allows breaking climbable blocks when crouching
        ROOMSCALE_SPEAR_LUNGE(OptionType.BOOLEAN), // allose using a spear with lunge by swinging forward
        // VIVE END - new options
        // JRBUDDA VIVE
        ALLOW_CRAWLING(OptionType.BOOLEAN), // Roomscale Crawling
        LIMIT_TELEPORT(OptionType.BOOLEAN), // Limit in Survival
        REVERSE_HANDS(OptionType.BOOLEAN), // Reverse Hands
        SWAP_CONTROLS(OptionType.BOOLEAN),
        REVERSE_BOW(OptionType.BOOLEAN), // Reverses Roomscale Bow Aiming
        AIM_DEVICE, // what device to use, to aim the crosshair with
        STENCIL_ON(OptionType.BOOLEAN) { // Use Eye Stencil

            @Override
            void onOptionChange() {
                if (VRState.VR_INITIALIZED && StencilHelper.stencilBufferSupported()) {
                    ClientDataHolderVR.getInstance().vrRenderer.reinitFrameBuffers("Stencil Setting Changed");
                }
            }
        },
        STENCIL_BUFFER_DISABLE(OptionType.BOOLEAN) { // disables the use of the stencil buffer

            @Override
            void onOptionChange() {
                if (VRState.VR_INITIALIZED && ClientDataHolderVR.getInstance().vrSettings.vrUseStencil) {
                    ClientDataHolderVR.getInstance().vrRenderer.reinitFrameBuffers("Stencil Override Changed");
                }
            }
        },
        BCB_ON(OptionType.BOOLEAN), // Show Body Position
        FEET_BODY_POSITION(OptionType.BOOLEAN), // uses the average of the fbt feet trackers as body position
        WORLD_SCALE(0, 29, 1, 2) { // World Scale

            @Override
            String getDisplayString(String prefix, Object value) {
                return prefix + String.format("%.2f", (float) value) + "x";
            }

            @Override
            Float getOptionFloatValue(float value) {
                if (value == 0.1f) {
                    return 0f;
                }
                if (value == 0.25f) {
                    return 1f;
                }
                if (value >= 0.5f && value <= 2.0f) {
                    return (value / 0.1f) - 3f;
                }
                if (value == 3) {
                    return 18f;
                }
                if (value == 4) {
                    return 19f;
                }
                if (value == 6) {
                    return 20f;
                }
                if (value == 8) {
                    return 21f;
                }
                if (value == 10) {
                    return 22f;
                }
                if (value == 12) {
                    return 23f;
                }
                if (value == 16) {
                    return 24f;
                }
                if (value == 20) {
                    return 25f;
                }
                if (value == 30) {
                    return 26f;
                }
                if (value == 50) {
                    return 27f;
                }
                if (value == 75) {
                    return 28f;
                }
                if (value == 100) {
                    return 29f;
                }
                return 7f;
            }

            @Override
            Float setOptionFloatValue(float value) {
                if (value == 0) {
                    return 0.1f;
                } else if (value == 1) {
                    return 0.25f;
                } else if (value >= 2 && value <= 17) {
                    return value * 0.1f + 0.3f;
                } else if (value == 18) {
                    return 3f;
                } else if (value == 19) {
                    return 4f;
                } else if (value == 20) {
                    return 6f;
                } else if (value == 21) {
                    return 8f;
                } else if (value == 22) {
                    return 10f;
                } else if (value == 23) {
                    return 12f;
                } else if (value == 24) {
                    return 16f;
                } else if (value == 25) {
                    return 20f;
                } else if (value == 26) {
                    return 30f;
                } else if (value == 27) {
                    return 50f;
                } else if (value == 28) {
                    return 75f;
                } else if (value == 29) {
                    return 100f;
                } else {
                    return 1f;
                }
            }

            @Override
            void onOptionChange() {
                if (VRState.VR_RUNNING) {
                    ClientDataHolderVR.getInstance().vrPlayer.roomScaleMovementDelay = 2;
                    ClientDataHolderVR.getInstance().vrPlayer.snapRoomOriginToPlayerEntity(
                        Minecraft.getInstance().player, false, true);
                    VRPlayer.get().preTick();
                }
            }
        },
        WORLD_ROTATION(0, 360, 30, 0) { // World Rotation

            @Override
            String getDisplayString(String prefix, Object value) {
                return prefix + String.format("%.0f" + DEGREE, (float) value);
            }

            @Override
            Float setOptionFloatValue(float value) {
                return null;
            }
        },
        WORLD_ROTATION_INCREMENT(-1, 4, 1, 0) { // Rotation Increment

            @Override
            String getDisplayString(String prefix, Object value) {
                if ((float) value == 0) {
                    return prefix + I18n.get("vivecraft.options.smooth");
                }
                return prefix + String.format("%.0f" + DEGREE, (float) value);
            }

            @Override
            Float getOptionFloatValue(float value) {
                if (value == 0) {
                    return -1f;
                }
                if (value == 10f) {
                    return 0f;
                }
                if (value == 36f) {
                    return 1f;
                }
                if (value == 45f) {
                    return 2f;
                }
                if (value == 90f) {
                    return 3f;
                }
                if (value == 180f) {
                    return 4f;
                }
                return 2f;
            }

            @Override
            Float setOptionFloatValue(float value) {
                if (value == -1f) {
                    return 0f;
                }
                if (value == 0f) {
                    return 10f;
                }
                if (value == 1f) {
                    return 36f;
                }
                if (value == 2f) {
                    return 45f;
                }
                if (value == 3f) {
                    return 90f;
                }
                if (value == 4f) {
                    return 180f;
                }
                return 45f;
            }

            @Override
            void onOptionChange() {
                ClientDataHolderVR.getInstance().vrSettings.worldRotation = 0;
            }
        },
        TOUCH_HOTBAR(OptionType.BOOLEAN), // Touch Hotbar Enabled
        PLAY_MODE_SEATED("vivecraft.options.seated", "vivecraft.options.standing"), // Play Mode
        VR_HOTSWITCH(OptionType.BOOLEAN),
        RENDER_SCALEFACTOR(0.1f, 9f, 0.1f, 0) { // Resolution

            @Override
            String getDisplayString(String prefix, Object value) {
                if (VRState.VR_INITIALIZED) {
                    RenderTarget eye0 = ClientDataHolderVR.getInstance().vrRenderer.framebufferEye[0];
                    return prefix + Math.round((float) value * 100) + "% (" +
                        (int) Math.ceil(eye0.width * Math.sqrt((float) value)) + "x" +
                        (int) Math.ceil(eye0.height * Math.sqrt((float) value)) + ")";
                } else {
                    return prefix + Math.round((float) value * 100) + "%";
                }
            }
        },
        MONO_FOV(30, 110, 1, 0) { // Undistorted FOV

            @Override
            String getDisplayString(String prefix, Object value) {
                return prefix + String.format("%.0f" + DEGREE, (float) Minecraft.getInstance().options.fov().get());
            }

            @Override
            Float getOptionFloatValue(float value) {
                return (float) Minecraft.getInstance().options.fov().get();
            }

            @Override
            Float setOptionFloatValue(float value) {
                Minecraft.getInstance().options.fov().set((int) value);
                return 0f;
            }
        },
        HANDHELD_CAMERA_FOV(1, 179, 1, 0) { // Camera FOV

            @Override
            String getDisplayString(String prefix, Object value) {
                return prefix + String.format("%.0f" + DEGREE, (float) value);
            }
        },
        HANDHELD_CAMERA_RENDER_SCALE(0.5f, 3.0f, 0.25f, 0) { // Camera Resolution

            @Override
            String getDisplayString(String prefix, Object value) {
//                if (Config.isShaders()) { //optifine
//                    RenderTarget camfb = Minecraft.getInstance().vrRenderer.cameraFramebuffer;
//                    return prefix + camfb.viewWidth + "x" + camfb.viewHeight;
//                } else {
                return prefix + Math.round(1920 * (float) value) + "x" + Math.round(1080 * (float) value);
//                }
            }
        },
        MIXED_REALITY_RENDER_CAMERA_MODEL(LangHelper.YES_KEY, LangHelper.NO_KEY), // Show Camera Model
        // END JRBUDDA
        REALISTIC_JUMP(OptionType.OTHER), // Roomscale Jumping
        REALISTIC_SNEAK(OptionType.BOOLEAN), // Roomscale Sneaking
        PHYSICAL_GUI(OptionType.BOOLEAN) { // Physical GUIs

            @Override
            Object loadOption(String value) {
                // TODO: fix physical GUI... someday
                return false;
            }
        },
        REALISTIC_CLIMB(OptionType.BOOLEAN), // Roomscale Climbing
        REALISTIC_CLIMB_AUTOGRAB(OptionType.BOOLEAN), // autograb blocks or not
        VANILLA_CLIMBING(OptionType.BOOLEAN), // if vanilla walk into wall climbing should be active
        REALISTIC_SWIM(OptionType.BOOLEAN), // Roomscale Swimming
        REALISTIC_ROW(OptionType.BOOLEAN), // Roomscale Rowing
        REALISTIC_DISMOUNT(OptionType.BOOLEAN), // Roomscale Dismounting
        REALISTIC_BLOCK_INTERACT(OptionType.BOOLEAN), // Roomscale Block Interaction
        REALISTIC_ENTITY_INTERACT(OptionType.BOOLEAN), // Roomscale Entity Interaction
        REALISTIC_OPENING(OptionType.BOOLEAN), // open doors by hitting them
        WALK_MULTIPLIER(1f, 10f, 0.1f, 1), // Walking Multiplier
        FREEMOVE_MODE { // Free Move Type

            @Override
            Object convertOption(String value) {
                // TODO: remove conversion in the future
                try {
                    int ord = Integer.parseInt(value);
                    return switch (ord) {
                        case 4 -> FreeMove.CONTROLLER; // legacy FREEMOVE_JOYPAD
                        case 5 -> FreeMove.ROOM; // FREEMOVE_ROOM
                        default -> FreeMove.values()[ord - 1];
                    };
                } catch (NumberFormatException ex) {
                    return null;
                }
            }

            @Override
            Object setOptionValue(Object value) {
                if (value == FreeMove.WAIST) {
                    // skip Auto
                    return FreeMove.CONTROLLER;
                }
                return null;
            }
        },
        FREEMOVE_FLY_MODE {
            @Override
            Object setOptionValue(Object value) {
                if (value == FreeMove.CONTROLLER) {
                    return FreeMove.HMD;
                } else if (value == FreeMove.HMD) {
                    return FreeMove.WAIST;
                } else if (value == FreeMove.AUTO) {
                    return FreeMove.CONTROLLER;
                } else {
                    return FreeMove.AUTO;
                }
            }
        },
        VEHICLE_ROTATION(OptionType.BOOLEAN), // Vehicle Rotation
        // SEATED
        RESET_ORIGIN { // Reset Origin

            @Override
            void onOptionChange() {
                if (VRState.VR_RUNNING) {
                    MCVR.get().resetPosition();
                    Minecraft.getInstance().gui.setScreen(null);
                }
            }
        },
        WORLD_ROTATION_X_SENSITIVITY(0.1f, 5f, 0.01f, 2), // Rotation Speed
        X_SENSITIVITY(0.1f, 5f, 0.01f, 2), // seated Rotation Speed
        Y_SENSITIVITY(0.1f, 5f, 0.01f, 2), // seated Y Sensitivity
        KEYHOLE(0f, 40f, 5f, 0) { // Keyhole

            @Override
            String getDisplayString(String prefix, Object value) {
                return prefix + String.format("%.0f" + DEGREE, (float) value);
            }
        },
        FOV_REDUCTION(OptionType.BOOLEAN), // FOV Comfort Reduction
        FOV_REDUCTION_MIN(0.1f, 0.7f, 0.05f, 2), // FOV Reduction Size
        FOV_REDUCTION_OFFSET(0.0f, 0.3f, 0.01f, 2), // FOV Reduction Offset
        // Other buttons
        SEATED_HMD("vivecraft.options.hmd", "vivecraft.options.crosshair"), // Forward Direction
        SEATED_HUD_XHAIR("vivecraft.options.crosshair", "vivecraft.options.hmd"), // HUD Follows
        BACKPACK_SWITCH(OptionType.BOOLEAN), // Backpack Switching
        BACKPACK_SWITCH_MAIN_HAND(OptionType.KEYMAPPING) { // Main hand backpack action

            @Override
            String getDisplayString(String prefix, Object value) {
                if (value != null && value instanceof String s && !s.isEmpty()) {
                    return prefix + I18n.get(s);
                } else {
                    return prefix + I18n.get("key.keyboard.unknown");
                }
            }
        },
        BACKPACK_SWITCH_OFFHAND(OptionType.KEYMAPPING) { // Offhand backpack action

            @Override
            String getDisplayString(String prefix, Object value) {
                if (value != null && value instanceof String s && !s.isEmpty()) {
                    return prefix + I18n.get(s);
                } else {
                    return prefix + I18n.get("key.keyboard.unknown");
                }
            }
        },
        ANALOG_MOVEMENT(OptionType.BOOLEAN), // Analog Movement
        DIGITAL_MOVEMENT_DEADZONE(0.0f, 1f, 0.05f, -1), // analog to digital deadzone
        AUTO_SPRINT(OptionType.BOOLEAN), // Auto-sprint
        AUTO_SPRINT_THRESHOLD(0.5f, 1f, 0.01f, 2), // Auto-sprint Threshold
        THIRDPERSON_ITEMTRANSFORMS(OptionType.BOOLEAN), // 3rd person items
        THIRDPERSON_ITEMTRANSFORMS_CUSTOM(OptionType.BOOLEAN), // 3rd person items, for items with custom model data
        SHOW_PLAYER_MODEL(OptionType.BOOLEAN), // show the player model in first person
        MAIN_PLAYER_DATA, // determines what data should be used for the main player model
        SHOW_PLAYER_MODEL_ARMS, // player model arms, or regular arms
        SHOW_PLAYER_HANDS(OptionType.BOOLEAN),
        PLAYER_MODEL_ARMS_SCALE(0.1f, 1f, 0.05f, -1), // scales the width of the first person arms
        PLAYER_MODEL_BODY_SCALE(0.1f, 1f, 0.05f, -1), // scales the width of the first person body
        PLAYER_MODEL_LEGS_SCALE(0.1f, 1f, 0.05f, -1), // scales the width of the first person legs
        PLAYER_MODEL_TYPE, // determines how VR player are rendered
        PLAYER_LIMBS_CONNECTED(OptionType.BOOLEAN) { // extends the model arms to connect

            @Override
            public void onOptionChange() {
                VRPlayerRenderer.createLayers();
                VRArmorLayer.createLayers();
                Minecraft.getInstance().reloadResourcePacks();
            }
        },
        PLAYER_LIMBS_LIMIT(OptionType.BOOLEAN), // doesn't split connected limbs when over length
        PLAYER_WALK_ANIM(OptionType.BOOLEAN), // if the walk animation should show on top of fbt
        PLAYER_ARM_ANIM(OptionType.BOOLEAN), // if the player arm should swing with attacks, item using
        APPLY_PLAYER_WORLDSCALE(OptionType.BOOLEAN), // scales other player models with their worldscale
        OSC_TRACKER_PORT(0, 65535, 1, 0) { // port to receive ocs data

            @Override
            public void onOptionChange() {
                if (VRState.VR_INITIALIZED) {
                    ClientDataHolderVR.getInstance().vr.oscTrackers.changePort(
                        ClientDataHolderVR.getInstance().vrSettings.oscTrackerPort);
                }
            }
        },
        BOW_MODE { // Roomscale Bow Mode

            @Override
            Object convertOption(String value) {
                // TODO: remove conversion in the future
                try {
                    int ord = Integer.parseInt(value);
                    return BowMode.values()[ord];
                } catch (NumberFormatException ex) { // new method
                    return null;
                }
            }
        },
        TELEPORT_DOWN_LIMIT(0, 16, 1, 0) { // Down Limit

            @Override
            String getDisplayString(String prefix, Object value) {
                return (int) value > 0 ? prefix + LangHelper.get("vivecraft.options.teleportlimit", value) :
                    prefix + I18n.get(LangHelper.OFF_KEY);
            }
        },
        TELEPORT_UP_LIMIT(0, 4, 1, 0) { // Up Limit

            @Override
            String getDisplayString(String prefix, Object value) {
                return (int) value > 0 ? prefix + LangHelper.get("vivecraft.options.teleportlimit", value) :
                    prefix + I18n.get(LangHelper.OFF_KEY);
            }
        },
        TELEPORT_HORIZ_LIMIT(0, 32, 1, 0) { // Distance Limit

            @Override
            String getDisplayString(String prefix, Object value) {
                return (int) value > 0 ? prefix + LangHelper.get("vivecraft.options.teleportlimit", value) :
                    prefix + I18n.get(LangHelper.OFF_KEY);
            }
        },
        ALLOW_STANDING_ORIGIN_OFFSET(LangHelper.YES_KEY, LangHelper.NO_KEY), // Allow Origin Offset
        SEATED_FREE_MOVE("vivecraft.options.freemove", "vivecraft.options.teleport"), // Movement Type
        FORCE_STANDING_FREE_MOVE(LangHelper.YES_KEY, LangHelper.NO_KEY), // Force Free Move
        ALLOW_ADVANCED_BINDINGS(LangHelper.YES_KEY, LangHelper.NO_KEY), // Show Advanced Bindings
        MENU_WORLD_SELECTION { // Worlds

            @Override
            Object convertOption(String value) {
                // TODO: remove conversion in the future
                try {
                    int ord = Integer.parseInt(value);
                    return MenuWorld.values()[ord];
                } catch (NumberFormatException ex) { // new method
                    return null;
                }
            }
        },
        MENU_WORLD_FALLBACK("vivecraft.options.menuworldfallback.panorama",
            "vivecraft.options.menuworldfallback.dirtbox"), // fallback for when menurwold is not shown
        HRTF_SELECTION { // HRTF

            @Override
            String getDisplayString(String prefix, Object value) {
                return prefix + ((int) value >= 0 ? I18n.get(LangHelper.ON_KEY) : I18n.get(LangHelper.OFF_KEY));
            }

            @Override
            Object setOptionValue(Object value) {
                return (int) value >= 0 ? -1 : 0;
            }

            @Override
            void onOptionChange() {
                if (VRState.VR_RUNNING) {
                    SoundManager soundManager = Minecraft.getInstance().getSoundManager();
                    soundManager.reload();
                    // need to manually play this, since a reload cancels all sounds
                    soundManager.play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
                }
            }
        },
        RELOAD_EXTERNAL_CAMERA { // Reload External Camera

            @Override
            void onOptionChange() {
                VRHotkeys.loadExternalCameraConfig(ClientDataHolderVR.getInstance().vrSettings);
            }
        },
        INGAME_BINDINGS_IN_GUI(OptionType.BOOLEAN),
        RIGHT_CLICK_DELAY, // Right Click Repeat
        CONTROLLER_TRANSFORM { // forced transform for controllers

            @Override
            String getDisplayString(String prefix, Object value) {
                return prefix + ((ControllerTransform) value).name().replace("_", "/");
            }

            @Override
            void onOptionChange() {
                if (VRState.VR_INITIALIZED) {
                    MCVR.get().refreshControllerTransforms();
                }
            }
        },
        RENDER_DEBUG_HEAD_HITBOX(OptionType.BOOLEAN), // renders entities head hit boxes
        RENDER_DEBUG_DEVICE_AXES(OptionType.BOOLEAN), // renders axes for the local devices
        RENDER_DEBUG_PLAYER_AXES(OptionType.BOOLEAN), // renders axes for all client vr players
        RENDER_DEBUG_TRACKERS(OptionType.BOOLEAN), // renders a cube at the tracker position;
        RENDER_DEBUG_GAMEPLAY_TRACKER(OptionType.BOOLEAN), // if gameplay trackers should show their state
        GAMEPLAY_TRACKER_TO_RENDER { // which gameplay tracker should be shown

            @Override
            Object setOptionValue(Object value) {
                List<Tracker> t = ClientDataHolderVR.getInstance().getTrackers().stream()
                    .filter(d -> d instanceof DebugRenderTracker)
                    .sorted(Comparator.comparing(d -> d.getClass().getSimpleName())).toList();
                Tracker cur = t.stream().filter(d -> d.getClass().getName().equals(value)).findFirst().orElse(null);
                return t.indexOf(cur) + 1 >= t.size() ? "" : t.get(t.indexOf(cur) + 1).getClass().getName();
            }

            @Override
            String getDisplayString(String prefix, Object value) {
                if (((String) value).isEmpty()) {
                    return prefix + I18n.get("vivecraft.options.all");
                }
                String s = ((String) value);
                return prefix + s.substring(s.lastIndexOf(".") + 1);
            }
        },
        RENDER_DEBUG_ALL_PASSES(OptionType.BOOLEAN) { // renders, and shows all possible render passes

            @Override
            void onOptionChange() {
                if (VRState.VR_INITIALIZED) {
                    ClientDataHolderVR.getInstance().vrRenderer.reinitFrameBuffersMaybe("All Passes option changed");
                }
            }
        },
        NULLVR_HAPTICS(OptionType.BOOLEAN), // plays a sound and particles for haptics with nullvr
        NULLVR_IPD(0.05F, 0.2F, 0.001F, 3), // eye distance for nullvr
        NULLVR_EYE_ANGLE(0F, 25F, 0.5F, 1) { // eye projection angle for nullvr

            @Override
            void onOptionChange() {
                if (VRState.VR_INITIALIZED) {
                    ClientDataHolderVR.getInstance().vrRenderer.invalidateProjectionMatrix();
                }
            }
        },
        NULLVR_FOV(50F, 120F, 1F, 0) { // eye fov for nullvr

            @Override
            void onOptionChange() {
                if (VRState.VR_INITIALIZED) {
                    ClientDataHolderVR.getInstance().vrRenderer.invalidateProjectionMatrix();
                }
            }
        };
        private final OptionType type;
        private final float valueStep;
        private final float valueMin;
        private final float valueMax;
        private final int decimalPlaces;
        private final Pair<String, String> booleanLangKeys;


        /**
         * creates a generic option of no type
         */
        VrOptions() {
            this(OptionType.OTHER);
        }

        /**
         * @param type Type of the option, creates a setting of that type with default vaules
         */
        VrOptions(OptionType type) {
            this(type, 0.0F, 1.0F, 0.0F, 0, LangHelper.ON_KEY, LangHelper.OFF_KEY);
        }

        /**
         * creates a Boolean setting withte given on/off keys
         *
         * @param trueLangKey  lang key for when the setting is ON
         * @param falseLangKey lang key for when the setting is OFF
         */
        VrOptions(String trueLangKey, String falseLangKey) {
            this(OptionType.BOOLEAN, 0.0F, 1.0F, 0.0F, 0, trueLangKey, falseLangKey);
        }

        /**
         * create a float setting with the given range
         *
         * @param min           minimum value of the float setting
         * @param max           maximum value of the float setting
         * @param step          step size between individual setting states
         * @param decimalPlaces number of decimal places for float value, negative to display as percentage
         */
        VrOptions(float min, float max, float step, int decimalPlaces) {
            this(OptionType.LIMITED_FLOAT, min, max, step, decimalPlaces, LangHelper.ON_KEY, LangHelper.OFF_KEY);
        }

        VrOptions(
            OptionType type, float min, float max, float step, int decimalPlaces, String trueLangKey,
            String falseLangKey)
        {
            this.type = type;
            this.valueMin = min;
            this.valueMax = max;
            this.valueStep = step;
            this.decimalPlaces = decimalPlaces;
            this.booleanLangKeys = Pair.of(trueLangKey, falseLangKey);
        }

        Object convertOption(String value) {
            return null;
        }

        Object loadOption(String value) {
            return null;
        }

        String saveOption(Object value) {
            return null;
        }

        String getDisplayString(String prefix, Object value) {
            return null;
        }

        Object setOptionValue(Object value) {
            return null;
        }

        Float getOptionFloatValue(float value) {
            return null;
        }

        Float setOptionFloatValue(float value) {
            return null;
        }

        void onOptionChange() {}

        public boolean isChangeable() {
            return true;
        }

        public OptionType getType() {
            return this.type;
        }

        public int returnEnumOrdinal() {
            return this.ordinal();
        }

        public float getValueMax() {
            return this.valueMax;
        }

        public float getValueMin() {
            return this.valueMin;
        }

        public int getDecimalPlaces() {
            return this.decimalPlaces;
        }

        public Pair<String, String> getBooleanLangKeys() {
            return this.booleanLangKeys;
        }

        protected float snapToStep(float value) {
            if (this.valueStep > 0.0F) {
                value = this.valueStep * (float) Math.round(value / this.valueStep);
            }

            return value;
        }

        public double normalizeValue(float value) {
            return Math.clamp((this.snapToStep(value) - this.valueMin) / (this.valueMax - this.valueMin), 0.0F, 1.0F);
        }

        public double denormalizeValue(float value) {
            return this.snapToStep(this.valueMin + (this.valueMax - this.valueMin) * Math.clamp(value, 0.0F, 1.0F));
        }
    }

    public static enum OptionType {
        BOOLEAN,
        LIMITED_FLOAT,
        KEYMAPPING,
        OTHER
    }

    public static void initSettings() {
        var vrSettings = new VRSettings();

        vrSettings.saveOptions();

        ClientDataHolderVR.getInstance().vrSettings = vrSettings;
    }

    public String[] getQuickCommandsDefaults() {

        String[] out = new String[12];
        out[0] = "/gamemode survival";
        out[1] = "/gamemode creative";
        out[2] = "/help";
        out[3] = "/home";
        out[4] = "/sethome";
        out[5] = "/spawn";
        out[6] = "hi!";
        out[7] = "bye!";
        out[8] = "follow me!";
        out[9] = "take this!";
        out[10] = "thank you!";
        out[11] = "praise the sun!";

        return out;
    }

    public String[] getRadialItemsDefault() {
        String[] out = new String[14];
        out[0] = "key.drop";
        out[1] = "key.chat";
        out[2] = "vivecraft.key.rotateRight";
        out[3] = "key.pickItem";
        out[4] = "vivecraft.key.toggleHandheldCam";
        out[5] = "vivecraft.key.togglePlayerList";
        out[6] = "vivecraft.key.rotateLeft";
        out[7] = "vivecraft.key.quickTorch";
        for (int i = 8; i < 14; i++) {
            out[i] = "";
        }

        return out;
    }

    public String[] getRadialItemsAltDefault() {
        String[] out = new String[14];
        for (int i = 0; i < 14; i++) {
            out[i] = "";
        }

        return out;
    }

    public String[] getServerBlacklistDefault() {
        return new String[]{"mc.hypixel.net"};
    }

    public Map<String, KeyboardLayout> getDefaultKeyboardLayouts() {
        List<KeyboardLayout> layouts = List.of(
            new KeyboardLayout("custom", Component.translatable("vivecraft.keyboard.keymap.custom"),
                () -> this.keyboardKeys, () -> this.keyboardKeysShift),
            new KeyboardLayout("en_us", "English (US)",
                "`1234567890-=qwertyuiop[]\\asdfghjkl;':\"zxcvbnm,./?<>",
                "~!@#$%^&*()_+QWERTYUIOP{}|ASDFGHJKL;':\"ZXCVBNM,./?<>"),
            new KeyboardLayout("en_gb", "English (UK)",
                "`1234567890-=qwertyuiop[]#asdfghjkl;:'\\zxcvbnm,./?<>",
                "¬!\"£$%^&*()_+QWERTYUIOP{}~ASDFGHJKL;:@|ZXCVBNM,./?<>"),
            new KeyboardLayout("de_de", "German",
                "^1234567890ß´qwertzuiopü+#asdfghjklöä~|yxcvbnm,.-{}<",
                "°!\"€$%&/()=?`QWERTYUIOPÜ*'ASDFGHJKLÖÄ@\\ZXCVBNM;:_[]>"),
            new KeyboardLayout("fr_fr", "French",
                "²&é\"'(-è_çà)=azertyuiop^$*qsdfghjklmù@#wxcvbn,;:![]<",
                "²1234567890°+AZERTYUIOP¨£µQSDFGHJKLM%¤~WXCVBN?./\\{}>"),
            new KeyboardLayout("fr_be", "French (Belgium)",
                "²&é\"'(\\è!çà)-azertyuiop^$µqsdfghjklmù@#wxcvbn,;:=[]<",
                "³1234567890°_AZERTYUIOP¨*£QSDFGHJKLM%¤~WXCVBN?./+{}>"),
            new KeyboardLayout("be_by", "Belarusian",
                "ё1234567890-=йцукенгшўзх'\\фывапролджэ:\"ячсмітьбю.?<>",
                "Ё!\"№;%:?*()_+ЙЦУКЕНГШЎЗХ'/ФЫВАПРОЛДЖЭ:\"ЯЧСМІТЬБЮ,?<>"),
            new KeyboardLayout("uk_ua", "Ukrainian",
                "'1234567890-=йцукенгшщзхїґфівапролджє/\"ячсмитьбю.?<>",
                "'!\"№;%:?*()_+ЙЦУКЕНГШЩЗХЇҐФІВАПРОЛДЖЄ\\\"ЯЧСМИТЬБЮ,?<>"),
            new KeyboardLayout("ru_ru", "Russian",
                "ё1234567890-=йцукенгшщзхъ\\фывапролджэ:\"ячсмитьбю.?<>",
                "Ё!\"№;%:?*()_+ЙЦУКЕНГШЩЗХЪ/ФЫВАПРОЛДЖЭ:\"ЯЧСМИТЬБЮ,?<>"),
            new KeyboardLayout("system", Component.translatable("vivecraft.keyboard.keymap.system"),
                () -> getSystemKeys(String::toLowerCase, this.keyboardLayouts.get("en_us").regular.get()),
                () -> getSystemKeys(String::toUpperCase, this.keyboardLayouts.get("en_us").shift.get())));
        return layouts.stream().collect(Collectors.toMap(KeyboardLayout::id, layout -> layout));
    }

    private String getSystemKeys(Function<String, String> mapper, String fallback) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < this.keyboardCodes.length; i++) {
            String k = SDLKeyboard.SDL_GetScancodeName(this.keyboardCodes[i]);
            sb.append(k != null ? mapper.apply(k).charAt(0) : fallback.charAt(i));
        }
        return sb.toString();
    }

    public int[] getKeyboardCodesDefault() {
        // Some keys in the in-game keyboard don't have assignable key codes
        int[] out = new int[]{
            SDLScancode.SDL_SCANCODE_GRAVE,
            SDLScancode.SDL_SCANCODE_1,
            SDLScancode.SDL_SCANCODE_2,
            SDLScancode.SDL_SCANCODE_3,
            SDLScancode.SDL_SCANCODE_4,
            SDLScancode.SDL_SCANCODE_5,
            SDLScancode.SDL_SCANCODE_6,
            SDLScancode.SDL_SCANCODE_7,
            SDLScancode.SDL_SCANCODE_8,
            SDLScancode.SDL_SCANCODE_9,
            SDLScancode.SDL_SCANCODE_0,
            SDLScancode.SDL_SCANCODE_MINUS,
            SDLScancode.SDL_SCANCODE_EQUALS,
            SDLScancode.SDL_SCANCODE_Q,
            SDLScancode.SDL_SCANCODE_W,
            SDLScancode.SDL_SCANCODE_E,
            SDLScancode.SDL_SCANCODE_R,
            SDLScancode.SDL_SCANCODE_T,
            SDLScancode.SDL_SCANCODE_Y,
            SDLScancode.SDL_SCANCODE_U,
            SDLScancode.SDL_SCANCODE_I,
            SDLScancode.SDL_SCANCODE_O,
            SDLScancode.SDL_SCANCODE_P,
            SDLScancode.SDL_SCANCODE_LEFTBRACKET,
            SDLScancode.SDL_SCANCODE_RIGHTBRACKET,
            SDLScancode.SDL_SCANCODE_BACKSLASH,
            SDLScancode.SDL_SCANCODE_A,
            SDLScancode.SDL_SCANCODE_S,
            SDLScancode.SDL_SCANCODE_D,
            SDLScancode.SDL_SCANCODE_F,
            SDLScancode.SDL_SCANCODE_G,
            SDLScancode.SDL_SCANCODE_H,
            SDLScancode.SDL_SCANCODE_J,
            SDLScancode.SDL_SCANCODE_K,
            SDLScancode.SDL_SCANCODE_L,
            SDLScancode.SDL_SCANCODE_SEMICOLON,
            SDLScancode.SDL_SCANCODE_APOSTROPHE,
            SDLScancode.SDL_SCANCODE_UNKNOWN, // colon
            SDLScancode.SDL_SCANCODE_UNKNOWN, // quote
            SDLScancode.SDL_SCANCODE_Z,
            SDLScancode.SDL_SCANCODE_X,
            SDLScancode.SDL_SCANCODE_C,
            SDLScancode.SDL_SCANCODE_V,
            SDLScancode.SDL_SCANCODE_B,
            SDLScancode.SDL_SCANCODE_N,
            SDLScancode.SDL_SCANCODE_M,
            SDLScancode.SDL_SCANCODE_COMMA,
            SDLScancode.SDL_SCANCODE_PERIOD,
            SDLScancode.SDL_SCANCODE_SLASH,
            SDLScancode.SDL_SCANCODE_UNKNOWN, // question mark
            SDLScancode.SDL_SCANCODE_UNKNOWN, // less than
            SDLScancode.SDL_SCANCODE_UNKNOWN // greater than
        };

        return out;
    }

    public Vector3f[] getFbtOffsetDefault() {
        Vector3f[] out = new Vector3f[7];
        for (int i = 0; i < 7; i++) {
            out[i] = new Vector3f();
        }
        return out;
    }

    public Quaternionf[] getFbtRotationsDefault() {
        Quaternionf[] out = new Quaternionf[7];
        for (int i = 0; i < 7; i++) {
            out[i] = new Quaternionf();
        }
        return out;
    }

    public record KeyboardLayout(String id, Component fallbackName, Supplier<String> regular, Supplier<String> shift) {
        public KeyboardLayout(String id, String fallbackName, String regular, String shift) {
            this(id, Component.literal(fallbackName), () -> regular, () -> shift);
        }
    }

    public class ServerOverrides {
        private final Map<VrOptions, Setting> optionMap = new EnumMap<>(VrOptions.class);
        private final Map<String, Setting> networkNameMap = new HashMap<>();

        private ServerOverrides() {
            registerSetting(VrOptions.LIMIT_TELEPORT, "limitedTeleport",
                () -> VRSettings.this.vrLimitedSurvivalTeleport);
            registerSetting(VrOptions.TELEPORT_UP_LIMIT, "teleportLimitUp",
                () -> VRSettings.this.vrTeleportUpLimit);
            registerSetting(VrOptions.TELEPORT_DOWN_LIMIT, "teleportLimitDown",
                () -> VRSettings.this.vrTeleportDownLimit);
            registerSetting(VrOptions.TELEPORT_HORIZ_LIMIT, "teleportLimitHoriz",
                () -> VRSettings.this.vrTeleportHorizLimit);
            registerSetting(VrOptions.WORLD_SCALE, "worldScale",
                () -> VRSettings.this.worldScale);
            registerSetting(VrOptions.THIRDPERSON_ITEMTRANSFORMS, "thirdPersonItems",
                () -> VRSettings.this.thirdPersonItems);
            registerSetting(VrOptions.THIRDPERSON_ITEMTRANSFORMS_CUSTOM, "thirdPersonItemsCustom",
                () -> VRSettings.this.thirdPersonItemsCustom);
        }

        private void registerSetting(VrOptions option, String networkName, Supplier<Object> originalValue) {
            Setting setting = new Setting(option, networkName, originalValue);
            this.optionMap.put(option, setting);
            this.networkNameMap.put(networkName, setting);
        }

        public void resetAll() {
            for (Setting setting : this.optionMap.values()) {
                setting.valueSet = false;
                setting.valueMinSet = false;
                setting.valueMaxSet = false;
            }
        }

        public boolean hasSetting(VrOptions option) {
            return this.optionMap.containsKey(option);
        }

        public boolean hasSetting(String networkName) {
            return this.networkNameMap.containsKey(networkName);
        }

        public Setting getSetting(VrOptions option) {
            Setting setting = this.optionMap.get(option);
            if (setting == null) {
                throw new IllegalArgumentException("setting not registered: " + option);
            }

            return setting;
        }

        public Setting getSetting(String networkName) {
            Setting setting = this.networkNameMap.get(networkName);
            if (setting == null) {
                throw new IllegalArgumentException("setting not registered: " + networkName);
            }

            return setting;
        }

        public static class Setting {
            private final VrOptions option;
            private final String networkName;
            private final Supplier<Object> originalValue;

            private boolean valueSet;
            private Object value;

            // For float options
            private boolean valueMinSet, valueMaxSet;
            private float valueMin, valueMax;

            public Setting(VrOptions option, String networkName, Supplier<Object> originalValue) {
                this.option = option;
                this.networkName = networkName;
                this.originalValue = originalValue;
            }

            private void checkFloat() {
                if (this.option.getType() != OptionType.LIMITED_FLOAT) {
                    throw new IllegalArgumentException("not a float option: " + this.option);
                }
            }

            public boolean isFloat() {
                return this.option.getType() == OptionType.LIMITED_FLOAT;
            }

            public Object getOriginalValue() {
                return this.originalValue.get();
            }

            public boolean isValueOverridden() {
                return this.valueSet;
            }

            public Object getValue() {
                Object val;
                if (this.valueSet) {
                    val = this.value;
                } else {
                    val = this.originalValue.get();
                }

                if (val instanceof Integer) {
                    val = Math.clamp(((Number) val).intValue(), (int) getValueMin(), (int) getValueMax());
                } else if (val instanceof Float) {
                    val = Math.clamp(((Number) val).floatValue(), getValueMin(), getValueMax());
                }

                return val;
            }

            public boolean getBoolean() {
                Object val = getValue();
                return val instanceof Boolean && (boolean) val;
            }

            public int getInt() {
                Object val = getValue();
                return val instanceof Number ? ((Number) val).intValue() : 0;
            }

            public float getFloat() {
                Object val = getValue();
                return val instanceof Number ? ((Number) val).floatValue() : 0;
            }

            public String getString() {
                Object val = getValue();
                return val instanceof String ? val.toString() : "";
            }

            public void setValue(Object value) {
                this.value = value;
                this.valueSet = true;
            }

            public void resetValue() {
                this.valueSet = false;
            }

            public boolean isValueMinOverridden() {
                checkFloat();
                return this.valueMinSet;
            }

            public float getValueMin() {
                checkFloat();
                if (this.valueMinSet) {
                    return this.valueMin;
                } else {
                    return Float.MIN_VALUE;
                }
            }

            public void setValueMin(float valueMin) {
                checkFloat();
                this.valueMin = valueMin;
                this.valueMinSet = true;
            }

            public void resetValueMin() {
                checkFloat();
                this.valueMinSet = false;
            }

            public boolean isValueMaxOverridden() {
                checkFloat();
                return this.valueMaxSet;
            }

            public float getValueMax() {
                checkFloat();
                if (this.valueMaxSet) {
                    return this.valueMax;
                } else {
                    return Float.MAX_VALUE;
                }
            }

            public void setValueMax(float valueMax) {
                checkFloat();
                this.valueMax = valueMax;
                this.valueMaxSet = true;
            }

            public void resetValueMax() {
                checkFloat();
                this.valueMaxSet = false;
            }
        }
    }
}

