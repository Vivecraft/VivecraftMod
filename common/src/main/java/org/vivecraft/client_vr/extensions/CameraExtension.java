package org.vivecraft.client_vr.extensions;

import net.minecraft.client.renderer.state.level.CameraRenderState;

public interface CameraExtension {

    /**
     * extracts just the position, rotation and projection of the camera
     */
    void vivecraft$extractBasicRenderState(CameraRenderState cameraState);
}
