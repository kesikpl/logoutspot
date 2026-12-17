package pl.logoutspot;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import org.lwjgl.glfw.GLFW;

import java.util.*;

public class LogoutSpot implements ClientModInitializer {
    public static boolean enabled = true;
    public static int color = 0;
    public static final ChatFormatting[] COLORS = {ChatFormatting.RED, ChatFormatting.YELLOW, ChatFormatting.GREEN, ChatFormatting.AQUA};
    public static final String[] COLOR_NAMES = {"Czerwony", "Żółty", "Zielony", "Błękitny"};

    record Seen(String name, double x, double y, double z, float hp, long tick) {}
    public record Spot(String name, float hp, long time, ArmorStand stand) {
        public String text() {
            long s = (System.currentTimeMillis() - time) / 1000;
            return name + " | " + Math.round(hp) + " HP | " + s / 60 + "m " + s % 60 + "s temu";
        }
    }

    private final Map<UUID, Seen> seen = new HashMap<>();
    public static final Map<UUID, Spot> spots = new LinkedHashMap<>();
    private ClientLevel level;
    private long tick;
    private int nextId = -1000;

    @Override
    public void onInitializeClient() {
        KeyMapping key = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "Logout Spot: menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT,
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath("logoutspot", "main"))));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.consumeClick()) mc.setScreen(new MenuScreen());
            update(mc);
        });
    }

    private void update(Minecraft mc) {
        if (mc.level != level) { level = mc.level; seen.clear(); spots.clear(); }
        if (level == null || mc.getConnection() == null) return;
        tick++;

        Set<UUID> online = new HashSet<>();
        mc.getConnection().getOnlinePlayers().forEach(p -> online.add(p.getProfile().id()));

        for (Player p : level.players()) {
            if (p != mc.player && online.contains(p.getUUID()))
                seen.put(p.getUUID(), new Seen(p.getGameProfile().name(), p.getX(), p.getY(), p.getZ(), p.getHealth(), tick));
        }

        seen.entrySet().removeIf(e -> {
            Seen s = e.getValue();
            if (!online.contains(e.getKey())) {
                if (enabled) add(e.getKey(), s);
                return true;
            }
            return tick - s.tick() > 20; // zniknął z zasięgu, ale dalej gra
        });

        spots.entrySet().removeIf(e -> {
            if (!online.contains(e.getKey())) return false;
            remove(e.getValue());
            return true;
        });

        for (Spot spot : spots.values()) {
            spot.stand().setCustomName(Component.literal(spot.text()).withStyle(COLORS[color]));
        }
    }

    private void add(UUID id, Seen s) {
        ArmorStand stand = new ArmorStand(level, s.x(), s.y(), s.z());
        stand.setId(nextId--);
        stand.setInvisible(true);
        stand.setNoGravity(true);
        stand.setCustomNameVisible(true);
        level.addEntity(stand);
        spots.put(id, new Spot(s.name(), s.hp(), System.currentTimeMillis(), stand));
    }

    private static void remove(Spot spot) {
        ((ClientLevel) spot.stand().level()).removeEntity(spot.stand().getId(), Entity.RemovalReason.DISCARDED);
    }

    public static void clear() {
        spots.values().forEach(LogoutSpot::remove);
        spots.clear();
    }
}
