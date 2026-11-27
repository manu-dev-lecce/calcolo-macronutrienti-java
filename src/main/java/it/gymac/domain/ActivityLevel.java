package it.gymac.domain;

/**
 * Livelli di attività fisica standard con i rispettivi moltiplicatori TDEE.
 */
public enum ActivityLevel {
    SEDENTARIO("Sedentario", 1.2, "Poco o nessun esercizio, lavoro d'ufficio"),
    LEGGERMENTE_ATTIVO("Leggermente attivo", 1.375, "Esercizio leggero 1-3 giorni a settimana"),
    MODERATAMENTE_ATTIVO("Moderatamente attivo", 1.55, "Esercizio moderato 3-5 giorni a settimana"),
    MOLTO_ATTIVO("Molto attivo", 1.725, "Esercizio intenso 6-7 giorni a settimana"),
    ESTREMAMENTE_ATTIVO("Estremamente attivo", 1.9, "Allenamento molto intenso o lavoro fisico pesante");

    private final String label;
    private final double multiplier;
    private final String description;

    ActivityLevel(String label, double multiplier, String description) {
        this.label = label;
        this.multiplier = multiplier;
        this.description = description;
    }

    public String getLabel() {
        return label;
    }

    public double getMultiplier() {
        return multiplier;
    }

    public String getDescription() {
        return description;
    }

    @Override
    public String toString() {
        return label + " (x" + multiplier + ")";
    }

    public static ActivityLevel fromString(String text) {
        if (text == null) {
            return null;
        }
        String cleaned = text.trim();
        for (ActivityLevel level : values()) {
            if (level.name().equalsIgnoreCase(cleaned)
                    || level.label.equalsIgnoreCase(cleaned)
                    || level.label.toLowerCase().contains(cleaned.toLowerCase())) {
                return level;
            }
        }
        return null;
    }
}
