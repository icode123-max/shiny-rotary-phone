package com.kaliclient;

import java.util.Random;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class KaliScreen extends Screen {
    public KaliScreen() { super(Text.literal("KALI CLIENT")); }

    @Override
    protected void init() {
        int i = 0;
        for (KaliClient.Mod m : KaliClient.Mod.values()) {
            addDrawableChild(ButtonWidget.builder(label(m), b -> {
                KaliClient.toggle(m);
                b.setMessage(label(m));
            }).dimensions(width / 2 - 155 + (i % 2) * 160, 60 + (i / 2) * 24, 150, 20).build());
            i++;
        }
    }

    private static Text label(KaliClient.Mod m) {
        return Text.literal(m.name().replace('_', ' ') + (m.on ? ": ON" : ": OFF"));
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        boolean day = client.world != null && client.world.getTimeOfDay() % 24000 < 12500;
        ctx.fillGradient(0, 0, width, height, day ? 0xFF4A90D9 : 0xFF05060F, day ? 0xFFBFE3FF : 0xFF2A0A18);
        long t = System.currentTimeMillis();
        if (!day) {
            Random r = new Random(7);
            for (int i = 0; i < 160; i++) {
                int x = r.nextInt(width), y = r.nextInt(height);
                int a = 120 + (int) (100 * Math.abs(Math.sin(t / 700.0 + i)));
                ctx.fill(x, y, x + 1, y + 1, (a << 24) | 0xFFFFFF);
            }
        }
        // Sun or crescent moon
        disc(ctx, width - 40, 40, 16, day ? 0xFFFFDD44 : 0xFFEDEDF5);
        if (!day) disc(ctx, width - 33, 35, 14, 0xFF07070F);
        // Christmas lights
        int[] colors = {0xFFFF2400, 0xFF22DD55, 0xFFFFCC00, 0xFF3399FF};
        for (int x = 0, i = 0; x < width; x += 16, i++) {
            int y = 6 + (int) (6 * Math.abs(Math.sin(x / 40.0)));
            ctx.fill(x, y, x + 16, y + 1, 0xFF1B3A1B);
            boolean lit = (t / 400 + i) % 3 != 0;
            ctx.fill(x + 6, y + 1, x + 10, y + 7, lit ? colors[i % 4] : 0xFF444444);
        }
        ctx.drawCenteredTextWithShadow(textRenderer, "KALI CLIENT", width / 2, 30, 0xFFFF2400);
        if (!KaliClient.allowed())
            ctx.drawCenteredTextWithShadow(textRenderer, "Modules run in singleplayer only", width / 2, 43, 0xFFFFFFFF);
    }

    private static void disc(DrawContext ctx, int cx, int cy, int rad, int color) {
        for (int dy = -rad; dy <= rad; dy++) {
            int dx = (int) Math.sqrt(rad * rad - dy * dy);
            ctx.fill(cx - dx, cy + dy, cx + dx, cy + dy + 1, color);
        }
    }

    @Override
    public boolean shouldPause() { return false; }
}
