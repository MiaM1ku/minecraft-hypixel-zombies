package com.zombies.model;

/**
 * Named areas on the Dead End map.
 */
public enum AreaId {
    ALLEY("Alley"),
    OFFICE("Office"),
    HOTEL("Hotel"),
    GALLERY("Gallery"),
    APARTMENTS("Apartments"),
    POWER_STATION("Power Station"),
    GARDEN("Garden"),
    ROOF_TOP("Roof Top");

    private final String displayName;

    AreaId(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static AreaId fromName(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        for (AreaId area : values()) {
            if (area.displayName.equalsIgnoreCase(trimmed)
                    || area.name().equalsIgnoreCase(trimmed.replace(' ', '_'))) {
                return area;
            }
        }
        return null;
    }
}
