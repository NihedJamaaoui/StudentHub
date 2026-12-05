package tn.isims.studenthubtn.tp.studenthub.model;

/**
 * Une tâche (ou un devoir) d'un étudiant, toujours liée à une matière et à un utilisateur.
 *
 * La priorité et le statut sont enregistrés sous forme de CODES (LOW, TODO...)
 * et non de textes : l'affichage est traduit (français / anglais) par TaskUi.
 * La date limite est enregistrée au format ISO « yyyy-MM-dd » : elle se trie
 * correctement dans SQLite (ORDER BY due_date) et ne dépend pas de la langue.
 */
public class Task {

    // ----- Priorités -----
    public static final String PRIORITY_LOW = "LOW";
    public static final String PRIORITY_MEDIUM = "MEDIUM";
    public static final String PRIORITY_HIGH = "HIGH";

    // ----- Statuts -----
    public static final String STATUS_TODO = "TODO";
    public static final String STATUS_IN_PROGRESS = "IN_PROGRESS";
    public static final String STATUS_DONE = "DONE";

    private int id;
    private String title;
    private String description;
    private String dueDate;     // yyyy-MM-dd
    private String priority;    // LOW | MEDIUM | HIGH
    private String status;      // TODO | IN_PROGRESS | DONE
    private int subjectId;
    private int userId;

    // Informations de la matière, remplies par la requête JOIN (non enregistrées dans tasks)
    private String subjectName;
    private String subjectCode;

    public Task() {}

    /** Constructeur pour une nouvelle tâche (l'id est donné par SQLite). */
    public Task(String title, String description, String dueDate, String priority,
                String status, int subjectId, int userId) {
        this.title = title;
        this.description = description;
        this.dueDate = dueDate;
        this.priority = priority;
        this.status = status;
        this.subjectId = subjectId;
        this.userId = userId;
    }

    /** Constructeur complet. */
    public Task(int id, String title, String description, String dueDate, String priority,
                String status, int subjectId, int userId) {
        this(title, description, dueDate, priority, status, subjectId, userId);
        this.id = id;
    }

    public boolean isDone() { return STATUS_DONE.equals(status); }

    // ----- Getters -----
    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getDueDate() { return dueDate; }
    public String getPriority() { return priority; }
    public String getStatus() { return status; }
    public int getSubjectId() { return subjectId; }
    public int getUserId() { return userId; }
    public String getSubjectName() { return subjectName; }
    public String getSubjectCode() { return subjectCode; }

    // ----- Setters -----
    public void setId(int id) { this.id = id; }
    public void setTitle(String title) { this.title = title; }
    public void setDescription(String description) { this.description = description; }
    public void setDueDate(String dueDate) { this.dueDate = dueDate; }
    public void setPriority(String priority) { this.priority = priority; }
    public void setStatus(String status) { this.status = status; }
    public void setSubjectId(int subjectId) { this.subjectId = subjectId; }
    public void setUserId(int userId) { this.userId = userId; }
    public void setSubjectName(String subjectName) { this.subjectName = subjectName; }
    public void setSubjectCode(String subjectCode) { this.subjectCode = subjectCode; }
}
