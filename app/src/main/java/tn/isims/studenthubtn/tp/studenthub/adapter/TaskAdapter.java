package tn.isims.studenthubtn.tp.studenthub.adapter;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;

import tn.isims.studenthubtn.tp.studenthub.R;
import tn.isims.studenthubtn.tp.studenthub.model.Task;
import tn.isims.studenthubtn.tp.studenthub.utils.TaskUi;

/** Affiche les tâches dans un RecyclerView (Exercice 5 + améliorations visuelles de l'Exercice 9). */
public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.VH> {

    public interface Listener {
        void onClick(Task t);
        /** Appui sur la case ronde : terminée <-> à faire. */
        void onToggleDone(Task t);
        /** Appui sur la pastille de statut : choisir un autre statut. */
        void onStatusClick(Task t, View anchor);
    }

    private final List<Task> items = new ArrayList<>();
    private final Listener listener;

    public TaskAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setItems(List<Task> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_task, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Task t = items.get(position);
        Context ctx = h.itemView.getContext();
        boolean done = t.isDone();
        boolean overdue = TaskUi.isOverdue(t);

        // Titre : barré et atténué quand la tâche est terminée
        h.title.setText(t.getTitle());
        h.title.setPaintFlags(done ? h.title.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG
                : h.title.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
        h.title.setAlpha(done ? 0.55f : 1f);

        h.subject.setText(t.getSubjectCode() == null ? t.getSubjectName()
                : t.getSubjectName() + " · " + t.getSubjectCode());

        // Date : lisible (« 10 déc. 2026 · Dans 3 jours »), en rouge si la tâche est en retard
        String date = TaskUi.formatDate(ctx, t.getDueDate());
        if (!done) date += " · " + TaskUi.relative(ctx, t.getDueDate());
        h.date.setText(date);
        int dateColor = overdue ? ContextCompat.getColor(ctx, R.color.sh_error)
                : ContextCompat.getColor(ctx, R.color.sh_on_surface_variant);
        h.date.setTextColor(dateColor);
        h.dateIcon.setImageResource(overdue ? R.drawable.ic_warning : R.drawable.ic_event);
        h.dateIcon.setImageTintList(ColorStateList.valueOf(dateColor));

        // Priorité : couleur différente pour Faible / Moyenne / Élevée
        int[] pc = TaskUi.priorityColors(t.getPriority());
        h.priority.setText(TaskUi.priorityLabel(ctx, t.getPriority()));
        h.priority.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(ctx, pc[0])));
        h.priority.setTextColor(ContextCompat.getColor(ctx, pc[1]));
        h.priority.setVisibility(done ? View.GONE : View.VISIBLE);

        // Statut (appuyer pour le changer)
        int[] sc = TaskUi.statusColors(t.getStatus());
        int statusText = ContextCompat.getColor(ctx, sc[1]);
        h.status.setText(TaskUi.statusLabel(ctx, t.getStatus()));
        h.status.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(ctx, sc[0])));
        h.status.setTextColor(statusText);
        h.status.setCompoundDrawableTintList(ColorStateList.valueOf(statusText));
        h.status.setContentDescription(ctx.getString(R.string.change_status_for,
                TaskUi.statusLabel(ctx, t.getStatus())));
        h.status.setOnClickListener(v -> listener.onStatusClick(t, v));

        // Case ronde
        h.toggle.setImageResource(done ? R.drawable.ic_check_circle : R.drawable.ic_radio_unchecked);
        h.toggle.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(ctx,
                done ? R.color.sh_status_done : R.color.sh_primary)));
        h.toggle.setContentDescription(ctx.getString(done ? R.string.mark_todo : R.string.mark_done));
        h.toggle.setOnClickListener(v -> listener.onToggleDone(t));

        // Carte : contour rouge pour les tâches en retard
        h.card.setStrokeWidth(overdue ? ctx.getResources().getDimensionPixelSize(R.dimen.task_overdue_stroke) : 0);
        h.card.setStrokeColor(ContextCompat.getColor(ctx, R.color.sh_error));

        h.itemView.setContentDescription(t.getTitle() + ", " + t.getSubjectName() + ", "
                + TaskUi.formatDate(ctx, t.getDueDate()) + ", "
                + TaskUi.priorityLabel(ctx, t.getPriority()) + ", " + TaskUi.statusLabel(ctx, t.getStatus()));
        h.itemView.setOnClickListener(v -> listener.onClick(t));
    }

    public Task getItem(int position) { return items.get(position); }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final MaterialCardView card;
        final TextView title, subject, date, priority, status;
        final ImageView dateIcon;
        final ImageButton toggle;

        VH(@NonNull View v) {
            super(v);
            card = v.findViewById(R.id.cardTask);
            title = v.findViewById(R.id.tvTaskTitle);
            subject = v.findViewById(R.id.tvTaskSubject);
            date = v.findViewById(R.id.tvTaskDate);
            dateIcon = v.findViewById(R.id.ivTaskDate);
            priority = v.findViewById(R.id.tvTaskPriority);
            status = v.findViewById(R.id.tvTaskStatus);
            toggle = v.findViewById(R.id.btnToggleDone);
        }
    }
}
