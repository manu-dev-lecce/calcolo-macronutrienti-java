package it.gymac.domain;

/**
 * Tipologie di pasti giornalieri.
 */
public enum MealType {
    COLAZIONE("Colazione"),
    SPUNTINO_MATTINA("Spuntino Mattina"),
    PRANZO("Pranzo"),
    MERENDA("Merenda Pomeridiana"),
    CENA("Cena"),
    SPUNTINO_SERALE("Spuntino Serale");

    private final String label;

    MealType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
