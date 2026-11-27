package it.gymac.domain;

/**
 * Categorie merceologiche e nutrizionali per la catalogazione degli alimenti.
 */
public enum FoodCategory {
    CARNI("Carni e Salumi Magri"),
    PESCE("Pesce e Frutti di Mare"),
    UOVA_LATTICINI("Uova e Latticini"),
    CEREALI_TUBERI("Cereali, Derivati e Tuberi"),
    LEGUMI("Legumi"),
    FRUTTA_VERDURA("Frutta e Verdura"),
    GRASSI_FRUTTA_SECCA("Oli, Grassi e Frutta Secca"),
    CONDIMENTI_SUGHI("Sughi e Condimenti"),
    PIATTI_TIPICI_SALENTINI("Piatti Tipici Salentini"),
    INTEGRATORI_ALTRO("Integratori e Altro");

    private final String label;

    FoodCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }

    public static FoodCategory fromString(String text) {
        if (text == null) {
            return null;
        }
        String cleaned = text.trim();
        for (FoodCategory c : values()) {
            if (c.name().equalsIgnoreCase(cleaned) || c.label.equalsIgnoreCase(cleaned)) {
                return c;
            }
        }
        return null;
    }
}
