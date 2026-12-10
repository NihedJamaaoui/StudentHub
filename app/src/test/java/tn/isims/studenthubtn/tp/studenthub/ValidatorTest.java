package tn.isims.studenthubtn.tp.studenthub;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import tn.isims.studenthubtn.tp.studenthub.utils.Validator;

/** TP 8 — Axe 6 : tests des règles de validation des formulaires. */
public class ValidatorTest {

    @Test
    public void validEmails_areAccepted() {
        assertTrue(Validator.isValidEmail("nihed@gmail.com"));
        assertTrue(Validator.isValidEmail("eya.krad@isims.u-sfax.tn"));
        assertTrue(Validator.isValidEmail("  test@mail.tn  "));   // espaces ignorés
    }

    @Test
    public void invalidEmails_areRejected() {
        assertFalse(Validator.isValidEmail(null));
        assertFalse(Validator.isValidEmail(""));
        assertFalse(Validator.isValidEmail("nihed"));
        assertFalse(Validator.isValidEmail("nihed@"));
        assertFalse(Validator.isValidEmail("nihed@gmail"));
        assertFalse(Validator.isValidEmail("a b@gmail.com"));
    }

    @Test
    public void names_acceptLettersAccentsHyphens() {
        assertTrue(Validator.isValidName("Nihed"));
        assertTrue(Validator.isValidName("Ben Salah"));
        assertTrue(Validator.isValidName("Anne-Sophie"));
        assertTrue(Validator.isValidName("Héla"));
        assertFalse(Validator.isValidName(""));
        assertFalse(Validator.isValidName("Nihed123"));
        assertFalse(Validator.isValidName("<script>"));
        assertFalse(Validator.isValidName("a".repeat(41)));
    }

    @Test
    public void passwordRule_requiresEightCharsLetterAndDigit() {
        assertFalse(Validator.isStrongEnough(null));
        assertFalse(Validator.isStrongEnough("abc123"));      // trop court
        assertFalse(Validator.isStrongEnough("abcdefgh"));    // pas de chiffre
        assertFalse(Validator.isStrongEnough("12345678"));    // pas de lettre
        assertTrue(Validator.isStrongEnough("etudiant1"));
    }

    @Test
    public void passwordStrength_increasesWithComplexity() {
        assertEquals(Validator.STRENGTH_WEAK, Validator.passwordStrength("abc"));
        assertEquals(Validator.STRENGTH_WEAK, Validator.passwordStrength("abcdefgh"));
        assertEquals(Validator.STRENGTH_FAIR, Validator.passwordStrength("etudiant1"));
        assertEquals(Validator.STRENGTH_GOOD, Validator.passwordStrength("Etudiant1"));
        assertEquals(Validator.STRENGTH_STRONG, Validator.passwordStrength("Etudiant1!Isims"));
    }
}
