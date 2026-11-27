package it.gymac.domain;

/**
 * Alimento del database nutrizionale con valori riferiti a 100 grammi o 100 millilitri di prodotto.
 * Supporta la corretta unità di misura (grammi 'g' per cibi solidi, millilitri 'ml' per bevande e liquidi
 * come Caffè Leccese in ghiaccio, latte, oli vegetali, succhi e sciroppi).
 */
public record FoodItem(
        String id,
        String name,
        FoodCategory category,
        PortionUnit unit,
        double kcal100g,
        double protein100g,
        double carbs100g,
        double fat100g,
        double fiber100g
) {
    public FoodItem {
        if (id == null || id.isBlank()) {
            id = java.util.UUID.randomUUID().toString();
        }
        if (category == null) {
            category = FoodCategory.INTEGRATORI_ALTRO;
        }
        if (unit == null) {
            unit = PortionUnit.GRAMMI;
        }
    }

    /**
     * Costruttore di retrocompatibilità a 8 parametri (default unità: Grammi).
     */
    public FoodItem(String id, String name, FoodCategory category,
                    double kcal100g, double protein100g, double carbs100g, double fat100g, double fiber100g) {
        this(id, name, category, PortionUnit.GRAMMI, kcal100g, protein100g, carbs100g, fat100g, fiber100g);
    }

    /**
     * Calcola i valori nutrizionali esatti per una porzione specificata nella sua unità naturale (grammi o millilitri).
     */
    public NutrientValues calculateForPortion(double amount) {
        if (amount <= 0) {
            return NutrientValues.ZERO;
        }
        double factor = amount / 100.0;
        return new NutrientValues(
                Math.round(kcal100g * factor * 10.0) / 10.0,
                Math.round(protein100g * factor * 10.0) / 10.0,
                Math.round(carbs100g * factor * 10.0) / 10.0,
                Math.round(fat100g * factor * 10.0) / 10.0,
                Math.round(fiber100g * factor * 10.0) / 10.0
        );
    }

    /**
     * Metodo di retrocompatibilità delegato a calculateForPortion.
     */
    public NutrientValues calculateForGrams(double grams) {
        return calculateForPortion(grams);
    }

    /**
     * Restituisce il simbolo dell'unità ('g' oppure 'ml').
     */
    public String unitSymbol() {
        return unit != null ? unit.getSymbol() : "g";
    }

    /**
     * Restituisce la dicitura per 100 unità (es. '100g' o '100ml').
     */
    public String per100Label() {
        return unit != null ? unit.getPer100Label() : "100g";
    }

    /**
     * Restituisce il nome descrittivo dell'unità ('Grammi' o 'Millilitri').
     */
    public String unitLabel() {
        return unit != null ? unit.getLabel() : "Grammi";
    }

    /**
     * True se l'alimento è un liquido o una bevanda misurata in millilitri.
     */
    public boolean isLiquid() {
        return unit == PortionUnit.MILLILITRI;
    }
}
