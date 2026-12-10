package tn.isims.studenthubtn.tp.studenthub;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import tn.isims.studenthubtn.tp.studenthub.model.Grade;
import tn.isims.studenthubtn.tp.studenthub.utils.GradeCalculator;

/** TP 8 (v2.1) : tests des calculs de moyennes et des règles de saisie des notes. */
public class GradeCalculatorTest {

    private static Grade g(double value, double coef, int subjectId) {
        return new Grade("Note", value, coef, "2026-12-09", subjectId, 1);
    }

    @Test
    public void weightedAverage_usesCoefficients() {
        // (12 x 1 + 16 x 3) / 4 = 15
        List<Grade> grades = Arrays.asList(g(12, 1, 1), g(16, 3, 1));
        assertEquals(15.0, GradeCalculator.weightedAverage(grades), 0.0001);
    }

    @Test
    public void weightedAverage_emptyListIsNaN() {
        assertTrue(Double.isNaN(GradeCalculator.weightedAverage(new ArrayList<>())));
        assertTrue(Double.isNaN(GradeCalculator.weightedAverage(null)));
    }

    @Test
    public void generalAverage_eachSubjectCountsTheSame() {
        // Matière 1 : 10 et 12 -> 11 ; matière 2 : 17 -> moyenne générale (11 + 17) / 2 = 14
        List<Grade> grades = Arrays.asList(g(10, 1, 1), g(12, 1, 1), g(17, 1, 2));
        assertEquals(14.0, GradeCalculator.generalAverage(grades), 0.0001);
    }

    @Test
    public void valueOn20_convertsOtherScales() {
        Grade onTen = g(7, 1, 1);
        onTen.setMaxValue(10);
        assertEquals(14.0, onTen.getValueOn20(), 0.0001);
    }

    @Test
    public void mention_followsTunisianScale() {
        assertEquals(GradeCalculator.Mention.TRES_BIEN, GradeCalculator.mention(16));
        assertEquals(GradeCalculator.Mention.BIEN, GradeCalculator.mention(14.5));
        assertEquals(GradeCalculator.Mention.ASSEZ_BIEN, GradeCalculator.mention(12));
        assertEquals(GradeCalculator.Mention.PASSABLE, GradeCalculator.mention(10));
        assertEquals(GradeCalculator.Mention.INSUFFISANT, GradeCalculator.mention(9.99));
        assertNull(GradeCalculator.mention(Double.NaN));
    }

    @Test
    public void parse_acceptsCommaAndRejectsText() {
        assertEquals(15.5, GradeCalculator.parse("15,5"), 0.0001);
        assertEquals(15.5, GradeCalculator.parse(" 15.5 "), 0.0001);
        assertNull(GradeCalculator.parse("abc"));
        assertNull(GradeCalculator.parse(""));
        assertNull(GradeCalculator.parse(null));
    }

    @Test
    public void validation_rejectsOutOfRangeValues() {
        assertTrue(GradeCalculator.isValidValue(0.0, 20));
        assertTrue(GradeCalculator.isValidValue(20.0, 20));
        assertFalse(GradeCalculator.isValidValue(20.5, 20));
        assertFalse(GradeCalculator.isValidValue(-1.0, 20));
        assertFalse(GradeCalculator.isValidValue(null, 20));
        assertTrue(GradeCalculator.isValidCoefficient(1.5));
        assertFalse(GradeCalculator.isValidCoefficient(0.0));
        assertFalse(GradeCalculator.isValidCoefficient(11.0));
    }

    @Test
    public void toPercent_isBetween0And100() {
        assertEquals(50, GradeCalculator.toPercent(10));
        assertEquals(100, GradeCalculator.toPercent(20));
        assertEquals(0, GradeCalculator.toPercent(Double.NaN));
    }
}
