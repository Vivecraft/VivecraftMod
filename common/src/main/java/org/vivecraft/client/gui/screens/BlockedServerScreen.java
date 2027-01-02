package org.vivecraft.client.gui.screens;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineLabel;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class BlockedServerScreen extends Screen {

    private final Screen lastScreen;
    private final String server;
    private final Runnable onContinue;
    private MultiLineLabel message;

    public BlockedServerScreen(Screen lastScreen, String server, Runnable onContinue) {
        super(Component.translatable("vivecraft.messages.blocklist.title"));
        this.lastScreen = lastScreen;
        this.server = server;
        this.onContinue = onContinue;
    }

    protected void init() {

        this.addRenderableWidget(Button.builder(Component.translatable("gui.back"), (p) ->
                Minecraft.getInstance().gui.setScreen(this.lastScreen))
            .pos(this.width / 2 + 5, this.height - 32)
            .size(150, 20)
            .build());
        this.addRenderableWidget(
            Button.builder(Component.translatable("vivecraft.gui.continueWithout"), p -> this.onContinue.run())
                .pos(this.width / 2 - 155, this.height - 32)
                .size(150, 20)
                .build());
        this.message = MultiLineLabel.create(this.font,
            Component.translatable("vivecraft.messages.blocklist", this.server), 360);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);

        graphics.centeredText(this.font, this.title, this.width / 2, 15, 0xFFFFFFFF);
        this.message.visitLines(TextAlignment.CENTER, this.width / 2, 120,
            this.minecraft.font.lineHeight, graphics.textRenderer());
    }
}
