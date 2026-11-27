package it.gymac.service;

import java.util.Collections;
import java.util.List;

/**
 * Risultato immutabile dell'operazione di validazione dei dati utente.
 */
public record ValidationResult(boolean isValid, List<String> errors) {

    public static ValidationResult valid() {
        return new ValidationResult(true, Collections.emptyList());
    }

    public static ValidationResult invalid(List<String> errors) {
        return new ValidationResult(false, List.copyOf(errors));
    }

    public static ValidationResult invalid(String singleError) {
        return new ValidationResult(false, List.of(singleError));
    }

    /**
     * Ritorna una stringa formattata con tutti gli errori riscontrati.
     */
    public String getFormattedErrorMessage() {
        if (isValid || errors.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (String err : errors) {
            sb.append("• ").append(err).append("\n");
        }
        return sb.toString().trim();
    }
}
