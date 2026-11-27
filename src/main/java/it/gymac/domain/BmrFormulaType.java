package it.gymac.domain;

/**
 * Tipologie di formule BMR supportate dall'applicazione.
 * Sostituisce le stringhe magiche nella selezione e nella persistenza del piano nutrizionale.
 */
public enum BmrFormulaType {
    MIFFLIN_ST_JEOR("Mifflin-St Jeor", "Mifflin-St Jeor (Consigliata)", false),
    HARRIS_BENEDICT("Harris-Benedict", "Harris-Benedict (Classica)", false),
    KATCH_MCARDLE("Katch-McArdle", "Katch-McArdle (Massa Magra)", true);

    private final String formulaName;
    private final String displayLabel;
    private final boolean bodyFatRequired;

    BmrFormulaType(String formulaName, String displayLabel, boolean bodyFatRequired) {
        this.formulaName = formulaName;
        this.displayLabel = displayLabel;
        this.bodyFatRequired = bodyFatRequired;
    }

    public String getFormulaName() {
        return formulaName;
    }

    public String getDisplayLabel() {
        return displayLabel;
    }

    public boolean isBodyFatRequired() {
        return bodyFatRequired;
    }

    public static BmrFormulaType fromFormulaName(String name) {
        if (name == null || name.isBlank()) {
            return MIFFLIN_ST_JEOR;
        }
        String normalized = name.trim().toLowerCase();
        for (BmrFormulaType type : values()) {
            if (type.name().equalsIgnoreCase(name.trim())
                    || normalized.contains(type.formulaName.toLowerCase())) {
                return type;
            }
        }
        return MIFFLIN_ST_JEOR;
    }

    @Override
    public String toString() {
        return displayLabel;
    }
}
