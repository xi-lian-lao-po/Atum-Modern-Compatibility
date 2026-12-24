package com.hp.sandbound;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.StringRepresentable;

public enum God implements StringRepresentable {

    ANPUT("#46403F"),
    ANUBIS("#780162"),
    ATEM("#229F89"),
    GEB("#c65e00"),
    HORUS("#6e60e6"),
    ISIS("#b853c6"),
    MONTU("#893c2e"),
    NEPTHYS("#9703c9"),
    NUIT("#493e74"),
    OSIRIS("#31ab1c"),
    PTAH("#b39c05"),
    RA("#9d0d14"),
    SETH("#5a7F1a"),
    SHU("#a6b4bF"),
    TEFNUT("#1a70FF");

    private final String name;
    private final TextColor color;
    private final String hex;

    God(String hex) {
        this.name = name().toLowerCase(java.util.Locale.ROOT);
        this.color = java.util.Objects.requireNonNull(TextColor.parseColor(hex));
        this.hex = hex;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }

    public String getName() {
        return this.name;
    }

    public MutableComponent getDisplayName() {
        return Component.translatable("atum.god." + this.name);
    }

    public TextColor getColor() {
        return this.color;
    }

    public String getHex() {
        return this.hex;
    }

    public static God getGod(int ordinal) {
        God[] gods = values();
        return ordinal >= 0 && ordinal < gods.length ? gods[ordinal] : ANPUT;
    }

    public static God getGodByName(String name) {
        for (God god : values()) {
            if (god.name.equals(name)) {
                return god;
            }
        }
        return ANPUT;
    }
}
