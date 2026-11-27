package it.gymac.domain;

/**
 * Opzioni di chiusura giornaliera per la Rollover Strategy nella UI
 * (TopContextBar e Cockpit Giornata):
 * <ul>
 *   <li>{@link #AZZERA_RESIDUO} -> {@link RolloverStrategy#STRICT_FIXED}</li>
 *   <li>{@link #SPALMA_SU_DOMANI} -> {@link RolloverStrategy#DISTRIBUTE_REMAINING}</li>
 *   <li>{@link #INVIA_AL_SALVADANAIO} -> {@link RolloverStrategy#WEEKLY_BANK}</li>
 * </ul>
 */
public enum DailyRolloverOption {
    AZZERA_RESIDUO("Azzera Residuo", RolloverStrategy.STRICT_FIXED),
    SPALMA_SU_DOMANI("Spalma su Domani", RolloverStrategy.DISTRIBUTE_REMAINING),
    INVIA_AL_SALVADANAIO("Invia al Salvadanaio", RolloverStrategy.WEEKLY_BANK);

    private final String label;
    private final RolloverStrategy strategy;

    DailyRolloverOption(String label, RolloverStrategy strategy) {
        this.label = label;
        this.strategy = strategy;
    }

    public String getLabel() {
        return label;
    }

    public RolloverStrategy getStrategy() {
        return strategy;
    }

    @Override
    public String toString() {
        return label;
    }

    /**
     * Mappa una {@link RolloverStrategy} di dominio all'opzione giornaliera corrispondente.
     */
    public static DailyRolloverOption fromStrategy(RolloverStrategy strategy) {
        if (strategy == null) {
            return SPALMA_SU_DOMANI;
        }
        return switch (strategy) {
            case STRICT_FIXED -> AZZERA_RESIDUO;
            case WEEKLY_BANK -> INVIA_AL_SALVADANAIO;
            case DISTRIBUTE_REMAINING, ROLLOVER_TO_DINNER -> SPALMA_SU_DOMANI;
        };
    }
}
