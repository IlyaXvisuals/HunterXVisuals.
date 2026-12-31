package softpulse;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class Menu extends Screen {
    static final String[] TITLES = {"HUD", "Экран", "Эффекты", "Прочее"};
    // -1 is the FPS boost button
    static final int[][] GROUPS = {{0, 1, 2, 9, 10, 13, 25}, {3, 11, 12, 8, 16, 20, 21}, {4, 5, 15, 6, 7, 26}, {14, 18, 19, 17, 22, 23, 24}};
    static final int W = 96, ROW = 18;
    private int open = -1, popX, popY;

    Menu() { super(Component.literal("HunterXVisuals")); }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float delta) { }

    private int left(int col) { return width / 2 - (4 * W + 18) / 2 + col * (W + 6); }
    private int top() { return height / 2 - 66; }

    private static void round(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y, x + w - 2, y + h, color);
        g.fill(x, y + 2, x + 2, y + h - 2, color);
        g.fill(x + w - 2, y + 2, x + w, y + h - 2, color);
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static boolean color(int id) { return id == 14 || id == 15 || id == 18 || id == 19; }

    private int popH() {
        int n = SoftPulse.OPTIONS[open].length;
        return color(open) ? (n + 3) / 4 * 22 + 8 : n * ROW + 4;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        g.fill(0, 0, width, height, 0x60000000);
        g.drawCenteredString(font, "HunterXVisuals", width / 2, top() - 30, SoftPulse.accent());
        for (int c = 0; c < 4; c++) {
            int x = left(c), y = top();
            round(g, x, y - 16, W, 20 + GROUPS[c].length * ROW, 0xE01C1A26);
            g.drawCenteredString(font, TITLES[c], x + W / 2, y - 10, 0xFFECEEF4);
            for (int id : GROUPS[c]) {
                boolean on = id >= 0 && (id == 14 || id == 8 || id == 22 || SoftPulse.V[id] > 0);
                if (on) round(g, x + 3, y + 1, W - 6, ROW - 2, (SoftPulse.accent() & 0xFFFFFF) | 0x50000000);
                else if (open < 0 && in(mx, my, x, y, W, ROW)) round(g, x + 3, y + 1, W - 6, ROW - 2, 0x20FFFFFF);
                g.drawCenteredString(font, id < 0 ? "Буст FPS" : SoftPulse.NAMES[id], x + W / 2, y + 5,
                        on ? 0xFFFFFFFF : 0xFF9C99AE);
                y += ROW;
            }
        }
        g.drawCenteredString(font, "ЛКМ: вкл/выкл   ПКМ: выбрать вариант", width / 2, top() + 7 * ROW + 14, 0xFFB8B6C8);
        if (open >= 0 && color(open)) {
            int n = SoftPulse.OPTIONS[open].length;
            round(g, popX, popY, W, popH(), 0xFF2A2738);
            for (int i = 0; i < n; i++) {
                int x = popX + 5 + i % 4 * 22, y = popY + 5 + i / 4 * 22;
                int k = open == 14 ? i : i - 1;
                if (SoftPulse.V[open] == i) g.fill(x - 2, y - 2, x + 22, y + 22, 0xFFFFFFFF);
                round(g, x, y, 20, 20, k < 0 ? 0xFF55506A : SoftPulse.PALETTE[k]);
                if (k < 0) g.drawCenteredString(font, "×", x + 10, y + 6, 0xFFFFFFFF);
            }
        } else if (open >= 0) {
            String[] opts = SoftPulse.OPTIONS[open];
            round(g, popX, popY, W, opts.length * ROW + 4, 0xFF2A2738);
            for (int i = 0; i < opts.length; i++) {
                int y = popY + 2 + i * ROW;
                if (in(mx, my, popX, y, W, ROW)) round(g, popX + 3, y + 1, W - 6, ROW - 2, 0x30FFFFFF);
                g.drawCenteredString(font, opts[i], popX + W / 2, y + 5,
                        SoftPulse.V[open] == i ? SoftPulse.accent() : 0xFFECEEF4);
            }
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
        if (open >= 0) {
            if (in(e.x(), e.y(), popX, popY, W, popH())) {
                int i = color(open)
                        ? (int) Math.floor((e.y() - popY - 4) / 22) * 4 + Math.min(3, Math.max(0, (int) ((e.x() - popX - 4) / 22)))
                        : (int) Math.floor((e.y() - popY - 2) / ROW);
                if (i >= 0 && i < SoftPulse.OPTIONS[open].length) {
                    SoftPulse.V[open] = i;
                    SoftPulse.save();
                    if (open == 23) SoftPulse.boost();
                }
            }
            open = -1;
            return true;
        }
        for (int c = 0; c < 4; c++)
            for (int r = 0; r < GROUPS[c].length; r++) {
                if (!in(e.x(), e.y(), left(c), top() + r * ROW, W, ROW)) continue;
                int id = GROUPS[c][r];
                if (e.button() == 1) {
                    open = id;
                    popX = Math.min((int) e.x(), width - W - 2);
                    popY = Math.max(2, Math.min((int) e.y(), height - popH() - 2));
                } else {
                    SoftPulse.V[id] = (SoftPulse.V[id] + 1) % SoftPulse.OPTIONS[id].length;
                    SoftPulse.save();
                    if (id == 23) SoftPulse.boost();
                }
                return true;
            }
        return false;
    }
}
