package dev.legitcrit.hw;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.client.gui.widget.ButtonWidget;

public class LegitCritGui extends Screen {

    public LegitCritGui() {
        super(Text.literal("LegitCrit HW"));
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int cy = this.height / 2;

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("Trigger: " + (Config.get().triggerEnabled ? "ON" : "OFF")),
                btn -> {
                    Config.get().triggerEnabled = !Config.get().triggerEnabled;
                    Config.save();
                    this.clearAndInit();
                }).dimensions(cx - 100, cy - 40, 200, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("Crit-only: " + (Config.get().critOnly ? "ON" : "OFF")),
                btn -> {
                    Config.get().critOnly = !Config.get().critOnly;
                    Config.save();
                    this.clearAndInit();
                }).dimensions(cx - 100, cy - 15, 200, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("HUD: " + (Config.get().hud ? "ON" : "OFF")),
                btn -> {
                    Config.get().hud = !Config.get().hud;
                    Config.save();
                    this.clearAndInit();
                }).dimensions(cx - 100, cy + 10, 200, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("Close"),
                btn -> this.close())
                .dimensions(cx - 100, cy + 45, 200, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, this.height / 2 - 70, 0xFFFFFF);
        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
