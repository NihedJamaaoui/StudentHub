package tn.isims.studenthubtn.tp.studenthub.utils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import tn.isims.studenthubtn.tp.studenthub.model.Grade;

/**
 * Calculs sur les notes (TP 8, v2.1).
 * Classe en Java pur (aucune dépendance Android) : elle est testée par GradeCalculatorTest.
 */
public final class GradeCalculator {

    /** Mentions du système tunisien, de la meilleure à la plus faible. */
    public enum Mention { TRES_BIEN, BIEN, ASSEZ_BIEN, PASSABLE, INSUFFISANT }

    public static final double MAX_COEFFICIENT = 10.0;

    private GradeCalculator() {}

    /**
     * Moyenne pondérée sur 20 : somme(note x coef) / somme(coef).
     * Renvoie Double.NaN s'il n'y a aucune note (on affiche alors « Aucune note »).
     */
    public static double weightedAverage(List<Grade> grades) {
        double sum = 0, coefs = 0;
        if (grades != null) {
            for (Grade g : grades) {
                if (g.getCoefficient() <= 0) continue;
                sum += g.getValueOn20() * g.getCoefficient();
                coefs += g.getCoefficient();
            }
        }
        return coefs == 0 ? Double.NaN : sum / coefs;
    }

    /** Regroupe les notes par matière (l'ordre d'arrivée est conservé). */
    public static Map<Integer, List<Grade>> groupBySubject(List<Grade> grades) {
        Map<Integer, List<Grade>> map = new LinkedHashMap<>();
        if (grades == null) return map;
        for (Grade g : grades) {
            List<Grade> list = map.get(g.getSubjectId());
            if (list == null) {
                list = new ArrayList<>();
                map.put(g.getSubjectId(), list);
            }
            list.add(g);
        }
        return map;
    }

    /**
     * Moyenne générale : moyenne des moyennes de chaque matière.
     * Chaque matière compte autant, quel que soit son nombre de notes.
     */
    public static double generalAverage(List<Grade> grades) {
        double sum = 0;
        int n = 0;
        for (List<Grade> list : groupBySubject(grades).values()) {
            double avg = weightedAverage(list);
            if (Double.isNaN(avg)) continue;
            sum += avg;
            n++;
        }
        return n == 0 ? Double.NaN : sum / n;
    }

    /** Mention correspondant à une moyenne sur 20. */
    public static Mention mention(double average) {
        if (Double.isNaN(average)) return null;
        if (average >= 16) return Mention.TRES_BIEN;
        if (average >= 14) return Mention.BIEN;
        if (average >= 12) return Mention.ASSEZ_BIEN;
        if (average >= 10) return Mention.PASSABLE;
        return Mention.INSUFFISANT;
    }

    /**
     * Lit un nombre saisi par l'utilisateur : accepte « 15,5 » comme « 15.5 ».
     * Renvoie null si la saisie n'est pas un nombre.
     */
    public static Double parse(String text) {
        if (text == null) return null;
        String t = text.trim().replace(',', '.');
        if (t.isEmpty()) return null;
        try {
            double v = Double.parseDouble(t);
            return Double.isNaN(v) || Double.isInfinite(v) ? null : v;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Une note est valide si elle est comprise entre 0 et la note maximale. */
    public static boolean isValidValue(Double value, double max) {
        return value != null && value >= 0 && value <= max;
    }

    /** Un coefficient est valide s'il est strictement positif et raisonnable. */
    public static boolean isValidCoefficient(Double coef) {
        return coef != null && coef > 0 && coef <= MAX_COEFFICIENT;
    }

    /** Pourcentage (0 à 100) pour une barre de progression. */
    public static int toPercent(double average) {
        if (Double.isNaN(average)) return 0;
        int p = (int) Math.round(average / 20.0 * 100);
        return Math.max(0, Math.min(100, p));
    }
}
