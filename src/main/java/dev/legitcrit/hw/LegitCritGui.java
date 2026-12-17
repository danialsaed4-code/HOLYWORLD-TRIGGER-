package dev.legitcrit.hw;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class LegitCritGui extends Screen {

    private static final Identifier AVATAR =
            Identifier.of("legitcrithw", "textures/gui/kartawal_icon.png");

    private static final int BG = 0xE6101014;
    private static final int PANEL = 0xE61A1A20;
    private static final int PANEL_LIGHT = 0xE624242C;
    private static final int ACCENT = 0xFFFFFFFF;
    private static final int ACCENT_OFF = 0xFF555560;
    private static final int TEXT = 0xFFE0E0E8;
    private static final int TEXT_DIM = 0xFF888890;

    private static boolean contextOpen = false;
    private static boolean triggerOn = true;
    private static boolean critOnlyOn = true;
    private static boolean neuroOn = false;

    public LegitCritGui() {
        super(Text.literal("KartawaL"));
    }

    private int wx() { return this.width / 2 - 190; }
    private int wy() { return this.height / 2 - 110; }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);

        int x = wx(), y = wy(), w = 380, h = 220;

        // Основное окно
        ctx.fill(x, y, x + w, y + h, BG);

        // Левая панель
        ctx.fill(x, y, x + 100, y + h, PANEL);

        // Аватар + название
        ctx.drawTexture(RenderLayer::getGuiTextured, AVATAR, x + 10, y + 10, 0f, 0f, 24, 24, 24, 24);
        ctx.drawText(this.textRenderer, "KartawaL", x + 40, y + 18, ACCENT, false);

        // Вкладки слева
        int tabY = y + 50;
        drawTab(ctx, x + 6, tabY, "Trigger Bot", triggerOn, mouseX, mouseY);

        // Правая панель
        int rx = x + 110;
        ctx.drawText(this.textRenderer, "Trigger Bot Settings", rx, y + 14, TEXT_DIM, false);

        // Переключатель Trigger
        drawToggle(ctx, rx, y + 36, 220, "Trigger Bot", triggerOn);

        // Подменю по правому клику
        if (contextOpen) {
            int cx = x - 110, cy = y + 50;
            ctx.fill(cx, cy, cx + 100, cy + 120, PANEL_LIGHT);

            drawMenuItem(ctx, cx + 6, cy + 8, "Trigger Bot", triggerOn);
            drawMenuItem(ctx, cx + 6, cy + 36, "Только криты", critOnlyOn);
            drawMenuItem(ctx, cx + 6, cy + 64, "Нейро тригер", neuroOn);
        }

        // Окно команды записи при включённом нейро
        if (neuroOn) {
            int nx = x, ny = y + h + 8;
            ctx.fill(nx, ny, nx + 300, ny + 60, PANEL);
            ctx.drawText(this.textRenderer, "Нейро тригер — запись профиля", nx + 8, ny + 8, TEXT, false);
            ctx.drawText(this.textRenderer, "/replay record  — начать запись", nx + 8, ny + 24, TEXT_DIM, false);
            ctx.drawText(this.textRenderer, "/replay stop    — остановить", nx + 8, ny + 40, TEXT_DIM, false);
        }

        super.render(ctx, mouseX, mouseY, delta);
    }

    private void drawTab(DrawContext ctx, int x, int y, String label, boolean on, int mx, int my) {
        boolean hover = inRect(mx, my, x, y, 88, 26);
        int color = on ? ACCENT : ACCENT_OFF;
        if (hover) color = on ? 0xFFFFFFFF : 0xFF777780;
        ctx.fill(x, y, x + 88, y + 26, on ? 0xFFFFFFFF : 0xFF2A2A30);
        ctx.drawText(this.textRenderer, label, x + 8, y + 9, on ? 0xFF101014 : TEXT_DIM, false);
    }

    private void drawToggle(DrawContext ctx, int x, int y, int w, String label, boolean on) {
        ctx.fill(x, y, x + w, y + 24, PANEL_LIGHT);
        ctx.drawText(this.textRenderer, label, x + 8, y + 8, TEXT, false);
        int swX = x + w - 40, swY = y + 4;
        ctx.fill(swX, swY, swX + 32, swY + 16, on ? 0xFF4CAF50 : 0xFF555560);
        int knobX = on ? swX + 16 : swX + 2;
        ctx.fill(knobX, swY + 2, knobX + 12, swY + 14, 0xFFFFFFFF);
    }

    private void drawMenuItem(DrawContext ctx, int x, int y, String label, boolean on) {
        ctx.drawText(this.textRenderer, label, x, y, on ? ACCENT : TEXT_DIM, false);
    }

    private boolean inRect(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int x = wx(), y = wy();

        // Клик по вкладке Trigger Bot
        if (inRect((int) mouseX, (int) mouseY, x + 6, y + 50, 88, 26)) {
            if (button == 1) {
                contextOpen = !contextOpen;
            } else {
                triggerOn = !triggerOn;
                Config.get().triggerEnabled = triggerOn;
                Config.save();
            }
            return true;
        }

        // Клик по переключателю
        if (inRect((int) mouseX, (int) mouseY, x + 110, y + 36, 220, 24)) {
            triggerOn = !triggerOn;
            Config.get().triggerEnabled = triggerOn;
            Config.save();
            return true;
        }

        // Клик по пунктам подменю
        if (contextOpen) {
            int cx = x - 110, cy = y + 50;
            if (inRect((int) mouseX, (int) mouseY, cx, cy + 0, 100, 26)) {
                triggerOn = !triggerOn;
                Config.get().triggerEnabled = triggerOn;
                Config.save();
                return true;
            }
            if (inRect((int) mouseX, (int) mouseY, cx, cy + 28, 100, 26)) {
                critOnlyOn = !critOnlyOn;
                Config.get().critOnly = critOnlyOn;
                Config.save();
                return true;
            }
            if (inRect((int) mouseX, (int) mouseY, cx, cy + 56, 100, 26)) {
                neuroOn = !neuroOn;
                return true;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
