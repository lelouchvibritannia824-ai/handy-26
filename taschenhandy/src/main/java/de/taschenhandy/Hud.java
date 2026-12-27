package de.taschenhandy;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.Locale;

public final class Hud {
    private Hud() {}

    /** Oben links: Titel, Fortschritt und Restzeit. */
    private static void nowPlaying(GuiGraphics g, Minecraft mc) {
        long length = Math.max(1, Music.length()), played = Math.max(0, Math.min(length, Music.played()));
        String title = mc.font.plainSubstrByWidth(Music.label(Music.playing), 132);
        long rest = (length - played) / 1000;
        g.fill(4, 4, 150, 38, 0xC0121212);
        g.fill(9, 9, 13, 13, 0xFF1DB954);
        g.drawString(mc.font, title, 16, 7, 0xFFFFFFFF, false);
        g.fill(9, 20, 145, 23, 0xFF535353);
        g.fill(9, 20, 9 + (int) (136 * played / length), 23, 0xFF1DB954);
        g.drawString(mc.font, String.format(Locale.ROOT, "%d:%02d", played / 60000, played / 1000 % 60), 9, 27, 0xFFB3B3B3, false);
        String left = String.format(Locale.ROOT, "-%d:%02d", rest / 60, rest % 60);
        g.drawString(mc.font, left, 145 - mc.font.width(left), 27, 0xFFB3B3B3, false);
    }

    /** Abgerundetes Gehaeuse mit ausgespartem Sucher. */
    private static void ring(GuiGraphics g, int x0, int y0, int x1, int y1, int[] hole, int round, int color) {
        for (int y = y0; y < y1; ) {
            int edge = Math.min(y - y0, y1 - 1 - y), inset = 0;
            if (edge < round) {
                double d = round - edge - 0.5;
                inset = round - (int) Math.sqrt(Math.max(0, round * round - d * d));
            }
            boolean open = y >= hole[1] && y < hole[1] + hole[3];
            int next = y + 1; // gerade Teile in einem Stueck zeichnen
            if (edge >= round) {
                next = y1 - round;
                if (y < hole[1]) next = Math.min(next, hole[1]);
                else if (open) next = Math.min(next, hole[1] + hole[3]);
                next = Math.max(next, y + 1);
            }
            if (open) {
                g.fill(x0 + inset, y, hole[0], next, color);
                g.fill(hole[0] + hole[2], y, x1 - inset, next, color);
            } else g.fill(x0 + inset, y, x1 - inset, next, color);
            y = next;
        }
    }

    /** Eine Stange von der Hand bis in die Klammer am unteren Rand des Handys. */
    private static void stick(GuiGraphics g, Minecraft mc, int w, int h, int left, int right, int bottom) {
        float[] a = Phone3D.stick[0], b = Phone3D.stick[1];
        if (a == null || b == null) return;
        double k = h / 2.0 / Math.tan(Math.toRadians(mc.options.fov().get() / Handy.zoom) / 2);
        double ax = w / 2.0 + a[0] * k, ay = h / 2.0 - a[1] * k, bx = w / 2.0 + b[0] * k, by = h / 2.0 - b[1] * k;
        if (by - ay < 1 || ay >= bottom) return;
        int r = Math.max(2, h / 140);
        int ex = (int) Math.max(left + 6 * r, Math.min(right - 6 * r, ax + (bx - ax) * (bottom - ay) / (by - ay)));
        int steps = (int) Math.max(1, Math.max(Math.abs(ex - ax), bottom - ay));
        for (int i = 0; i <= steps; i++) {
            int x = (int) (ax + (ex - ax) * i / steps), y = (int) (ay + (bottom - ay) * i / steps);
            g.fill(x - r, y - r, x + r, y + r, 0xFF52525B);
            g.fill(x - r, y - r, x - r / 2, y + r, 0xFF71717A); // Glanzkante
        }
        g.fill(ex - 2 * r, bottom, ex + 2 * r, bottom + 2 * r, 0xFF3F3F46); // Gelenk
        g.fill(ex - 6 * r, bottom - r, ex + 6 * r, bottom + r / 2, 0xFF18181B); // Schiene
        g.fill(ex - 6 * r, bottom - 3 * r, ex - 5 * r, bottom - r, 0xFF18181B); // Backen
        g.fill(ex + 5 * r, bottom - 3 * r, ex + 6 * r, bottom - r, 0xFF18181B);
    }

    /** Knopf mit Schatten, heller Kante oben und dunkler unten. */
    private static void knob(GuiGraphics g, int x0, int y0, int x1, int y1, int color, boolean down) {
        int d = Math.max(2, (x1 - x0) / 5);
        if (!down) g.fill(x0 + d, y0 + d, x1 + d, y1 + d, 0x90000000);
        else { x0 += d / 2; x1 += d / 2; y0 += d / 2; y1 += d / 2; }
        g.fill(x0, y0, x1, y1, color);
        g.fill(x0, y0, x1, y0 + d / 2 + 1, 0x80FFFFFF);
        g.fill(x0, y1 - d, x1, y1, 0x60000000);
        g.fill(x1 - d / 2 - 1, y0, x1, y1, 0x40000000);
    }

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (Music.active() && Handy.mode != Handy.Mode.CAMERA && (mc.screen == null || mc.screen instanceof PhoneScreen))
            nowPlaying(g, mc);
        if (mc.screen != null) return;
        int w = g.guiWidth(), h = g.guiHeight();
        if (Handy.mode == Handy.Mode.CAMERA) {
            // Gehaeuse wie Phone3D.camera: 1.008 Einheiten = Bildschirmhoehe
            float bw = Handy.tall ? 0.27f : 0.56f, bh = Handy.tall ? 0.40f : 0.31f, bt = 0.045f;
            float u = h / 1.008f, cx = w / 2f, cy = h / 2f + 0.03f * u;
            int left = Math.round(cx - bw * u), right = Math.round(cx + bw * u);
            int top = Math.round(cy - bh * u), bottom = Math.round(cy + bh * u);
            if (!mc.options.getCameraType().isFirstPerson()) {
                int x0 = Math.round(cx + (-bw + bt) * u), x1 = Math.round(cx + (bw - 2 * bt) * u);
                int y0 = Math.round(cy - (bh - bt) * u), y1 = Math.round(cy + (bh - bt) * u);
                g.fill(left, top, right, y0, 0xFF1E1E20);
                g.fill(left, y1, right, bottom, 0xFF1E1E20);
                g.fill(left, y0, x0, y1, 0xFF1E1E20);
                g.fill(x1, y0, right, y1, 0xFF1E1E20);
                // Innenkanten in die Tiefe: Rueckseite ist um 0.72/0.75 kleiner
                int bx0 = Math.round(cx + (x0 - cx) * 0.96f), bx1 = Math.round(cx + (x1 - cx) * 0.96f);
                int by0 = Math.round(h / 2f + (y0 - h / 2f) * 0.96f), by1 = Math.round(h / 2f + (y1 - h / 2f) * 0.96f);
                if (by0 > y0) g.fill(x0, y0, x1, by0, 0xFF29292C);
                if (by1 < y1) g.fill(x0, by1, x1, y1, 0xFF121214);
                if (bx0 > x0) g.fill(x0, y0, bx0, y1, 0xFF121214);
                if (bx1 < x1) g.fill(bx1, y0, x1, y1, 0xFF121214);
                int my = Math.round(cy);
                boolean down = System.currentTimeMillis() - Phone3D.pressed < 160;
                knob(g, Math.round(cx + (bw - 0.07f) * u), my - Math.round(0.035f * u), Math.round(cx + (bw - 0.02f) * u),
                        my + Math.round(0.035f * u), Handy.videoMode ? 0xFFEF4444 : 0xFFD4D4D8, down);
                knob(g, left + Math.round(0.008f * u), my - Math.round(0.025f * u), left + Math.round(0.037f * u),
                        my + Math.round(0.025f * u), Handy.videoMode ? 0xFFEF4444 : 0xFFF4F4F5, false);
                knob(g, Math.round(cx + (bw - 0.2f) * u), top - Math.round(0.018f * u), Math.round(cx + (bw - 0.1f) * u), top,
                        0xFF9CA3AF, false);
                if (mc.options.getCameraType() == net.minecraft.client.CameraType.THIRD_PERSON_FRONT)
                    stick(g, mc, w, h, left, right, bottom);
                // FOTO / VIDEO auf dem Gehaeuse
                int ly = Math.round(cy + (bh - bt / 2) * u) - 4;
                g.drawCenteredString(mc.font, L.t("FOTO", "PHOTO"), Math.round(cx - 0.07f * u), ly, Handy.videoMode ? 0xFFA1A1AA : 0xFFFDE047);
                g.drawCenteredString(mc.font, "VIDEO", Math.round(cx + 0.07f * u), ly, Handy.videoMode ? 0xFFFDE047 : 0xFFA1A1AA);
            }
            // Sucherecken
            for (int x : new int[]{20, w - 50}) g.fill(x, 20, x + 30, 22, 0xFFFFFFFF);
            for (int x : new int[]{20, w - 50}) g.fill(x, h - 52, x + 30, h - 50, 0xFFFFFFFF);
            for (int x : new int[]{20, w - 22}) g.fill(x, 20, x + 2, 50, 0xFFFFFFFF);
            for (int x : new int[]{20, w - 22}) g.fill(x, h - 80, x + 2, h - 50, 0xFFFFFFFF);
            String shot = TaschenhandyClient.photo.isUnbound() ? L.t("Mittelklick", "Middle click")
                    : TaschenhandyClient.photo.getTranslatedKeyMessage().getString();
            String[][] keys = {{shot, L.t("Ausloesen", "Shoot")}, {L.t("Linksklick", "Left"), L.t("Modus", "Mode")},
                    {L.t("Rad", "Wheel"), String.format(Locale.GERMANY, "%.1fx", Handy.zoom)},
                    {TaschenhandyClient.rotate.getTranslatedKeyMessage().getString(), L.t("Drehen", "Rotate")}, {"F5", "Selfie"}};
            int total = 0;
            for (String[] k : keys) total += mc.font.width(k[0]) + mc.font.width(k[1]) + 18;
            int x = (w - total) / 2, y = Math.max(4, top - 18);
            g.fill(x - 5, y - 2, x + total, y + 13, 0xC0101012);
            for (String[] k : keys) {
                int kw = mc.font.width(k[0]);
                g.fill(x - 2, y, x + kw + 2, y + 11, 0xFFE4E4E7);
                g.drawString(mc.font, k[0], x, y + 2, 0xFF18181B, false);
                g.drawString(mc.font, k[1], x + kw + 5, y + 2, 0xFFFFFFFF, false);
                x += kw + mc.font.width(k[1]) + 18;
            }
            if (Video.recording()) g.drawCenteredString(mc.font, "REC", w / 2, 22, 0xFFEF4444);
        } else if (Handy.mode == Handy.Mode.CLOSED && Net.call != null && Net.call.incoming()) {
            g.drawCenteredString(mc.font, L.t("Anruf von ", "Call from ") + Net.call.name() + L.t(" - Z druecken", " - press Z"), w / 2, 12, 0xFFFDE047);
        }
    }
}
