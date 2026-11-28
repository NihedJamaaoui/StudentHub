package tn.isims.studenthubtn.tp.studenthub.adapter;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import tn.isims.studenthubtn.tp.studenthub.R;
import tn.isims.studenthubtn.tp.studenthub.model.Subject;
import tn.isims.studenthubtn.tp.studenthub.utils.UiUtils;

public class SubjectAdapter extends RecyclerView.Adapter<SubjectAdapter.VH> {

    public interface OnItemClickListener { void onClick(Subject s); }

    // Couleurs des pastilles : (fond, texte). Chaque matiere garde toujours la meme couleur.
    private static final int[][] AVATAR_COLORS = {
            {R.color.sh_card_subjects, R.color.sh_card_subjects_icon},
            {R.color.sh_card_tasks, R.color.sh_card_tasks_icon},
            {R.color.sh_card_deadlines, R.color.sh_card_deadlines_icon},
            {R.color.sh_card_profile, R.color.sh_card_profile_icon},
    };

    private final List<Subject> allItems = new ArrayList<>();   // toutes les matieres
    private final List<Subject> shownItems = new ArrayList<>(); // matieres affichees (apres recherche)
    private final OnItemClickListener listener;
    private String query = "";

    public SubjectAdapter(List<Subject> list, OnItemClickListener listener) {
        this.listener = listener;
        setItems(list);
    }

    /** Remplace la liste (par exemple apres un ajout ou une suppression). */
    public void setItems(List<Subject> list) {
        allItems.clear();
        if (list != null) allItems.addAll(list);
        filter(query);
    }

    /** Recherche par nom, code ou enseignant. */
    public void filter(String text) {
        query = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        shownItems.clear();
        for (Subject s : allItems) {
            if (query.isEmpty() || contains(s.getName()) || contains(s.getCode())
                    || contains(s.getTeacher())) {
                shownItems.add(s);
            }
        }
        notifyDataSetChanged();
    }

    private boolean contains(String value) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }

    /** Nombre total de matieres (sans tenir compte de la recherche). */
    public int getTotalCount() { return allItems.size(); }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_subject, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Subject s = shownItems.get(position);
        Context ctx = h.itemView.getContext();

        h.name.setText(s.getName());
        h.code.setText(s.getCode());

        boolean noTeacher = s.getTeacher() == null || s.getTeacher().trim().isEmpty();
        h.teacher.setText(noTeacher ? ctx.getString(R.string.no_teacher) : s.getTeacher());
        h.teacher.setAlpha(noTeacher ? 0.6f : 1f);

        // Pastille coloree avec les initiales du code
        int[] colors = AVATAR_COLORS[Math.floorMod(
                s.getCode() == null ? 0 : s.getCode().hashCode(), AVATAR_COLORS.length)];
        h.avatar.setText(UiUtils.initials(s.getCode()));
        h.avatar.setBackgroundTintList(
                ColorStateList.valueOf(ContextCompat.getColor(ctx, colors[0])));
        h.avatar.setTextColor(ContextCompat.getColor(ctx, colors[1]));

        h.itemView.setContentDescription(s.getName() + ", " + s.getCode());
        h.itemView.setOnClickListener(v -> listener.onClick(s));
    }

    @Override public int getItemCount() { return shownItems.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView avatar, name, code, teacher;
        VH(@NonNull View v) {
            super(v);
            avatar = v.findViewById(R.id.tvSubjectAvatar);
            name = v.findViewById(R.id.tvSubjectName);
            code = v.findViewById(R.id.tvSubjectCode);
            teacher = v.findViewById(R.id.tvSubjectTeacher);
        }
    }
}
