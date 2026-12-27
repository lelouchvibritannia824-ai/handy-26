package de.taschenhandy;

import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;

/** Das Handy als 3D-Koerper in der Hand. 100 Einheiten = Bildschirmbreite, y nach unten. */
public final class Phone3D {
    private static final Identifier WHITE = Identifier.fromNamespaceAndPath("taschenhandy", "textures/white.png");
    private static final int FULL = 0xF000F0;

    // Lage in der Hand, hier bei Bedarf nachjustieren
    private static final float X = 0.36f, Y = -0.20f, Z = -0.72f, SIZE = 0.0024f;

    private Phone3D() {}

    public static void firstPerson(PoseStack pose, SubmitNodeCollector out, int light, HumanoidArm arm) {
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        pose.pushPose();
        pose.translate(side * X, Y, Z);
        pose.mulPose(Axis.YP.rotationDegrees(-10 * side));
        pose.mulPose(Axis.XP.rotationDegrees(-8));
        model(pose, out, light, true);
        pose.popPose();
    }

    /** Am Spielermodell, nach translateToHand (y zeigt den Arm entlang, -z nach vorne). */
    /** Hand und Stick-Ende als x/z, y/z aus Sicht der Kamera. */
    public static final float[][] stick = new float[2][];

    private static float[] view(PoseStack pose, float along) {
        var p = pose.last().pose().transformPosition(new org.joml.Vector3f(0, along, -0.06f));
        new org.joml.Quaternionf(Minecraft.getInstance().gameRenderer.getMainCamera().rotation()).conjugate().transform(p);
        return p.z < -0.05f ? new float[]{p.x / -p.z, p.y / -p.z} : null;
    }

    public static void thirdPerson(PoseStack pose, SubmitNodeCollector out, int light, HumanoidArm arm, int mode, boolean own) {
        boolean camera = mode != Others.HOLD;
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        if (mode == Others.SELFIE) {
            if (own) { // das eigene Handy ist der Rahmen auf dem Bildschirm: Stick-Ende merken
                stick[0] = view(pose, 0.6f);
                stick[1] = view(pose, 1.6f);
                return;
            }
            // Stange bis in die Halterung, die Klammer umfasst das Handy von unten und an den Seiten
            box(pose, out, -0.02f, 0.6f, -0.08f, 0.02f, 1.56f, -0.04f, 0xFF71717A, light);
            box(pose, out, -0.155f, 1.545f, -0.09f, 0.155f, 1.565f, -0.03f, 0xFF18181B, light);
            for (float jaw : new float[]{-0.155f, 0.136f})
                box(pose, out, jaw, 1.545f, -0.09f, jaw + 0.019f, 1.61f, -0.03f, 0xFF18181B, light);
            pose.pushPose();
            pose.translate(0, 1.565f, -0.06f);
            pose.mulPose(Axis.XP.rotationDegrees(-90)); // Bildschirm zeigt zum Spieler
            pose.mulPose(Axis.YP.rotationDegrees(180));
            model(pose, out, light, false);
            pose.popPose();
            return;
        }
        pose.pushPose();
        pose.translate(camera ? side * 0.28f : side * -0.05f, 0.70f, camera ? -0.14f : -0.19f);
        if (!camera) pose.mulPose(Axis.XP.rotationDegrees(-74)); // Bildschirm zeigt zum Gesicht
        pose.mulPose(Axis.YP.rotationDegrees(180));
        if (camera) {
            pose.mulPose(Axis.ZP.rotationDegrees(90));
            // quer gehalten: Gehaeuse mit Linse
            pose.scale(SIZE, -SIZE, SIZE);
            pose.translate(-Phone.W / 2f, -Phone.H / 2f, 0);
            box(pose, out, -6, -6, -12, Phone.W + 6, Phone.H + 6, 0, 0xFF3F3F46, light);
            box(pose, out, 62, 6, -20, 92, 40, -12, 0xFF18181B, light);
            quad(pose, out, WHITE, 2, 2, Phone.W - 2, Phone.H - 2, 0.2f, 0xFF60A5FA, FULL);
        } else {
            model(pose, out, light, own);
        }
        pose.popPose();
    }

    /** Weisse Ohrstoepsel links und rechts am Kopf (Einheiten: Bloecke). */
    public static void airpods(PoseStack pose, SubmitNodeCollector out, int light) {
        for (int side : new int[]{-1, 1}) {
            float a = side * 0.282f, b = side * 0.325f, x0 = Math.min(a, b), x1 = Math.max(a, b);
            box(pose, out, x0, -0.235f, -0.035f, x1, -0.175f, 0.035f, 0xFFFFFFFF, light);
            box(pose, out, x0, -0.175f, -0.035f, x1, -0.075f, -0.005f, 0xFFF4F4F5, light);
        }
    }

    public static long pressed; // Zeit des letzten Ausloesens

    /** Kamera vor den Augen. Gleichmaessig selbst schattiert, damit das Weltlicht sie nicht fleckig macht. */
    public static void camera(PoseStack pose, SubmitNodeCollector out, int light) {
        pose.pushPose();
        pose.translate(0, -0.03f, -0.72f);
        float w = Handy.tall ? 0.27f : 0.56f, h = Handy.tall ? 0.40f : 0.31f, t = 0.045f;
        solid(pose, out, -w, h - t, -0.03f, w, h, 0, 0x2A2A2E);
        solid(pose, out, -w, -h, -0.03f, w, -h + t, 0, 0x2A2A2E);
        solid(pose, out, -w, -h + t, -0.03f, -w + t, h - t, 0, 0x2A2A2E);
        solid(pose, out, w - 2 * t, -h + t, -0.03f, w, h - t, 0, 0x2A2A2E);
        boolean down = System.currentTimeMillis() - pressed < 160;
        float push = down ? 0.006f : 0.022f;
        // Ausloeser: Sockel, Ring und Kappe uebereinander
        solid(pose, out, w - 0.075f, -0.045f, 0, w - 0.015f, 0.045f, 0.006f, 0x52525B);
        solid(pose, out, w - 0.068f, -0.035f, 0.006f, w - 0.022f, 0.035f, 0.006f + push, 0xF4F4F5);
        solid(pose, out, w - 0.058f, -0.022f, 0.006f + push, w - 0.032f, 0.022f, 0.012f + push, Handy.videoMode ? 0xEF4444 : 0xD4D4D8);
        solid(pose, out, -w + 0.006f, -0.03f, 0, -w + 0.039f, 0.03f, 0.006f, 0x52525B);
        solid(pose, out, -w + 0.011f, -0.022f, 0.006f, -w + 0.034f, 0.022f, 0.022f, Handy.videoMode ? 0xEF4444 : 0xF4F4F5);
        solid(pose, out, w - 0.2f, h, -0.025f, w - 0.1f, h + 0.02f, -0.005f, 0x9CA3AF); // Taste oben
        // FOTO / VIDEO sitzen auf dem Gehaeuse und bewegen sich mit
        label(pose, out, L.t("FOTO", "PHOTO"), -0.07f, -h + t / 2, Handy.videoMode ? 0xFFA1A1AA : 0xFFFDE047);
        label(pose, out, "VIDEO", 0.07f, -h + t / 2, Handy.videoMode ? 0xFFFDE047 : 0xFFA1A1AA);
        pose.popPose();
    }

    private static void label(PoseStack pose, SubmitNodeCollector out, String text, float x, float y, int color) {
        pose.pushPose();
        pose.translate(x, y, 0.002f);
        pose.scale(0.0028f, -0.0028f, 0.0028f);
        out.submitText(pose, -Minecraft.getInstance().font.width(text) / 2f, -4, Component.literal(text).getVisualOrderText(),
                false, Font.DisplayMode.NORMAL, FULL, color, 0, 0);
        pose.popPose();
    }

    /** Quader mit fester Schattierung: vorne normal, oben heller, Seiten und unten dunkler. */
    private static void solid(PoseStack pose, SubmitNodeCollector out,
                              float x0, float y0, float z0, float x1, float y1, float z1, int rgb) {
        float[][][] faces = {
                {{x0, y0, z1}, {x0, y1, z1}, {x1, y1, z1}, {x1, y0, z1}, {1.0f}},
                {{x0, y0, z0}, {x0, y1, z0}, {x0, y1, z1}, {x0, y0, z1}, {0.6f}},
                {{x1, y0, z1}, {x1, y1, z1}, {x1, y1, z0}, {x1, y0, z0}, {0.6f}},
                {{x0, y0, z0}, {x0, y0, z1}, {x1, y0, z1}, {x1, y0, z0}, {0.45f}},
                {{x0, y1, z1}, {x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {1.35f}},
        };
        out.submitCustomGeometry(pose, RenderTypes.entityCutoutNoCull(WHITE), (p, v) -> {
            for (float[][] f : faces) {
                int r = Math.min(255, (int) ((rgb >> 16 & 255) * f[4][0])), g = Math.min(255, (int) ((rgb >> 8 & 255) * f[4][0])),
                        b = Math.min(255, (int) ((rgb & 255) * f[4][0]));
                for (int i = 0; i < 4; i++)
                    vertex(v, p, f[i][0], f[i][1], f[i][2], 0, 0, 0xFF000000 | r << 16 | g << 8 | b, FULL, 0, 1, 0);
            }
        });
    }

    private static void model(PoseStack pose, SubmitNodeCollector out, int light, boolean own) {
        pose.pushPose();
        int sw = own ? Phone.sw() : Phone.W, sh = own ? Phone.sh() : Phone.H;
        pose.scale(SIZE, -SIZE, SIZE);
        pose.translate(-sw / 2f, -sh / 2f, 0);

        // Gehaeuse, Seitentaste
        box(pose, out, -6, -6, -12, sw + 6, sh + 6, 0, 0xFF3F3F46, light);
        box(pose, out, sw + 6, 30, -9, sw + 9, 62, -3, 0xFF71717A, light);
        // Kamera auf der Rueckseite
        box(pose, out, 62, 6, -16, 92, 40, -12, 0xFF18181B, light);
        // schwarzer Rand vorne
        quad(pose, out, WHITE, -4, -4, sw + 4, sh + 4, 0.1f, 0xFF09090B, FULL);

        if (!own) { // fremde Handys zeigen nur den Startbildschirm, nie Chats
            quad(pose, out, WHITE, 0, 0, Phone.W, Phone.H, 0.2f, 0xFF1E293B, FULL);
            quad(pose, out, WHITE, 0, 0, Phone.W, 14, 0.3f, 0xFF312E81, FULL);
            for (int i = 0; i < Phone.APP_COLORS.length; i++) {
                int x = 5 + (i % 3) * 32, y = 16 + (i / 3) * 30;
                quad(pose, out, WHITE, x, y, x + 26, y + 26, 0.4f, Phone.APP_COLORS[i], FULL);
            }
            pose.popPose();
            return;
        }
        Phone.draw(new Canvas() {
            float z = 0.2f; // jede Ebene minimal weiter vorne

            public void rect(int x, int y, int w, int h, int color) {
                quad(pose, out, WHITE, x, y, x + w, y + h, z += 0.04f, color, FULL);
            }

            public void text(String s, int x, int y, int color) {
                pose.pushPose();
                pose.translate(0, 0, z += 0.04f);
                out.submitText(pose, x, y, Component.literal(s).getVisualOrderText(), false,
                        Font.DisplayMode.NORMAL, FULL, color, 0, 0);
                pose.popPose();
            }

            public void image(Identifier id, int x, int y, int w, int h) {
                quad(pose, out, id, x, y, x + w, y + h, z += 0.04f, 0xFFFFFFFF, FULL);
            }
        });
        pose.popPose();
    }

    private static void quad(PoseStack pose, SubmitNodeCollector out, Identifier tex,
                             float x0, float y0, float x1, float y1, float z, int color, int light) {
        out.submitCustomGeometry(pose, RenderTypes.entityCutoutNoCull(tex), (p, v) -> {
            vertex(v, p, x0, y0, z, 0, 0, color, light, 0, -1, 0);
            vertex(v, p, x0, y1, z, 0, 1, color, light, 0, -1, 0);
            vertex(v, p, x1, y1, z, 1, 1, color, light, 0, -1, 0);
            vertex(v, p, x1, y0, z, 1, 0, color, light, 0, -1, 0);
        });
    }

    private static void box(PoseStack pose, SubmitNodeCollector out,
                            float x0, float y0, float z0, float x1, float y1, float z1, int color, int light) {
        float[][][] faces = {
                {{x0, y0, z1}, {x0, y1, z1}, {x1, y1, z1}, {x1, y0, z1}, {0, 0, 1}},
                {{x1, y0, z0}, {x1, y1, z0}, {x0, y1, z0}, {x0, y0, z0}, {0, 0, -1}},
                {{x0, y0, z0}, {x0, y1, z0}, {x0, y1, z1}, {x0, y0, z1}, {-1, 0, 0}},
                {{x1, y0, z1}, {x1, y1, z1}, {x1, y1, z0}, {x1, y0, z0}, {1, 0, 0}},
                {{x0, y0, z0}, {x0, y0, z1}, {x1, y0, z1}, {x1, y0, z0}, {0, -1, 0}},
                {{x0, y1, z1}, {x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {0, 1, 0}},
        };
        out.submitCustomGeometry(pose, RenderTypes.entityCutoutNoCull(WHITE), (p, v) -> {
            for (float[][] f : faces) {
                for (int i = 0; i < 4; i++) {
                    vertex(v, p, f[i][0], f[i][1], f[i][2], 0, 0, color, light, f[4][0], f[4][1], f[4][2]);
                }
            }
        });
    }

    private static void vertex(VertexConsumer v, PoseStack.Pose p, float x, float y, float z,
                               float u, float w, int color, int light, float nx, float ny, float nz) {
        v.addVertex(p, x, y, z).setColor(color).setUv(u, w).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light).setNormal(p, nx, ny, nz);
    }
}
