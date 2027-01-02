package org.vivecraft.mixin.client_vr.blaze3d.vulkan;

import com.google.common.collect.ImmutableSet;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.renderpearl.backend.vulkan.VulkanInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Group;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.vivecraft.client_vr.ClientDataHolderVR;
import org.vivecraft.client_vr.extensions.vulkan.VulkanInstanceExtension;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

@Mixin(VulkanInstance.class)
public class VulkanInstanceVRMixin implements VulkanInstanceExtension {

    @Unique
    private Set<String> vivecraft$availableExtensions;

    @Unique
    private int vivecraft$apiVersion;

    @Group(name = "vrInstanceExtensions", min = 1, max = 1)
    @ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanDebug;create(IZLjava/util/Set;Ljava/util/Set;)Lcom/mojang/renderpearl/backend/vulkan/VulkanDebug;"), index = 3, expect = 0, require = 0)
    private Set<String> vivecraft$vrInstanceExtensions(
        Set<String> enabledExtensions, @Local Set<String> availableExtensions)
    {
        this.vivecraft$addExtensions(enabledExtensions, availableExtensions);
        return enabledExtensions;
    }

    @Group(name = "vrInstanceExtensions", min = 1, max = 1)
    @ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanDebug;create(ILjava/util/Set;Ljava/util/Set;)Lcom/mojang/renderpearl/backend/vulkan/VulkanDebug;"), index = 2, expect = 0, require = 0)
    private Set<String> vivecraft$vrInstanceExtensions26_4_1(
        Set<String> enabledExtensions, @Local Set<String> availableExtensions)
    {
        this.vivecraft$addExtensions(enabledExtensions, availableExtensions);
        return enabledExtensions;
    }

    @Unique
    private void vivecraft$addExtensions(Set<String> enabledExtensions, Set<String> availableExtensions) {
        if (!ClientDataHolderVR.getInstance().vrSettings.requiredVulkanInstanceExtensions.isEmpty()) {
            // check that all extensions are supported before enabling anything
            String[] neededExtensions = ClientDataHolderVR.getInstance().vrSettings.requiredVulkanInstanceExtensions.split(
                " ");
            List<String> missingExtensions = new ArrayList<>();
            for (String extension : neededExtensions) {
                if (!availableExtensions.contains(extension)) {
                    missingExtensions.add(extension);
                }
            }
            if (missingExtensions.isEmpty()) {
                // all available, enable them
                enabledExtensions.addAll(Arrays.asList(neededExtensions));
            }
        }
        this.vivecraft$availableExtensions = ImmutableSet.copyOf(availableExtensions);
    }

    @ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = "Lorg/lwjgl/vulkan/VkApplicationInfo;apiVersion(I)Lorg/lwjgl/vulkan/VkApplicationInfo;"))
    private int vivecraft$captureApiVersion(int apiVersion) {
        if (!ClientDataHolderVR.getInstance().vrSettings.requiredVulkanMinAPIVersion.isEmpty()) {

            apiVersion = Math.max(apiVersion,
                Integer.parseInt(ClientDataHolderVR.getInstance().vrSettings.requiredVulkanMinAPIVersion));
        }

        this.vivecraft$apiVersion = apiVersion;
        return apiVersion;
    }

    @Override
    public Set<String> vivecraft$getAvailableExtensions() {
        return this.vivecraft$availableExtensions;
    }

    @Override
    public int vivecraft$getApiVersion() {
        return this.vivecraft$apiVersion;
    }
}
