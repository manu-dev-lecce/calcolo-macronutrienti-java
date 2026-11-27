package it.gymac.domain;

/**
 * Unità di misura per la quantificazione e il calcolo nutrizionale delle porzioni.
 * Distingue accuratamente alimenti solidi (espressi in grammi 'g') e liquidi/bevande
 * (espressi in millilitri 'ml', ad es. Caffè Leccese in ghiaccio, latte, oli, bevande).
 */
public enum PortionUnit {
    GRAMMI("g", "Grammi", "100g"),
    MILLILITRI("ml", "Millilitri", "100ml");

    private final String symbol;
    private final String label;
    private final String per100Label;

    PortionUnit(String symbol, String label, String per100Label) {
        this.symbol = symbol;
        this.label = label;
        this.per100Label = per100Label;
    }

    public String getSymbol() {
        return symbol;
    }

    public String getLabel() {
        return label;
    }

    public String getPer100Label() {
        return per100Label;
    }

    public static PortionUnit fromString(String val) {
        if (val == null || val.isBlank()) {
            return GRAMMI;
        }
        String s = val.trim().toLowerCase();
        if (s.equals("ml") || s.equals("millilitri") || s.equals("millilitro") || s.equals("l") || s.equals("litri")) {
            return MILLILITRI;
        }
        return GRAMMI;
    }

    @Override
    public String toString() {
        return label + " (" + symbol + ")";
    }
}
