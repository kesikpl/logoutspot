package pl.logoutspot;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class MenuScreen extends Screen {
    public MenuScreen() { super(Component.literal("Logout Spot")); }

    @Override
    protected void init() {
        int x = width / 2 - 100, y = height / 2 - 70;
        button(x, y, toggleText(), b -> {
            LogoutSpot.enabled = !LogoutSpot.enabled;
            b.setMessage(Component.literal(toggleText()));
        });
        button(x, y + 24, colorText(), b -> {
            LogoutSpot.color = (LogoutSpot.color + 1) % LogoutSpot.COLORS.length;
            b.setMessage(Component.literal(colorText()));
        });
        button(x, y + 48, "Wyczyść znaczniki", b -> LogoutSpot.clear());
    }

    private void button(int x, int y, String text, Button.OnPress action) {
        addRenderableWidget(Button.builder(Component.literal(text), action).bounds(x, y, 200, 20).build());
    }

    private String toggleText() { return "Mod: " + (LogoutSpot.enabled ? "włączony" : "wyłączony"); }
    private String colorText() { return "Kolor: " + LogoutSpot.COLOR_NAMES[LogoutSpot.color]; }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        int cx = width / 2, top = height / 2 - 100;
        g.fill(cx - 130, top, cx + 130, top + 210, 0xE0151822);
        g.fill(cx - 130, top, cx + 130, top + 3, 0xFF8B5CF6);
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, "LOGOUT SPOT", cx, top + 12, 0xFFFFFFFF);
        int y = top + 110;
        if (LogoutSpot.spots.isEmpty()) g.drawCenteredString(font, "Brak wylogowań", cx, y, 0xFF9CA3AF);
        for (LogoutSpot.Spot s : LogoutSpot.spots.values().stream().skip(Math.max(0, LogoutSpot.spots.size() - 7)).toList()) {
            g.drawCenteredString(font, s.text(), cx, y, 0xFFE5E7EB);
            y += 12;
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
