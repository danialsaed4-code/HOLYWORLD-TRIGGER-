package dev.legitcrit.hw;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.Map;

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
    private static boolean modeNeuro = false; // false = Только криты, true = Нейро тригер
    private static int activeTab = 0;
    private static ReplayProfile pendingProfile = null;

    private TextFieldWidget nameField;
    private ButtonWidget startBtn, stopBtn, saveBtn;

    public LegitCritGui() {
        super(Text.literal("KartawaL"));
    }

    private int wx() { return this.width / 2 - 190; }
    private int wy() { return this.height / 2 - 110; }

    @Override
    protected void init() {
        super.init();
        int x = wx(), y = wy();
        int rx = x + 110;
        int by = y + 110;

        nameField = new TextFieldWidget(this.textRenderer, rx + 110, by + 28, 150, 16, Text.literal("Имя профиля"));
        nameField.setMaxLength(32);
        this.addDrawableChild(nameField);

        startBtn = ButtonWidget.builder(Text.literal("Начать запись"), b -> {
            Recorder.start();
            Config.get().triggerEnabled = false;
            Config.save();
            this.close();
        }).dimensions(rx, by + 4, 100, 18).build();
        this.addDrawableChild(startBtn);

        stopBtn = ButtonWidget.builder(Text.literal("Закончить"), b -> {
            pendingProfile = Recorder.stop();
            refreshWidgets();
        }).dimensions(rx, by + 4, 100, 18).build();
        this.addDrawableChild(stopBtn);

        saveBtn = ButtonWidget.builder(Text.literal("Сохранить"), b -> {
            if (pendingProfile != null) {
                String name = nameField.getText().trim();
                if (name.isEmpty()) name = "profile_" + System.currentTimeMillis();
                ProfileManager.save(name, pendingProfile);
                pendingProfile = null;
                nameField.setText("");
                ProfileManager.setActive(name);
                modeNeuro = true; // после сохранения включаем нейро
            }
            refreshWidgets();
        }).dimensions(rx + 110, by + 4, 100, 18).build();
        this.addDrawableChild(saveBtn);

        refreshWidgets();
    }

    private void refreshWidgets() {
        if (nameField == null) return;
        boolean rec = Recorder.isRecording();
        boolean neuro = modeNeuro && activeTab == 0;

        boolean canStart = neuro && !rec && pendingProfile == null;
        boolean canStop = neuro && rec;
        boolean canSave = neuro && !rec && pendingProfile != null;

        startBtn.visible = canStart;
        stopBtn.visible = canStop;
        saveBtn.visible = canSave;
        nameField.visible = canSave;
    }

    private void applyMode() {
        if (modeNeuro) {
            // Включаем нейро: если активного профиля нет — берём первый из списка.
            if (ProfileManager.getActiveName() == null) {
                Map<String, ReplayProfile> all = ProfileManager.loadAll();
                if (!all.isEmpty()) {
                    String first = all.keySet().iterator().next();
                    ProfileManager.setActive(first);
                }
            }
            if (ProfileManager.getActiveName() != null) {
                ProfileManager.setUsing(true);
            }
        } else {
            // Только криты — профиль отключаем.
            ProfileManager.clearActive();
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);

        int x = wx(), y = wy(), w = 380, h = 220;

        ctx.fill(x, y, x + w, y + h, BG);
        ctx.fill(x, y, x + 100, y + h, PANEL);

        ctx.drawTexture(RenderLayer::getGuiTextured, AVATAR, x + 10, y + 10, 0f, 0f, 24, 24, 24, 24);
        ctx.drawText(this.textRenderer, "KartawaL", x + 40, y + 18, ACCENT, false);

        drawTab(ctx, x + 6, y + 50, "Trigger Bot", activeTab == 0, mouseX, mouseY);
        drawTab(ctx, x + 6, y + 80, "Профили", activeTab == 1, mouseX, mouseY);

        int rx = x + 110;

        if (activeTab == 0) {
            ctx.drawText(this.textRenderer, "Trigger Bot Settings", rx, y + 14, TEXT_DIM, false);
            drawToggle(ctx, rx, y + 36, 220, "Trigger Bot", triggerOn);

            String modeText = modeNeuro ? "Режим: Нейро тригер" : "Режим: Только криты";
            ctx.drawText(this.textRenderer, modeText, rx, y + 68, TEXT, false);

            if (modeNeuro) {
                String prof = ProfileManager.getActiveName();
                ctx.drawText(this.textRenderer,
                        prof != null ? ("Профиль: " + prof) : "Профиль: не выбран",
                        rx, y + 84, TEXT_DIM, false);
                if (pendingProfile != null) {
                    ctx.drawText(this.textRenderer, String.format(
                            "Записано: intervals=%d reactions=%d",
                            pendingProfile.intervals.length, pendingProfile.reactions.length),
                            rx, y + 100, TEXT_DIM, false);
                }
            }
        } else {
            ctx.drawText(this.textRenderer, "Сохранённые профили", rx, y + 14, TEXT_DIM, false);
            Map<String, ReplayProfile> all = ProfileManager.loadAll();
            int i = 0;
            for (Map.Entry<String, ReplayProfile> e : all.entrySet()) {
                ReplayProfile p = e.getValue();
                boolean active = e.getKey().equals(ProfileManager.getActiveName());
                int color = active ? ACCENT : TEXT;
                int rowY = y + 34 + i * 18;
                ctx.drawText(this.textRenderer, (active ? "> " : "  ") + e.getKey(),
                        rx, rowY, color, false);
                ctx.drawText(this.textRenderer, String.format("%.0fms | %d",
                        p.meanInterval, p.samples), rx + 140, rowY, TEXT_DIM, false);

                int delX = rx + 250;
                int delY = rowY - 2;
                boolean hoverDel = inRect(mouseX, mouseY, delX, delY, 14, 14);
                ctx.fill(delX, delY, delX + 14, delY + 14, hoverDel ? 0xFFAA3333 : 0xFF442222);
                ctx.drawText(this.textRenderer, "X", delX + 4, delY + 2, 0xFFFFFFFF, false);
                i++;
            }
        }

        if (contextOpen) {
            int cx = x - 110, cy = y + 50;
            ctx.fill(cx, cy, cx + 110, cy + 80, PANEL_LIGHT);

            // Два взаимоисключающих пункта
            drawMenuItem(ctx, cx + 6, cy + 8, "Только криты", !modeNeuro);
            drawMenuItem(ctx, cx + 6, cy + 36, "Нейро тригер", modeNeuro);
        }

        super.render(ctx, mouseX, mouseY, delta);
    }

    private void drawTab(DrawContext ctx, int x, int y, String label, boolean active, int mx, int my) {
        boolean hover = inRect(mx, my, x, y, 88, 26);
        ctx.fill(x, y, x + 88, y + 26, active ? 0xFFFFFFFF : 0xFF2A2A30);
        ctx.drawText(this.textRenderer, label, x + 8, y + 9,
                active ? 0xFF101014 : (hover ? TEXT : TEXT_DIM), false);
    }

    private void drawToggle(DrawContext ctx, int x, int y, int w, String label, boolean on) {
        ctx.fill(x, y, x + w, y + 24, PANEL_LIGHT);
        ctx.drawText(this.textRenderer, label, x + 8, y + 8, TEXT, false);
        int swX = x + w - 40, swY = y + 4;
        ctx.fill(swX, swY, swX + 32, swY + 16, on ? 0xFF4CAF50 : 0xFF555560);
        int knobX = on ? swX + 16 : swX + 2;
        ctx.fill(knobX, swY + 2, knobX + 12, swY + 14, 0xFFFFFFFF);
    }

    private void drawMenuItem(DrawContext ctx, int x, int y, String label, boolean active) {
        ctx.drawText(this.textRenderer, (active ? "> " : "  ") + label, x, y,
                active ? ACCENT : TEXT_DIM, false);
    }

    private boolean inRect(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int x = wx(), y = wy();
        int rx = x + 110;

        // Вкладка Trigger Bot
        if (inRect((int) mouseX, (int) mouseY, x + 6, y + 50, 88, 26)) {
            if (button == 1) {
                contextOpen = !contextOpen;
            } else {
                if (activeTab != 0) {
                    activeTab = 0;
                } else {
                    triggerOn = !triggerOn;
                    Config.get().triggerEnabled = triggerOn;
                    Config.save();
                }
                refreshWidgets();
            }
            return true;
        }

        // Вкладка Профили
        if (inRect((int) mouseX, (int) mouseY, x + 6, y + 80, 88, 26)) {
            activeTab = 1;
            refreshWidgets();
            return true;
        }

        // Переключатель справа
        if (activeTab == 0 && inRect((int) mouseX, (int) mouseY, x + 110, y + 36, 220, 24)) {
            triggerOn = !triggerOn;
            Config.get().triggerEnabled = triggerOn;
            Config.save();
            return true;
        }

        // Клик по профилю / кнопка удаления
        if (activeTab == 1) {
            Map<String, ReplayProfile> all = ProfileManager.loadAll();
            int i = 0;
            for (String name : all.keySet()) {
                int rowY = y + 34 + i * 18;
                if (inRect((int) mouseX, (int) mouseY, rx, rowY - 2, 240, 18)) {
                    ProfileManager.setActive(name);
                    pendingProfile = null;
                    modeNeuro = true;
                    applyMode();
                    refreshWidgets();
                    return true;
                }
                if (inRect((int) mouseX, (int) mouseY, rx + 250, rowY - 2, 14, 14)) {
                    ProfileManager.delete(name);
                    refreshWidgets();
                    return true;
                }
                i++;
            }
        }

        // Подменю: Только криты / Нейро тригер
        if (contextOpen) {
            int cx = x - 110, cy = y + 50;
            if (inRect((int) mouseX, (int) mouseY, cx, cy, 110, 26)) {
                modeNeuro = false;
                applyMode();
                refreshWidgets();
                return true;
            }
            if (inRect((int) mouseX, (int) mouseY, cx, cy + 28, 110, 26)) {
                modeNeuro = true;
                applyMode();
                refreshWidgets();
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
