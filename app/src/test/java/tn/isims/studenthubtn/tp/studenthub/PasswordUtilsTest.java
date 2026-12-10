package tn.isims.studenthubtn.tp.studenthub;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import tn.isims.studenthubtn.tp.studenthub.utils.PasswordUtils;

/** TP 8 — Axes 2 et 6 : le mot de passe n'est jamais stocké en clair. */
public class PasswordUtilsTest {

    @Test
    public void hash_isNotThePasswordItself() {
        String stored = PasswordUtils.hash("Etudiant1");
        assertFalse(stored.contains("Etudiant1"));
        assertTrue(stored.startsWith("pbkdf2$"));
    }

    @Test
    public void verify_acceptsRightPasswordOnly() {
        String stored = PasswordUtils.hash("Etudiant1");
        assertTrue(PasswordUtils.verify("Etudiant1", stored));
        assertFalse(PasswordUtils.verify("etudiant1", stored));   // sensible à la casse
        assertFalse(PasswordUtils.verify("", stored));
        assertFalse(PasswordUtils.verify(null, stored));
    }

    @Test
    public void samePassword_givesDifferentHashes() {
        // Grâce au sel aléatoire, deux comptes avec le même mot de passe ont des empreintes différentes
        assertNotEquals(PasswordUtils.hash("Etudiant1"), PasswordUtils.hash("Etudiant1"));
    }

    @Test
    public void legacyPlainPassword_stillWorksAndNeedsRehash() {
        assertTrue(PasswordUtils.verify("ancien", "ancien"));
        assertTrue(PasswordUtils.needsRehash("ancien"));
        assertFalse(PasswordUtils.needsRehash(PasswordUtils.hash("x1234567")));
    }

    @Test
    public void corruptedValue_isRejected() {
        assertFalse(PasswordUtils.verify("Etudiant1", "pbkdf2$abc$zz$zz"));
        assertFalse(PasswordUtils.verify("Etudiant1", null));
    }
}
