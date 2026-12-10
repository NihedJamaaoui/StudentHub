package tn.isims.studenthubtn.tp.studenthub.data;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import tn.isims.studenthubtn.tp.studenthub.dao.GradeDAO;
import tn.isims.studenthubtn.tp.studenthub.dao.SubjectDAO;
import tn.isims.studenthubtn.tp.studenthub.dao.TaskDAO;
import tn.isims.studenthubtn.tp.studenthub.model.Grade;
import tn.isims.studenthubtn.tp.studenthub.model.Subject;
import tn.isims.studenthubtn.tp.studenthub.model.Task;

/**
 * Export et sauvegarde des données de l'utilisateur (TP 8 — Axes 1 et 8).
 *  - Export CSV des tâches : ouvrable dans Excel / Google Sheets ;
 *  - Sauvegarde JSON complète (matières + tâches + notes) et restauration.
 *    Version 2 du format (v2.1) : ajout des notes. Une sauvegarde version 1 reste lisible.
 * Les mots de passe ne sont jamais exportés.
 */
public class DataTransfer {

    public static final int BACKUP_VERSION = 2;

    private final SubjectDAO subjectDAO;
    private final TaskDAO taskDAO;
    private final GradeDAO gradeDAO;

    public DataTransfer(Context context) {
        subjectDAO = new SubjectDAO(context);
        taskDAO = new TaskDAO(context);
        gradeDAO = new GradeDAO(context);
    }

    // ============================== CSV ==============================

    /** Échappe une valeur CSV : guillemets doublés, valeur entourée de guillemets si besoin. */
    public static String csvEscape(String value) {
        if (value == null) return "";
        boolean quote = value.contains(";") || value.contains(",") || value.contains("\"")
                || value.contains("\n") || value.contains("\r");
        String v = value.replace("\"", "\"\"");
        return quote ? "\"" + v + "\"" : v;
    }

    /**
     * Tâches au format CSV (séparateur « ; » : Excel en français l'ouvre directement).
     * Le caractère BOM au début permet à Excel de lire correctement les accents.
     */
    public static String toCsv(List<Task> tasks, String[] header) {
        StringBuilder sb = new StringBuilder("﻿");
        sb.append(String.join(";", header)).append("\r\n");
        for (Task t : tasks) {
            sb.append(csvEscape(t.getTitle())).append(';')
                    .append(csvEscape(t.getSubjectName())).append(';')
                    .append(csvEscape(t.getDueDate())).append(';')
                    .append(csvEscape(t.getPriority())).append(';')
                    .append(csvEscape(t.getStatus())).append(';')
                    .append(csvEscape(t.getDescription())).append("\r\n");
        }
        return sb.toString();
    }

    public String exportTasksCsv(int userId, String[] header) {
        return toCsv(taskDAO.findByUser(userId), header);
    }

    // ============================== JSON ==============================

    /** Sauvegarde complète : matières et tâches de l'utilisateur. */
    public String exportBackupJson(int userId) throws JSONException {
        JSONObject root = new JSONObject();
        root.put("app", "StudentHub");
        root.put("version", BACKUP_VERSION);
        root.put("exportedAt", System.currentTimeMillis());

        JSONArray subjects = new JSONArray();
        for (Subject s : subjectDAO.findByUser(userId)) {
            subjects.put(new JSONObject()
                    .put("id", s.getId())
                    .put("name", s.getName())
                    .put("code", s.getCode())
                    .put("teacher", nullToEmpty(s.getTeacher()))
                    .put("description", nullToEmpty(s.getDescription())));
        }
        JSONArray tasks = new JSONArray();
        for (Task t : taskDAO.findByUser(userId)) {
            tasks.put(new JSONObject()
                    .put("title", t.getTitle())
                    .put("description", nullToEmpty(t.getDescription()))
                    .put("dueDate", nullToEmpty(t.getDueDate()))
                    .put("priority", t.getPriority())
                    .put("status", t.getStatus())
                    .put("subjectId", t.getSubjectId()));
        }
        JSONArray grades = new JSONArray();
        for (Grade g : gradeDAO.findByUser(userId)) {
            grades.put(new JSONObject()
                    .put("label", g.getLabel())
                    .put("value", g.getValue())
                    .put("maxValue", g.getMaxValue())
                    .put("coefficient", g.getCoefficient())
                    .put("date", nullToEmpty(g.getDate()))
                    .put("subjectId", g.getSubjectId()));
        }
        root.put("subjects", subjects);
        root.put("tasks", tasks);
        root.put("grades", grades);
        return root.toString(2);
    }

    /** Résultat d'une restauration : éléments ajoutés et éléments déjà présents (ignorés). */
    public static class RestoreResult {
        public int subjectsAdded, tasksAdded, gradesAdded, skipped;
    }

    /**
     * Restaure une sauvegarde dans le compte CONNECTÉ, sans rien supprimer :
     * une matière déjà présente (même code) est réutilisée, une tâche déjà présente
     * (même titre, même date, même matière) est ignorée. On peut donc restaurer deux fois.
     */
    public RestoreResult restoreBackupJson(int userId, String json) throws JSONException {
        JSONObject root = new JSONObject(json);
        if (!"StudentHub".equals(root.optString("app"))) throw new JSONException("not a StudentHub backup");
        RestoreResult r = new RestoreResult();

        // Matières existantes, par code (sans tenir compte des majuscules)
        Map<String, Integer> byCode = new HashMap<>();
        for (Subject s : subjectDAO.findByUser(userId)) byCode.put(s.getCode().toLowerCase(), s.getId());

        Map<Integer, Integer> idMap = new HashMap<>();   // id dans la sauvegarde -> id dans la base
        JSONArray subjects = root.optJSONArray("subjects");
        for (int i = 0; subjects != null && i < subjects.length(); i++) {
            JSONObject o = subjects.getJSONObject(i);
            String code = o.optString("code").trim();
            String name = o.optString("name").trim();
            if (code.isEmpty() || name.isEmpty()) { r.skipped++; continue; }
            Integer existing = byCode.get(code.toLowerCase());
            if (existing != null) {
                idMap.put(o.optInt("id"), existing);
                r.skipped++;
            } else {
                long id = subjectDAO.insert(new Subject(name, code, o.optString("teacher"),
                        o.optString("description"), userId));
                if (id > 0) {
                    idMap.put(o.optInt("id"), (int) id);
                    byCode.put(code.toLowerCase(), (int) id);
                    r.subjectsAdded++;
                }
            }
        }

        // Tâches déjà présentes, pour éviter les doublons
        Set<String> existingTasks = new HashSet<>();
        for (Task t : taskDAO.findByUser(userId)) existingTasks.add(taskKey(t.getTitle(), t.getDueDate(), t.getSubjectId()));

        JSONArray tasks = root.optJSONArray("tasks");
        for (int i = 0; tasks != null && i < tasks.length(); i++) {
            JSONObject o = tasks.getJSONObject(i);
            Integer subjectId = idMap.get(o.optInt("subjectId"));
            String title = o.optString("title").trim();
            if (subjectId == null || title.isEmpty()) { r.skipped++; continue; }
            String due = o.optString("dueDate");
            if (!existingTasks.add(taskKey(title, due, subjectId))) { r.skipped++; continue; }
            Task t = new Task(title, o.optString("description"), due,
                    oneOf(o.optString("priority"), Task.PRIORITY_MEDIUM, Task.PRIORITY_LOW, Task.PRIORITY_HIGH),
                    oneOf(o.optString("status"), Task.STATUS_TODO, Task.STATUS_IN_PROGRESS, Task.STATUS_DONE),
                    subjectId, userId);
            if (taskDAO.insert(t) > 0) r.tasksAdded++;
        }

        // Notes (absentes des sauvegardes version 1 : la boucle ne fait alors rien)
        Set<String> existingGrades = new HashSet<>();
        for (Grade g : gradeDAO.findByUser(userId)) existingGrades.add(gradeKey(g.getLabel(), g.getDate(), g.getSubjectId(), g.getValue()));

        JSONArray grades = root.optJSONArray("grades");
        for (int i = 0; grades != null && i < grades.length(); i++) {
            JSONObject o = grades.getJSONObject(i);
            Integer subjectId = idMap.get(o.optInt("subjectId"));
            String label = o.optString("label").trim();
            double max = o.optDouble("maxValue", Grade.DEFAULT_MAX);
            double value = o.optDouble("value", -1);
            double coef = o.optDouble("coefficient", 1);
            // Valeurs vérifiées : un fichier modifié à la main ne peut pas créer une note absurde
            if (subjectId == null || label.isEmpty() || !(max > 0) || !(value >= 0 && value <= max)
                    || !(coef > 0 && coef <= 10)) { r.skipped++; continue; }
            String date = o.optString("date");
            if (!existingGrades.add(gradeKey(label, date, subjectId, value))) { r.skipped++; continue; }
            Grade g = new Grade(label, value, coef, date, subjectId, userId);
            g.setMaxValue(max);
            if (gradeDAO.insert(g) > 0) r.gradesAdded++;
        }
        return r;
    }

    private static String gradeKey(String label, String date, int subjectId, double value) {
        return label.trim().toLowerCase() + "|" + nullToEmpty(date) + "|" + subjectId + "|" + value;
    }

    private static String taskKey(String title, String due, int subjectId) {
        return title.trim().toLowerCase() + "|" + nullToEmpty(due) + "|" + subjectId;
    }

    /** Valeur autorisée, sinon la première (valeur par défaut) : protège contre un fichier modifié. */
    private static String oneOf(String value, String... allowed) {
        for (String a : allowed) if (a.equals(value)) return value;
        return allowed[0];
    }

    private static String nullToEmpty(String s) { return s == null ? "" : s; }
}
