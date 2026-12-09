package org.vivecraft;

import com.mojang.blaze3d.pipeline.RenderTarget;
import dev.architectury.injectables.annotations.ExpectPlatform;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.FluidState;
import org.vivecraft.common.network.packet.c2s.VivecraftPayloadC2S;
import org.vivecraft.common.network.packet.s2c.VivecraftPayloadS2C;

public interface Xplat {
    /**
     * This must be a <b>public static</b> method. The platform-implemented solution must be placed under a
     * platform sub-package, with its class suffixed with {@code Impl}.
     * <p>
     * Example:<br>
     * Expect: net.examplemod.ExampleExpectPlatform#getConfigDirectory()<br>
     * Actual Fabric: net.examplemod.fabric.ExampleExpectPlatformImpl#getConfigDirectory()<br>
     * Actual Forge: net.examplemod.forge.ExampleExpectPlatformImpl#getConfigDirectory()<br>
     * <p>
     * <a href="https://plugins.jetbrains.com/plugin/16210-architectury">You should also get the IntelliJ plugin to help with @ExpectPlatform.</a>
     */

    /**
     * asks the mod loader to enable the stencil for the given RenderTarget
     *
     * @param renderTarget RenderTarget to enable the Stencil on
     * @return true if the mod loader enabled the stencil
     */
    @ExpectPlatform
    static boolean enableRenderTargetStencil(RenderTarget renderTarget) {
        return false;
    }

    /**
     * @return runtime name of the {@link BlockBehaviour#use} method
     */
    @ExpectPlatform
    static String getUseMethodName() {
        return "";
    }

    /**
     * gets the TextureAtlasSprites for the given FluidState
     *
     * @param level      level the fluid is in
     * @param pos        BlockPos of the fluid
     * @param fluidState State of the fluid
     * @return array of the textures of a fluid block
     */
    @ExpectPlatform
    static TextureAtlasSprite[] getFluidTextures(BlockAndTintGetter level, BlockPos pos, FluidState fluidState) {
        return new TextureAtlasSprite[]{};
    }

    /**
     * @param biome Biome to get the ClimateSettings from
     * @return ClimateSettings of the given Biome
     */
    @ExpectPlatform
    static Biome.ClimateSettings getBiomeClimateSettings(Biome biome) {
        throw new AssertionError();
    }

    /**
     * @param biome Biome to get the BiomeSpecialEffects from
     * @return BiomeSpecialEffects of the given Biome
     */
    @ExpectPlatform
    static BiomeSpecialEffects getBiomeEffects(Biome biome) {
        throw new AssertionError();
    }

    /**
     * modifies {@code baseRange} with any modifiers for the entity reach of the given ItemStack
     *
     * @param baseRange base item reach to start with
     * @param itemStack ItemStack to use the modifiers from
     * @param slot      slot where the item is in
     * @return modified range, if there are no changes then {@code baseRange} is returned
     */
    @ExpectPlatform
    static double getItemEntityReach(double baseRange, ItemStack itemStack, EquipmentSlot slot) {
        return 0;
    }

    /**
     * checks if the given position is reachable by the player
     *
     * @param player   player to check
     * @param blockPos position to check
     * @param padding  tolerance for the distance
     * @return if the player can reach teh give n position
     */
    @ExpectPlatform
    static boolean isReachable(Player player, BlockPos blockPos, float padding) {
        return true;
    }

    /**
     * wraps the given payload into the mod loader specific packet
     *
     * @param payload payload to wrap
     * @return ServerboundCustomPayloadPacket
     */
    @ExpectPlatform
    static Packet<?> getC2SPacket(VivecraftPayloadC2S payload) {
        throw new AssertionError();
    }

    /**
     * wraps the given payload into the mod loader specific packet
     *
     * @param payload payload to wrap
     * @return ClientboundCustomPayloadPacket
     */
    @ExpectPlatform
    static Packet<?> getS2CPacket(VivecraftPayloadS2C payload) {
        throw new AssertionError();
    }

    /**
     * checks if the given KeyMapping uses a key modifier to trigger
     *
     * @param keyMapping KeyMapping to check
     * @return true if a key modifier is used
     */
    @ExpectPlatform
    static boolean hasKeyModifier(KeyMapping keyMapping) {
        return false;
    }

    /**
     * gets the key modifier for the given KeyMapping
     *
     * @param keyMapping KeyMapping to check
     * @return one of the GLFW_MOD_X modifiers, or 0 if there is none
     */
    @ExpectPlatform
    static int getKeyModifier(KeyMapping keyMapping) {
        return 0;
    }

    /**
     * gets the key that corresponds to the key modifier for the given KeyMapping
     *
     * @param keyMapping KeyMapping to check
     * @return one of the GLFW_KEY_X keys, or GLFW_KEY_UNKNOWN if there is none
     */
    @ExpectPlatform
    static int getKeyModifierKey(KeyMapping keyMapping) {
        return -1;
    }

    /**
     * checks if the given player is a fake player, instead of an actual player
     *
     * @param player player to check
     * @return {@code true} when it is a fake player
     */
    @ExpectPlatform
    static boolean isFakePlayer(ServerPlayer player) {
        return false;
    }
}
