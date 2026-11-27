package it.gymac.domain;

/**
 * Strategia di adattamento dinamico del fabbisogno calorico (Dynamic Rollover).
 */
public enum RolloverStrategy {
    DISTRIBUTE_REMAINING("Spalma sui pasti rimanenti (Recovery)", "Ridistribuisce i macro/calorie risparmiati o in eccesso sui pasti successivi della giornata"),
    ROLLOVER_TO_DINNER("Accredita a Cena (Dinner Focus)", "Accumula tutto il residuo calorico e proteico dei pasti precedenti sulla cena"),
    WEEKLY_BANK("Salva per Cheat Meal (Calorie Bank)", "Accantona le calorie non consumate in un salvadanaio per il pasto libero nel weekend"),
    STRICT_FIXED("Quote Fisse Rigide", "Nessun ricalcolo adattivo: quote percentuali standard senza trasferimento");

    private final String label;
    private final String description;

    RolloverStrategy(String label, String description) {
        this.label = label;
        this.description = description;
    }

    public String getLabel() {
        return label;
    }

    public String getDescription() {
        return description;
    }

    @Override
    public String toString() {
        return label;
    }
}
