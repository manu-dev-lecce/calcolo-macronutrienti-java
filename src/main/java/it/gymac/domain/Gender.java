package it.gymac.domain;

/**
 * Rappresenta il genere biologico dell'utente per i calcoli metabolici.
 */
public enum Gender {
    MALE("Uomo", "M"),
    FEMALE("Donna", "F");

    private final String label;
    private final String code;

    Gender(String label, String code) {
        this.label = label;
        this.code = code;
    }

    public String getLabel() {
        return label;
    }

    public String getCode() {
        return code;
    }

    @Override
    public String toString() {
        return label;
    }

    public static Gender fromString(String text) {
        if (text == null) {
            return null;
        }
        String cleaned = text.trim();
        for (Gender g : values()) {
            if (g.name().equalsIgnoreCase(cleaned)
                    || g.code.equalsIgnoreCase(cleaned)
                    || g.label.equalsIgnoreCase(cleaned)) {
                return g;
            }
        }
        return null;
    }
}
