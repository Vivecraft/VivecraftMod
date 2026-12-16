package org.vivecraft.mixin.client_vr.blaze3d.vulkan;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.backend.vulkan.VulkanDevice;
import com.mojang.renderpearl.backend.vulkan.VulkanPhysicalDevice;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.vivecraft.client_vr.extensions.vulkan.VulkanDeviceExtension;
import org.vivecraft.client_vr.extensions.vulkan.VulkanPhysicalDeviceExtension;

import java.util.Set;

@Mixin(VulkanDevice.class)
public class VulkanDeviceVRMixin implements VulkanDeviceExtension {

    @Unique
    private Set<String> vivecraft$availableDeviceExtensions;

    @WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanPhysicalDevice;close()V"))
    private void vivecraft$storeAvailableExtensions(VulkanPhysicalDevice instance, Operation<Void> original) {
        this.vivecraft$availableDeviceExtensions = ((VulkanPhysicalDeviceExtension) instance).vivecraft$getAvailableExtensions();
        original.call(instance);
    }

    @Override
    public Set<String> vivecraft$getAvailableDeviceExtensions() {
        return this.vivecraft$availableDeviceExtensions;
    }
}
