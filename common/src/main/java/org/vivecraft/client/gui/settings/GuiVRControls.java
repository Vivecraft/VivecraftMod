package org.vivecraft.client.gui.settings;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.TranslatableComponent;
import org.vivecraft.client.gui.framework.VROptionEntry;
import org.vivecraft.client.gui.framework.screens.GuiVROptionsBase;
import org.vivecraft.client_vr.settings.VRSettings;

public class GuiVRControls extends GuiVROptionsBase {
    private static final VROptionEntry[] CONTROLS_SETTINGS = new VROptionEntry[]{
        new VROptionEntry(VRSettings.VrOptions.DUMMY, true),
        new VROptionEntry(VRSettings.VrOptions.DUMMY, true),
        new VROptionEntry(VRSettings.VrOptions.DUMMY, true),
        new VROptionEntry(VRSettings.VrOptions.REVERSE_HANDS),
        new VROptionEntry(VRSettings.VrOptions.REVERSE_BOW),
        new VROptionEntry(VRSettings.VrOptions.SWAP_CONTROLS),
        new VROptionEntry(VRSettings.VrOptions.DUMMY, false),
        new VROptionEntry(VRSettings.VrOptions.INGAME_BINDINGS_IN_GUI),
        new VROptionEntry(VRSettings.VrOptions.ALLOW_ADVANCED_BINDINGS),
        new VROptionEntry(VRSettings.VrOptions.RIGHT_CLICK_DELAY),
        new VROptionEntry(VRSettings.VrOptions.AIM_DEVICE),
        new VROptionEntry(VRSettings.VrOptions.THIRDPERSON_ITEMTRANSFORMS),
        new VROptionEntry(VRSettings.VrOptions.THIRDPERSON_ITEMTRANSFORMS_CUSTOM)
    };

    public GuiVRControls(Screen lastScreen) {
        super(lastScreen);
    }

    @Override
    public void init() {
        this.vrTitle = "vivecraft.options.screen.controls";
        super.init(CONTROLS_SETTINGS, true);
        super.addDefaultButtons();
    }

    @Override
    public void render(PoseStack poseStack, int mouseX, int mouseY, float partialTick) {
        super.render(poseStack, mouseX, mouseY, partialTick);

        int middle = 240 / 2 - this.minecraft.font.lineHeight / 2 - 44;
        int lineHeight = this.minecraft.font.lineHeight + 3;

        drawCenteredString(poseStack, this.minecraft.font, new TranslatableComponent("vivecraft.messages.controls.1"),
            this.width / 2, middle - lineHeight, 0xFFFFFFFF);
        drawCenteredString(poseStack, this.minecraft.font, new TranslatableComponent("vivecraft.messages.controls.2"),
            this.width / 2, middle, 0xFFFFFFFF);
        drawCenteredString(poseStack, this.minecraft.font, new TranslatableComponent("vivecraft.messages.controls.3"),
            this.width / 2, middle + lineHeight, 0xFFFFFFFF);
    }
}
