package it.gymac.service;

import it.gymac.domain.ActivityLevel;
import it.gymac.domain.FitnessGoal;
import it.gymac.domain.Gender;
import it.gymac.domain.UserProfile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserProfileValidatorTest {

    @Test
    @DisplayName("Profilo valido supera la validazione")
    void testValidProfile() {
        UserProfile profile = new UserProfile(178, 75, 28, Gender.MALE, ActivityLevel.MODERATAMENTE_ATTIVO, FitnessGoal.MAINTENANCE);
        ValidationResult result = UserProfileValidator.validate(profile);

        assertTrue(result.isValid());
        assertTrue(result.errors().isEmpty());
    }

    @Test
    @DisplayName("Parametri fuori range generano errori specifici")
    void testOutOfRangeValues() {
        UserProfile invalidProfile = new UserProfile(30, 15, 8, Gender.MALE, ActivityLevel.SEDENTARIO, FitnessGoal.CUTTING);
        ValidationResult result = UserProfileValidator.validate(invalidProfile);

        assertFalse(result.isValid());
        assertEquals(3, result.errors().size());
    }

    @Test
    @DisplayName("Validazione stringhe grezze con virgole e spazi")
    void testValidateRaw() {
        ValidationResult validRaw = UserProfileValidator.validateRaw(
                "180,5", "75,0", "25", Gender.MALE, ActivityLevel.MOLTO_ATTIVO, FitnessGoal.BULKING
        );
        assertTrue(validRaw.isValid());

        ValidationResult emptyFields = UserProfileValidator.validateRaw(
                "", "", "", null, null, null
        );
        assertFalse(emptyFields.isValid());
        assertTrue(emptyFields.errors().size() >= 4);

        // Katch-McArdle richiede Body Fat % valida
        ValidationResult missingBf = UserProfileValidator.validateRaw(
                "175", "72", "28", Gender.MALE, ActivityLevel.MODERATAMENTE_ATTIVO, FitnessGoal.WELLNESS,
                true, ""
        );
        assertFalse(missingBf.isValid());

        ValidationResult validBf = UserProfileValidator.validateRaw(
                "175", "72", "28", Gender.MALE, ActivityLevel.MODERATAMENTE_ATTIVO, FitnessGoal.WELLNESS,
                true, "15,5"
        );
        assertTrue(validBf.isValid());
    }
}
