package tn.isims.studenthubtn.tp.studenthub.utils;

import android.app.Activity;
import android.content.Intent;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import tn.isims.studenthubtn.tp.studenthub.HomeActivity;
import tn.isims.studenthubtn.tp.studenthub.ProfileActivity;
import tn.isims.studenthubtn.tp.studenthub.R;
import tn.isims.studenthubtn.tp.studenthub.SubjectsActivity;
import tn.isims.studenthubtn.tp.studenthub.TasksActivity;

/**
 * Barre de navigation du bas (Accueil · Matières · Tâches · Profil).
 * L'icône de la page actuelle est mise en évidence pour savoir où l'on se trouve.
 */
public final class BottomNav {

    private BottomNav() {}

    /**
     * Pour les 4 pages principales (Accueil, Matières, Tâches, Profil).
     * L'onglet de la page est mis en évidence ; le toucher à nouveau ne fait rien.
     */
    public static void setup(Activity activity, int currentItemId) {
        BottomNavigationView nav = activity.findViewById(R.id.bottomNav);
        if (nav == null) return;
        nav.setSelectedItemId(currentItemId);
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == currentItemId) return true;   // déjà sur cette page
            open(activity, id, false);
            // false : cette page garde SON onglet en évidence (utile au retour en arrière)
            return false;
        });
        // Toucher à nouveau l'onglet actuel ne fait rien
        nav.setOnItemReselectedListener(item -> { });
    }

    /**
     * Pour tous les autres écrans (fiche d'une matière, d'une tâche, formulaires, notes, recherche).
     * L'onglet « parent » est mis en évidence pour savoir dans quelle partie de l'appli on se trouve,
     * et TOUS les onglets sont actifs : toucher l'onglet parent ramène à sa liste.
     * Exemple : depuis la fiche d'une matière, « Matières » ramène à la liste des matières.
     */
    public static void setupChild(Activity activity, int parentItemId) {
        BottomNavigationView nav = activity.findViewById(R.id.bottomNav);
        if (nav == null) return;
        nav.setSelectedItemId(parentItemId);
        nav.setOnItemSelectedListener(item -> {
            open(activity, item.getItemId(), true);
            return false;
        });
        // L'onglet déjà en évidence (le parent) doit aussi ramener à sa page
        nav.setOnItemReselectedListener(item -> open(activity, item.getItemId(), true));
    }

    private static void open(Activity activity, int itemId, boolean fromChild) {
        Class<?> target = itemId == R.id.nav_subjects ? SubjectsActivity.class
                : itemId == R.id.nav_tasks ? TasksActivity.class
                : itemId == R.id.nav_profile ? ProfileActivity.class
                : HomeActivity.class;
        Intent i = new Intent(activity, target);
        if (fromChild || target == HomeActivity.class) {
            // On revient sur la page sans empiler d'écrans : les écrans ouverts au-dessus sont fermés
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        } else {
            // Une page déjà ouverte est ramenée devant au lieu d'être recréée
            i.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        }
        activity.startActivity(i);
        activity.overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }
}
