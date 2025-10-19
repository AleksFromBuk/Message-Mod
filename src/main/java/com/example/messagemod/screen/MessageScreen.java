package com.example.messagemod.screen;

import com.example.messagemod.MessageModClient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Простой экран: поле ввода + две кнопки.
 * Mojmap GUI: Screen, GuiGraphics, EditBox, Button.
 */
public class MessageScreen extends Screen {
    private EditBox messageField;

    public MessageScreen() {
        super(Component.translatable("screen.messagemod.message_title"));
    }

    @Override
    protected void init() {
        int w = 300, h = 20;
        int x = this.width / 2 - w / 2;
        int y = this.height / 2 - 30;

        messageField = new EditBox(this.font, x, y, w, h, Component.translatable("text.messagemod.enter_message"));
        messageField.setMaxLength(256);
        this.addRenderableWidget(messageField);
        this.setInitialFocus(messageField);

        Button sendBtn = Button.builder(
                Component.translatable("button.messagemod.send"),
                b -> {
                    String raw = messageField.getValue();
                    String txt = raw == null ? "" : raw.trim();
                    if (!txt.isEmpty()) {
                        if (txt.length() > 256) txt = txt.substring(0, 256);
                        MessageModClient.sendMessageToServer(txt);
                        onClose();
                    }
                }).bounds(x, y + 28, 145, 20).build();

        Button cancelBtn = Button.builder(
                Component.translatable("button.messagemod.cancel"),
                b -> onClose()).bounds(x + 155, y + 28, 145, 20).build();

        this.addRenderableWidget(sendBtn);
        this.addRenderableWidget(cancelBtn);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        this.renderBackground(g, mouseX, mouseY, delta);
        super.render(g, mouseX, mouseY, delta);
        messageField.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(this.font, this.title, this.width / 2, this.height / 2 - 52, 0xFFFFFF);
    }

    @Override
    public boolean shouldCloseOnEsc() { return true; }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(null);
    }
}