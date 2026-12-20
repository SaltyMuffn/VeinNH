package com.veinnh.core;

public final class EnumUtil {

    private EnumUtil() {}

    public static <E extends Enum<E>> E cycle(E[] values, E cur, int dir) {
        int i = cur == null ? 0 : cur.ordinal();
        i = ((i + dir) % values.length + values.length) % values.length;
        return values[i];
    }

    public static <E extends Enum<E>> E parse(E[] values, String name, E def) {
        if (name != null) {
            for (E e : values) if (e.name()
                .equalsIgnoreCase(name.trim())) return e;
        }
        return def;
    }

    public static <E extends Enum<E>> E fromOrdinal(E[] values, int ord, E def) {
        return ord >= 0 && ord < values.length ? values[ord] : def;
    }

    public static int clamp(int v, int min, int max) {
        return v < min ? min : (v > max ? max : v);
    }
}
