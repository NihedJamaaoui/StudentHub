package tn.isims.studenthubtn.tp.studenthub;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Calendar;

import tn.isims.studenthubtn.tp.studenthub.data.DataTransfer;
import tn.isims.studenthubtn.tp.studenthub.model.Task;
import tn.isims.studenthubtn.tp.studenthub.utils.LoginThrottle;
import tn.isims.studenthubtn.tp.studenthub.utils.TaskUi;

/** TP 8 — Axe 6 : dates limites, tâches en retard, export CSV et blocage de connexion. */
public class TaskLogicTest {

    private static String inDays(int days) {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_MONTH, days);
        return TaskUi.toIso(c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
    }

    private static Task task(String due, String status) {
        return new Task("Rapport TP", "", due, Task.PRIORITY_HIGH, status, 1, 1);
    }

    @Test
    public void toIso_padsMonthAndDay() {
        assertEquals("2026-01-05", TaskUi.toIso(2026, Calendar.JANUARY, 5));
        assertEquals("2026-12-31", TaskUi.toIso(2026, Calendar.DECEMBER, 31));
    }

    @Test
    public void daysUntil_countsWholeDays() {
        assertEquals(0, TaskUi.daysUntil(TaskUi.todayIso()));
        assertEquals(3, TaskUi.daysUntil(inDays(3)));
        assertEquals(-2, TaskUi.daysUntil(inDays(-2)));
        assertEquals(Long.MAX_VALUE, TaskUi.daysUntil(""));
        assertEquals(Long.MAX_VALUE, TaskUi.daysUntil("pas-une-date"));
    }

    @Test
    public void overdue_onlyWhenPastAndNotDone() {
        assertTrue(TaskUi.isOverdue(task(inDays(-1), Task.STATUS_TODO)));
        assertTrue(TaskUi.isOverdue(task(inDays(-1), Task.STATUS_IN_PROGRESS)));
        assertFalse(TaskUi.isOverdue(task(inDays(-1), Task.STATUS_DONE)));
        assertFalse(TaskUi.isOverdue(task(TaskUi.todayIso(), Task.STATUS_TODO)));
        assertFalse(TaskUi.isOverdue(task(inDays(5), Task.STATUS_TODO)));
    }

    @Test
    public void csvEscape_protectsSeparatorsAndQuotes() {
        assertEquals("simple", DataTransfer.csvEscape("simple"));
        assertEquals("\"a;b\"", DataTransfer.csvEscape("a;b"));
        assertEquals("\"il dit \"\"bonjour\"\"\"", DataTransfer.csvEscape("il dit \"bonjour\""));
        assertEquals("\"ligne1\nligne2\"", DataTransfer.csvEscape("ligne1\nligne2"));
        assertEquals("", DataTransfer.csvEscape(null));
    }

    @Test
    public void toCsv_writesHeaderAndOneLinePerTask() {
        Task t = task("2026-12-20", Task.STATUS_TODO);
        t.setSubjectName("Mobile");
        String csv = DataTransfer.toCsv(Arrays.asList(t, t), new String[]{"Titre", "Matière", "Date", "P", "S", "D"});
        String[] lines = csv.split("\r\n");
        assertEquals(3, lines.length);
        assertTrue(lines[0].endsWith("Titre;Matière;Date;P;S;D"));
        assertEquals("Rapport TP;Mobile;2026-12-20;HIGH;TODO;", lines[1]);
    }

    @Test
    public void loginLock_doublesAndIsCapped() {
        assertEquals(30_000L, LoginThrottle.lockDurationMs(1));
        assertEquals(60_000L, LoginThrottle.lockDurationMs(2));
        assertEquals(120_000L, LoginThrottle.lockDurationMs(3));
        assertEquals(15 * 60_000L, LoginThrottle.lockDurationMs(20));
    }
}
