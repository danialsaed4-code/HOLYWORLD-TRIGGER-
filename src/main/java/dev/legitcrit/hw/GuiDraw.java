// Java 21, GuiDraw.java, Fabric 1.21.4 (yarn 1.21.4+build.1), client. Small drawing helpers for the KartawaL menu.
package dev.legitcrit.hw;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class GuiDraw {
    // Soft white with a faint icy blue, taken from the logo crystal.
    public static final int ICE_TOP = 0xFFFAFCFF;
    public static final int ICE_BOTTOM = 0xFFC4D8F2;
    public static final int PANEL = 0xF0101216;
    public static final int CARD = 0xFF181B20;
    public static final int CARD_HOVER = 0xFF21252C;
    public static final int LINE = 0xFF23272E;
    public static final int TEXT = 0xFFF2F6FC;
    public static final int DIM = 0xFF8D95A3;
    public static final int DARK = 0xFF101216;

    private static final Identifier SEMIBOLD = Identifier.of("legitcrithw", "semibold");
    private static final Identifier BOLD = Identifier.of("legitcrithw", "bold");

    public static int lerp(int a, int b, float t) {
        int out = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int x = (a >>> shift) & 0xFF;
            int y = (b >>> shift) & 0xFF;
            out |= (Math.round(x + (y - x) * t) & 0xFF) << shift;
        }
        return out;
    }

    private static int inset(int column, int w, int r) {
        int edge = Math.min(column, w - 1 - column);
        if (edge >= r) return 0;
        double dx = r - edge - 0.5;
        return (int) Math.round(r - Math.sqrt(r * r - dx * dx));
    }

    public static void rect(DrawContext ctx, int x, int y, int w, int h, int r, int color) {
        r = Math.min(r, Math.min(w, h) / 2);
        for (int i = 0; i < r; i++) {
            int in = inset(i, w, r);
            ctx.fill(x + i, y + in, x + i + 1, y + h - in, color);
            ctx.fill(x + w - 1 - i, y + in, x + w - i, y + h - in, color);
        }
        ctx.fill(x + r, y, x + w - r, y + h, color);
    }

    /** Rounded rect with a vertical gradient. */
    public static void vgradient(DrawContext ctx, int x, int y, int w, int h, int r, int top, int bottom) {
        r = Math.min(r, Math.min(w, h) / 2);
        for (int i = 0; i < r; i++) {
            int in = inset(i, w, r);
            int c1 = lerp(top, bottom, (float) in / h);
            int c2 = lerp(top, bottom, (float) (h - in) / h);
            ctx.fillGradient(x + i, y + in, x + i + 1, y + h - in, c1, c2);
            ctx.fillGradient(x + w - 1 - i, y + in, x + w - i, y + h - in, c1, c2);
        }
        ctx.fillGradient(x + r, y, x + w - r, y + h, top, bottom);
    }

    public static void ice(DrawContext ctx, int x, int y, int w, int h, int r) {
        vgradient(ctx, x, y, w, h, r, ICE_TOP, ICE_BOTTOM);
    }

    private static MutableText styled(String s, boolean bold) {
        Identifier font = bold ? BOLD : SEMIBOLD;
        return Text.literal(s).styled(style -> style.withFont(font));
    }

    public static int width(String s, float size, boolean bold) {
        TextRenderer tr = MinecraftClient.getInstance().textRenderer;
        return (int) Math.ceil(tr.getWidth(styled(s, bold)) * size / 10f);
    }

    /** size is the font height in the current coordinate space (the font itself is built at 10). */
    public static void text(DrawContext ctx, String s, int x, int y, float size, boolean bold, int color) {
        TextRenderer tr = MinecraftClient.getInstance().textRenderer;
        MatrixStack m = ctx.getMatrices();
        m.push();
        m.translate(x, y, 0f);
        m.scale(size / 10f, size / 10f, 1f);
        ctx.drawText(tr, styled(s, bold), 0, 0, color, false);
        m.pop();
    }

    public static String fit(String s, float size, boolean bold, int maxWidth) {
        if (width(s, size, bold) <= maxWidth) return s;
        while (s.length() > 1 && width(s + "...", size, bold) > maxWidth) s = s.substring(0, s.length() - 1);
        return s + "...";
    }
}
