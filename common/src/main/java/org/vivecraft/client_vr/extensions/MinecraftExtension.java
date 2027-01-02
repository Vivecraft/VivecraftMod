package org.vivecraft.client_vr.extensions;

import net.minecraft.client.InputType;

import javax.annotation.Nullable;

public interface MinecraftExtension {

    /**
     * returns the partialTick when running and the pausePartialTick when paused
     */
    float vivecraft$getPartialTick();

    /**
     * overrides the LastInputType with the given InputType, set to {@code null} to not override
     */
    void vivecraft$setLastInputTypeOverride(@Nullable InputType inputTypeOverride);
}
