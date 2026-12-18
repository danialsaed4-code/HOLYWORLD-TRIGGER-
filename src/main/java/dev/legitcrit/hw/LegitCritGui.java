// Java 21, LegitCritGui.java, Fabric 1.21.4 (yarn 1.21.4+build.1), client
// Only the look and the input handling changed. Every action calls the same code as the old screen.
package dev.legitcrit.hw;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class LegitCritGui extends Screen {

    private static final Identifier AVATAR =
            Identifier.of("legitcrithw", "textures/gui/kartawal_icon.png");

    // Layout in window units; the whole window is scaled to fit the screen.
    private static final int W = 400;
    private static final int H = 250;
    private static final int SIDE = 112;
    private static final int RX = SIDE + 16;          // content left
    private static final int RW = W - RX - 14;        // content width
    private static final int ROW_H = 22;
    private static final int ROW_STEP = 26;
    private static final int ROWS_Y = 42;
    private static final int ROWS_VISIBLE = (H - ROWS_Y - 8) / ROW_STEP;

    private static boolean contextOpen = false;
    private static boolean modeNeuro = false; // false = Только криты, true = Нейро тригер
    private static int activeTab = 0;
    private static ReplayProfile pendingProfile = null;
    private static int profileScroll = 0;

    // Window placement, kept while the game runs. NaN = centered, 0 = default scale.
    private static float menuX = Float.NaN;
    private static float menuY = Float.NaN;
    private static float menuScale = 0f;

    private String profileName = "";
    private boolean nameFocused = false;
    private boolean dragging = false;
    private int resizeEdges = 0;
    private double grabX, grabY;
    private float startX, startY, startW, startH;

    public LegitCritGui() {
        super(Text.literal("KartawaL"));
    }

    // ---- window placement ----

    private float maxScale() {
        return Math.min((width - 4f) / W, (height - 4f) / H);
    }

    private float scale() {
        return Math.min(menuScale > 0 ? menuScale : 1f, maxScale());
    }

    private float left() {
        float free = Math.max(0, width - W * scale());
        return Float.isNaN(menuX) ? free / 2 : Math.max(0, Math.min(free, menuX));
    }

    private float top() {
        float free = Math.max(0, height - H * scale());
        return Float.isNaN(menuY) ? free / 2 : Math.max(0, Math.min(free, menuY));
    }

    // ---- state helpers (same conditions as the old refreshWidgets) ----

    private boolean neuro() {
        return modeNeuro && activeTab == 0;
    }

    private boolean canStart() {
        return neuro() && !Recorder.isRecording() && pendingProfile == null;
    }

    private boolean canStop() {
        return neuro() && Recorder.isRecording();
    }

    private boolean canSave() {
        return neuro() && !Recorder.isRecording() && pendingProfile != null;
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

    private static boolean inside(double px, double py, int x, int y, int w, int h) {
        return px >= x && px < x + w && py >= y && py < y + h;
    }

    // ---- layout of the controls ----

    private static final int TAB_X = 8, TAB_W = SIDE - 16, TAB_H = 28;
    private static final int TAB0_Y = 62, TAB1_Y = 96;
    private static final int MODE_X = 8, MODE_W = SIDE - 16, MODE_H = 26;
    private static final int MODE0_Y = 156, MODE1_Y = 186;
    private static final int TOGGLE_Y = 40, TOGGLE_H = 32;
    private static final int BTN_Y = 142, BTN_W = (RW - 10) / 2, BTN_H = 26;
    private static final int FIELD_Y = 174, FIELD_H = 24;

    // ---- render ----

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta); // background (and blur) once

        float s = scale();
        float lx = left();
        float ly = top();
        double mx = (mouseX - lx) / s;
        double my = (mouseY - ly) / s;

        var m = ctx.getMatrices();
        m.push();
        m.translate(lx, ly, 0f);
        m.scale(s, s, 1f);

        GuiDraw.rect(ctx, -2, -2, W + 4, H + 4, 15, 0x16DCE8FF);
        GuiDraw.rect(ctx, 0, 0, W, H, 13, GuiDraw.PANEL);
        ctx.fillGradient(13, 1, W - 13, 46, 0x16FFFFFF, 0x00FFFFFF);
        ctx.fill(SIDE, 0, SIDE + 1, H, GuiDraw.LINE);

        // Sidebar: avatar, name, tabs
        ctx.drawTexture(RenderLayer::getGuiTextured, AVATAR, 10, 9, 0f, 0f, 36, 36, 36, 36);
        GuiDraw.text(ctx, "KartawaL", 54, 19, 16, true, GuiDraw.TEXT);

        tab(ctx, TAB0_Y, "Trigger Bot", activeTab == 0, mx, my);
        tab(ctx, TAB1_Y, "Профили", activeTab == 1, mx, my);

        if (contextOpen) {
            GuiDraw.text(ctx, "Режим", MODE_X + 2, MODE0_Y - 15, 9, true, GuiDraw.DIM);
            modeItem(ctx, MODE0_Y, "Только криты", !modeNeuro, mx, my);
            modeItem(ctx, MODE1_Y, "Нейро тригер", modeNeuro, mx, my);
        }

        if (activeTab == 0) {
            renderTriggerTab(ctx, mx, my);
        } else {
            renderProfilesTab(ctx, mx, my);
        }
        m.pop();
    }

    private void tab(DrawContext ctx, int y, String label, boolean active, double mx, double my) {
        boolean hover = inside(mx, my, TAB_X, y, TAB_W, TAB_H);
        if (active) {
            GuiDraw.ice(ctx, TAB_X, y, TAB_W, TAB_H, 8);
        } else {
            GuiDraw.rect(ctx, TAB_X, y, TAB_W, TAB_H, 8, hover ? GuiDraw.CARD_HOVER : GuiDraw.CARD);
        }
        GuiDraw.text(ctx, label, TAB_X + 11, y + 8, 12, true,
                active ? GuiDraw.DARK : (hover ? GuiDraw.TEXT : GuiDraw.DIM));
    }

    private void modeItem(DrawContext ctx, int y, String label, boolean active, double mx, double my) {
        boolean hover = inside(mx, my, MODE_X, y, MODE_W, MODE_H);
        if (active) {
            GuiDraw.ice(ctx, MODE_X, y, MODE_W, MODE_H, 7);
        } else {
            GuiDraw.rect(ctx, MODE_X, y, MODE_W, MODE_H, 7, hover ? GuiDraw.CARD_HOVER : GuiDraw.CARD);
        }
        GuiDraw.text(ctx, label, MODE_X + 10, y + 8, 10, true,
                active ? GuiDraw.DARK : (hover ? GuiDraw.TEXT : GuiDraw.DIM));
    }

    private void button(DrawContext ctx, int x, int y, int w, String label, boolean primary, double mx, double my) {
        boolean hover = inside(mx, my, x, y, w, BTN_H);
        if (primary) {
            GuiDraw.ice(ctx, x, y, w, BTN_H, 7);
        } else {
            GuiDraw.rect(ctx, x, y, w, BTN_H, 7, hover ? GuiDraw.CARD_HOVER : GuiDraw.CARD);
        }
        int tx = x + (w - GuiDraw.width(label, 11, true)) / 2;
        GuiDraw.text(ctx, label, tx, y + 8, 11, true, primary ? GuiDraw.DARK : GuiDraw.TEXT);
    }

    private void renderTriggerTab(DrawContext ctx, double mx, double my) {
        GuiDraw.text(ctx, "Trigger Bot Settings", RX, 16, 11, true, GuiDraw.DIM);

        boolean on = Config.get().triggerEnabled;
        boolean hover = inside(mx, my, RX, TOGGLE_Y, RW, TOGGLE_H);
        GuiDraw.rect(ctx, RX, TOGGLE_Y, RW, TOGGLE_H, 8, hover ? GuiDraw.CARD_HOVER : GuiDraw.CARD);
        GuiDraw.text(ctx, "Trigger Bot", RX + 12, TOGGLE_Y + 10, 12, true, GuiDraw.TEXT);
        int sx = RX + RW - 50;
        int sy = TOGGLE_Y + 7;
        if (on) GuiDraw.ice(ctx, sx, sy, 38, 18, 9);
        else GuiDraw.rect(ctx, sx, sy, 38, 18, 9, 0xFF2C3037);
        GuiDraw.rect(ctx, on ? sx + 22 : sx + 2, sy + 2, 14, 14, 7, on ? GuiDraw.DARK : 0xFFB8BFCB);

        String modeText = modeNeuro ? "Режим: Нейро тригер" : "Режим: Только криты";
        GuiDraw.text(ctx, modeText, RX, 86, 12, true, GuiDraw.TEXT);

        if (modeNeuro) {
            String prof = ProfileManager.getActiveName();
            String line = prof != null ? ("Профиль: " + prof) : "Профиль: не выбран";
            GuiDraw.text(ctx, GuiDraw.fit(line, 10, true, RW), RX, 106, 10, true, GuiDraw.DIM);
            if (pendingProfile != null) {
                GuiDraw.text(ctx, String.format(Locale.ROOT, "Записано: intervals=%d reactions=%d",
                        pendingProfile.intervals.length, pendingProfile.reactions.length),
                        RX, 122, 9, true, GuiDraw.DIM);
            }
        }

        if (canStart()) button(ctx, RX, BTN_Y, BTN_W, "Начать запись", true, mx, my);
        if (canStop()) button(ctx, RX, BTN_Y, BTN_W, "Закончить", true, mx, my);
        if (canSave()) {
            button(ctx, RX + BTN_W + 10, BTN_Y, BTN_W, "Сохранить", true, mx, my);
            int fx = RX + BTN_W + 10;
            GuiDraw.rect(ctx, fx, FIELD_Y, BTN_W, FIELD_H, 7, nameFocused ? GuiDraw.ICE_BOTTOM : GuiDraw.LINE);
            GuiDraw.rect(ctx, fx + 1, FIELD_Y + 1, BTN_W - 2, FIELD_H - 2, 6, 0xFF0D0F12);
            if (profileName.isEmpty() && !nameFocused) {
                GuiDraw.text(ctx, "Имя профиля", fx + 8, FIELD_Y + 7, 10, true, GuiDraw.DIM);
            } else {
                boolean caret = nameFocused && (Util.getMeasuringTimeMs() / 500) % 2 == 0;
                String shown = GuiDraw.fit(profileName + (caret ? "_" : ""), 10, true, BTN_W - 16);
                GuiDraw.text(ctx, shown, fx + 8, FIELD_Y + 7, 10, true, GuiDraw.TEXT);
            }
        }
    }

    private void renderProfilesTab(DrawContext ctx, double mx, double my) {
        GuiDraw.text(ctx, "Сохранённые профили", RX, 16, 11, true, GuiDraw.DIM);
        Map<String, ReplayProfile> all = ProfileManager.loadAll();
        List<String> names = new ArrayList<>(all.keySet());
        profileScroll = Math.max(0, Math.min(profileScroll, Math.max(0, names.size() - ROWS_VISIBLE)));

        for (int i = 0; i < ROWS_VISIBLE && profileScroll + i < names.size(); i++) {
            String name = names.get(profileScroll + i);
            ReplayProfile p = all.get(name);
            boolean active = name.equals(ProfileManager.getActiveName());
            int y = ROWS_Y + i * ROW_STEP;
            boolean hover = inside(mx, my, RX, y, RW, ROW_H);
            if (active) GuiDraw.ice(ctx, RX, y, RW, ROW_H, 7);
            else GuiDraw.rect(ctx, RX, y, RW, ROW_H, 7, hover ? GuiDraw.CARD_HOVER : GuiDraw.CARD);

            int fg = active ? GuiDraw.DARK : GuiDraw.TEXT;
            GuiDraw.text(ctx, GuiDraw.fit(name, 11, true, 118), RX + 10, y + 6, 11, true, fg);
            GuiDraw.text(ctx, String.format(Locale.ROOT, "%.0fms | %d", p.meanInterval, p.samples),
                    RX + 136, y + 7, 9, true, active ? 0xFF3A4350 : GuiDraw.DIM);

            int dx = RX + RW - 24;
            boolean hoverDel = inside(mx, my, dx, y + 4, 14, 14);
            GuiDraw.rect(ctx, dx, y + 4, 14, 14, 5, hoverDel ? 0xFFD9505F : 0xFF4A2A30);
            GuiDraw.text(ctx, "X", dx + 4, y + 6, 9, true, 0xFFFFFFFF);
        }
        if (names.size() > ROWS_VISIBLE) {
            String more = (profileScroll + 1) + "-" + Math.min(names.size(), profileScroll + ROWS_VISIBLE) + " / " + names.size();
            GuiDraw.text(ctx, more, RX + RW - GuiDraw.width(more, 9, true), 17, 9, true, GuiDraw.DIM);
        }
    }

    // ---- input ----

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        float s = scale();
        float lx = left();
        float ly = top();

        if (button == 0) {
            startX = lx;
            startY = ly;
            startW = W * s;
            startH = H * s;
            resizeEdges = Resize.edges(mouseX, mouseY, startX, startY, startW, startH);
            if (resizeEdges != 0) {
                grabX = mouseX - ((resizeEdges & Resize.RIGHT) != 0 ? startX + startW : startX);
                grabY = mouseY - ((resizeEdges & Resize.BOTTOM) != 0 ? startY + startH : startY);
                return true;
            }
        }

        double mx = (mouseX - lx) / s;
        double my = (mouseY - ly) / s;
        nameFocused = false;
        if (!inside(mx, my, 0, 0, W, H)) return super.mouseClicked(mouseX, mouseY, button);

        // Вкладка Trigger Bot
        if (inside(mx, my, TAB_X, TAB0_Y, TAB_W, TAB_H)) {
            if (button == 1) {
                contextOpen = !contextOpen;
            } else {
                if (activeTab != 0) {
                    activeTab = 0;
                } else {
                    boolean now = !Config.get().triggerEnabled;
                    Config.get().triggerEnabled = now;
                    Config.save();
                }
            }
            return true;
        }

        // Вкладка Профили
        if (inside(mx, my, TAB_X, TAB1_Y, TAB_W, TAB_H)) {
            activeTab = 1;
            return true;
        }

        // Подменю: Только криты / Нейро тригер
        if (contextOpen) {
            if (inside(mx, my, MODE_X, MODE0_Y, MODE_W, MODE_H)) {
                modeNeuro = false;
                applyMode();
                return true;
            }
            if (inside(mx, my, MODE_X, MODE1_Y, MODE_W, MODE_H)) {
                modeNeuro = true;
                applyMode();
                return true;
            }
        }

        if (button == 0 && activeTab == 0) {
            // Переключатель справа
            if (inside(mx, my, RX, TOGGLE_Y, RW, TOGGLE_H)) {
                boolean now = !Config.get().triggerEnabled;
                Config.get().triggerEnabled = now;
                Config.save();
                return true;
            }
            if (canStart() && inside(mx, my, RX, BTN_Y, BTN_W, BTN_H)) {
                Recorder.start();
                Config.get().triggerEnabled = false;
                Config.save();
                this.close();
                return true;
            }
            if (canStop() && inside(mx, my, RX, BTN_Y, BTN_W, BTN_H)) {
                pendingProfile = Recorder.stop();
                return true;
            }
            int fx = RX + BTN_W + 10;
            if (canSave() && inside(mx, my, fx, BTN_Y, BTN_W, BTN_H)) {
                if (pendingProfile != null) {
                    String name = profileName.trim();
                    if (name.isEmpty()) name = "profile_" + System.currentTimeMillis();
                    ProfileManager.save(name, pendingProfile);
                    pendingProfile = null;
                    profileName = "";
                    ProfileManager.setActive(name);
                    modeNeuro = true; // после сохранения включаем нейро
                }
                return true;
            }
            if (canSave() && inside(mx, my, fx, FIELD_Y, BTN_W, FIELD_H)) {
                nameFocused = true;
                return true;
            }
        }

        // Клик по профилю / кнопка удаления
        if (button == 0 && activeTab == 1) {
            List<String> names = new ArrayList<>(ProfileManager.loadAll().keySet());
            for (int i = 0; i < ROWS_VISIBLE && profileScroll + i < names.size(); i++) {
                String name = names.get(profileScroll + i);
                int y = ROWS_Y + i * ROW_STEP;
                if (inside(mx, my, RX + RW - 24, y + 4, 14, 14)) {
                    ProfileManager.delete(name);
                    return true;
                }
                if (inside(mx, my, RX, y, RW, ROW_H)) {
                    ProfileManager.setActive(name);
                    pendingProfile = null;
                    modeNeuro = true;
                    applyMode();
                    return true;
                }
            }
        }

        // Перетаскивание за верхнюю полосу
        if (button == 0 && inside(mx, my, 0, 0, W, 52)) {
            dragging = true;
            grabX = mouseX - startX;
            grabY = mouseY - startY;
            return true;
        }
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (resizeEdges != 0) {
            Resize.Result r = Resize.apply(resizeEdges, mouseX - grabX, mouseY - grabY,
                    startX, startY, startW, startH, W, H, 0.5f, maxScale());
            menuScale = r.scale();
            menuX = r.x();
            menuY = r.y();
            return true;
        }
        if (dragging) {
            menuX = (float) (mouseX - grabX);
            menuY = (float) (mouseY - grabY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        boolean used = dragging || resizeEdges != 0;
        dragging = false;
        resizeEdges = 0;
        return used || super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (activeTab == 1) {
            profileScroll = Math.max(0, profileScroll - (int) Math.signum(verticalAmount));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (nameFocused && canSave()) {
            if (keyCode == 259) { // GLFW_KEY_BACKSPACE
                if (!profileName.isEmpty()) profileName = profileName.substring(0, profileName.length() - 1);
                return true;
            }
            if (keyCode == 257 || keyCode == 335) { // Enter
                nameFocused = false;
                return true;
            }
            if (keyCode == 86 && Screen.hasControlDown()) { // Ctrl+V
                String clip = this.client.keyboard.getClipboard();
                for (char c : clip.toCharArray()) charTyped(c, 0);
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (nameFocused && canSave() && chr >= 32 && chr != 127 && profileName.length() < 32) {
            profileName += chr;
            return true;
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
