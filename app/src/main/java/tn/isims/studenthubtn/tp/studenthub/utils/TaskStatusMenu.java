package tn.isims.studenthubtn.tp.studenthub.utils;

import android.content.Context;
import android.view.View;
import android.widget.PopupMenu;

import tn.isims.studenthubtn.tp.studenthub.R;
import tn.isims.studenthubtn.tp.studenthub.model.Task;

/** Liste déroulante du statut d'une tâche (À faire / En cours / Terminée), partagée par la liste et l'accueil. */
public final class TaskStatusMenu {

    public interface OnStatusChosen { void onChosen(String newStatus); }

    private TaskStatusMenu() {}

    public static void show(Context context, View anchor, Task task, OnStatusChosen callback) {
        PopupMenu menu = new PopupMenu(context, anchor);
        menu.inflate(R.menu.menu_task_status);
        // Le statut actuel est coché
        menu.getMenu().setGroupCheckable(0, true, true);
        int current = Task.STATUS_DONE.equals(task.getStatus()) ? R.id.status_done
                : Task.STATUS_IN_PROGRESS.equals(task.getStatus()) ? R.id.status_in_progress : R.id.status_todo;
        menu.getMenu().findItem(current).setChecked(true);
        menu.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            String status = id == R.id.status_done ? Task.STATUS_DONE
                    : id == R.id.status_in_progress ? Task.STATUS_IN_PROGRESS : Task.STATUS_TODO;
            if (!status.equals(task.getStatus())) callback.onChosen(status);
            return true;
        });
        menu.show();
    }
}
