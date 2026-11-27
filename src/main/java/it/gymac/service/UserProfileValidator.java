package it.gymac.service;

import it.gymac.domain.ActivityLevel;
import it.gymac.domain.FitnessGoal;
import it.gymac.domain.Gender;
import it.gymac.domain.UserProfile;

import java.util.ArrayList;
import java.util.List;

/**
 * Validatore delle regole di business e dei limiti biometrici del profilo utente.
 */
public class UserProfileValidator {

    public static final double MIN_HEIGHT_CM = 80.0;
    public static final double MAX_HEIGHT_CM = 250.0;
    public static final double MIN_WEIGHT_KG = 25.0;
    public static final double MAX_WEIGHT_KG = 300.0;
    public static final int MIN_AGE_YEARS = 10;
    public static final int MAX_AGE_YEARS = 120;
    public static final double MIN_BODY_FAT = 2.0;
    public static final double MAX_BODY_FAT = 70.0;
    public static final int MAX_DISPLAY_NAME_LEN = 50;

    /**
     * Valida il nome identificativo dell'utente di riferimento.
     *
     * @return messaggio di errore localizzato, oppure {@code null} se valido.
     */
    public static String validateDisplayName(String displayName) {
        if (displayName == null || displayName.trim().isEmpty()) {
            return "Inserisci il nome dell'utente (es. Marco Rossi).";
        }
        if (displayName.trim().length() > MAX_DISPLAY_NAME_LEN) {
            return "Il nome utente non può superare " + MAX_DISPLAY_NAME_LEN + " caratteri.";
        }
        return null;
    }

    /**
     * Valida un oggetto UserProfile già istanziato.
     */
    public static ValidationResult validate(UserProfile profile) {
        if (profile == null) {
            return ValidationResult.invalid("Il profilo utente non può essere nullo.");
        }

        List<String> errors = new ArrayList<>();

        if (profile.heightCm() < MIN_HEIGHT_CM || profile.heightCm() > MAX_HEIGHT_CM) {
            errors.add(String.format("L'altezza deve essere compresa tra %.0f cm e %.0f cm (inserito: %.1f).",
                    MIN_HEIGHT_CM, MAX_HEIGHT_CM, profile.heightCm()));
        }

        if (profile.weightKg() < MIN_WEIGHT_KG || profile.weightKg() > MAX_WEIGHT_KG) {
            errors.add(String.format("Il peso deve essere compreso tra %.0f kg e %.0f kg (inserito: %.1f).",
                    MIN_WEIGHT_KG, MAX_WEIGHT_KG, profile.weightKg()));
        }

        if (profile.age() < MIN_AGE_YEARS || profile.age() > MAX_AGE_YEARS) {
            errors.add(String.format("L'età deve essere compresa tra %d e %d anni (inserito: %d).",
                    MIN_AGE_YEARS, MAX_AGE_YEARS, profile.age()));
        }

        if (profile.gender() == null) {
            errors.add("Il genere biologico (Uomo/Donna) è obbligatorio.");
        }

        if (profile.activityLevel() == null) {
            errors.add("Il livello di attività fisica è obbligatorio.");
        }

        if (profile.fitnessGoal() == null) {
            errors.add("L'obiettivo fitness è obbligatorio.");
        }

        if (profile.bodyFatPercentage() != null && !isValidBodyFat(profile.bodyFatPercentage())) {
            errors.add(String.format("La massa grassa deve essere compresa tra %.0f%% e %.0f%% (inserito: %.1f%%).",
                    MIN_BODY_FAT, MAX_BODY_FAT, profile.bodyFatPercentage()));
        }

        return errors.isEmpty() ? ValidationResult.valid() : ValidationResult.invalid(errors);
    }

    /**
     * Verifica se la percentuale di massa grassa rientra nell'intervallo fisiologico valido.
     */
    public static boolean isValidBodyFat(double bodyFatPercentage) {
        return !Double.isNaN(bodyFatPercentage)
                && !Double.isInfinite(bodyFatPercentage)
                && bodyFatPercentage >= MIN_BODY_FAT
                && bodyFatPercentage <= MAX_BODY_FAT;
    }

    /**
     * Valida il valore testuale grezzo della percentuale di massa grassa (Body Fat %).
     *
     * @return messaggio di errore localizzato, oppure {@code null} se il campo è valido.
     */
    public static String validateBodyFatRaw(String strBodyFat) {
        return validateDecimalField(
                strBodyFat,
                "Inserisci la % di massa grassa.",
                MIN_BODY_FAT,
                MAX_BODY_FAT,
                String.format("Massa grassa non valida: inserisci un valore tra %.0f%% e %.0f%%.", MIN_BODY_FAT, MAX_BODY_FAT),
                "Formato massa grassa non valido: inserisci solo numeri (es. 15.0)."
        );
    }

    /**
     * Valida il valore testuale grezzo dell'altezza in cm.
     *
     * @return messaggio di errore localizzato, oppure {@code null} se il campo è valido.
     */
    public static String validateHeightRaw(String strHeight) {
        return validateDecimalField(
                strHeight,
                "Inserisci l'altezza in centimetri.",
                MIN_HEIGHT_CM,
                MAX_HEIGHT_CM,
                String.format("Altezza non valida: inserisci un valore tra %.0f e %.0f cm.", MIN_HEIGHT_CM, MAX_HEIGHT_CM),
                "Formato altezza non valido: inserisci solo numeri (es. 175)."
        );
    }

    /**
     * Valida il valore testuale grezzo del peso in kg.
     *
     * @return messaggio di errore localizzato, oppure {@code null} se il campo è valido.
     */
    public static String validateWeightRaw(String strWeight) {
        return validateDecimalField(
                strWeight,
                "Inserisci il peso in chilogrammi.",
                MIN_WEIGHT_KG,
                MAX_WEIGHT_KG,
                String.format("Peso non valido: inserisci un valore tra %.0f e %.0f kg.", MIN_WEIGHT_KG, MAX_WEIGHT_KG),
                "Formato peso non valido: inserisci solo numeri (es. 75.5)."
        );
    }

    /**
     * Valida il valore testuale grezzo dell'età in anni.
     *
     * @return messaggio di errore localizzato, oppure {@code null} se il campo è valido.
     */
    public static String validateAgeRaw(String strAge) {
        if (strAge == null || strAge.trim().isEmpty()) {
            return "Inserisci l'età in anni.";
        }
        try {
            int age = Integer.parseInt(strAge.trim());
            if (age < MIN_AGE_YEARS || age > MAX_AGE_YEARS) {
                return String.format("Età non valida: inserisci un valore tra %d e %d anni.", MIN_AGE_YEARS, MAX_AGE_YEARS);
            }
            return null;
        } catch (NumberFormatException e) {
            return "Formato età non valido: inserisci un numero intero (es. 28).";
        }
    }

    private static String validateDecimalField(String rawValue, String emptyMsg,
                                               double min, double max,
                                               String rangeMsg, String formatMsg) {
        if (rawValue == null || rawValue.trim().isEmpty()) {
            return emptyMsg;
        }
        try {
            double val = Double.parseDouble(rawValue.trim().replace(',', '.'));
            if (Double.isNaN(val) || Double.isInfinite(val)) {
                return formatMsg;
            }
            if (val < min || val > max) {
                return rangeMsg;
            }
            return null;
        } catch (NumberFormatException e) {
            return formatMsg;
        }
    }

    /**
     * Valida i campi raw provenienti dall'interfaccia utente prima del parsing.
     */
    public static ValidationResult validateRaw(String strHeight, String strWeight, String strAge,
                                               Gender gender, ActivityLevel activity, FitnessGoal goal) {
        return validateRaw(strHeight, strWeight, strAge, gender, activity, goal, false, null);
    }

    /**
     * Valida i campi raw provenienti dall'interfaccia utente includendo la percentuale di massa grassa
     * quando richiesta dalla formula BMR selezionata (es. Katch-McArdle).
     */
    public static ValidationResult validateRaw(String strHeight, String strWeight, String strAge,
                                               Gender gender, ActivityLevel activity, FitnessGoal goal,
                                               boolean bodyFatRequired, String strBodyFat) {
        List<String> errors = new ArrayList<>();

        addIfPresent(errors, validateHeightRaw(strHeight));
        addIfPresent(errors, validateWeightRaw(strWeight));
        addIfPresent(errors, validateAgeRaw(strAge));

        if (bodyFatRequired || (strBodyFat != null && !strBodyFat.isBlank())) {
            addIfPresent(errors, validateBodyFatRaw(strBodyFat));
        }

        if (gender == null) {
            errors.add("Seleziona il genere (Uomo o Donna).");
        }

        if (activity == null) {
            errors.add("Seleziona il livello di attività fisica.");
        }

        if (goal == null) {
            errors.add("Seleziona l'obiettivo nutrizionale.");
        }

        return errors.isEmpty() ? ValidationResult.valid() : ValidationResult.invalid(errors);
    }

    private static void addIfPresent(List<String> errors, String error) {
        if (error != null && !error.isBlank()) {
            errors.add(error);
        }
    }
}
