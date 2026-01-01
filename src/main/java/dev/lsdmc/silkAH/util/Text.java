package dev.lsdmc.silkAH.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

import java.text.DecimalFormat;

public final class Text {
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final DecimalFormat MONEY = new DecimalFormat("#,##0.00");

    private Text() {}

    public static Component mm(String mini) {
        return MM.deserialize(mini);
    }

    public static String money(double amount) {
        return MONEY.format(amount);
    }

    public static String pretty(org.bukkit.Material m) {
        if (m == null) return "";
        String[] parts = m.name().toLowerCase().split("_");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1)).append(' ');
        }
        return sb.toString().trim();
    }
}
