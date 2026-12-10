package tn.isims.studenthubtn.tp.studenthub.model;

/**
 * Une note obtenue dans une matière (devoir, DS, examen, TP...).
 * La note est saisie sur 20 par défaut ; le coefficient sert au calcul de la moyenne.
 */
public class Grade {

    public static final double DEFAULT_MAX = 20.0;

    private int id;
    private String label;
    private double value;
    private double maxValue = DEFAULT_MAX;
    private double coefficient = 1.0;
    private String date;        // AAAA-MM-JJ
    private int subjectId;
    private int userId;

    // Rempli par les requêtes avec jointure (nom de la matière)
    private String subjectName;

    public Grade() {}

    public Grade(String label, double value, double coefficient, String date, int subjectId, int userId) {
        this.label = label;
        this.value = value;
        this.coefficient = coefficient;
        this.date = date;
        this.subjectId = subjectId;
        this.userId = userId;
    }

    /** La note ramenée sur 20 (utile si un jour on saisit des notes sur 10 ou sur 100). */
    public double getValueOn20() {
        return maxValue <= 0 ? 0 : value / maxValue * 20.0;
    }

    public int getId() { return id; }
    public String getLabel() { return label; }
    public double getValue() { return value; }
    public double getMaxValue() { return maxValue; }
    public double getCoefficient() { return coefficient; }
    public String getDate() { return date; }
    public int getSubjectId() { return subjectId; }
    public int getUserId() { return userId; }
    public String getSubjectName() { return subjectName; }

    public void setId(int id) { this.id = id; }
    public void setLabel(String label) { this.label = label; }
    public void setValue(double value) { this.value = value; }
    public void setMaxValue(double maxValue) { this.maxValue = maxValue; }
    public void setCoefficient(double coefficient) { this.coefficient = coefficient; }
    public void setDate(String date) { this.date = date; }
    public void setSubjectId(int subjectId) { this.subjectId = subjectId; }
    public void setUserId(int userId) { this.userId = userId; }
    public void setSubjectName(String subjectName) { this.subjectName = subjectName; }
}
