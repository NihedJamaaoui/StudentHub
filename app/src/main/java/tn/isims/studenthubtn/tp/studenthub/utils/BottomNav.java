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

    public static void setup(Activity activity, int currentItemId) {
        BottomNavigationView nav = activity.findViewById(R.id.bottomNav);
        if (nav == null) return;
        nav.setSelectedItemId(currentItemId);
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == currentItemId) return true;   // déjà sur cette page

            Class<?> target = id == R.id.nav_subjects ? SubjectsActivity.class
                    : id == R.id.nav_tasks ? TasksActivity.class
                    : id == R.id.nav_profile ? ProfileActivity.class
                    : HomeActivity.class;
            Intent i = new Intent(activity, target);
            if (target == HomeActivity.class) {
                // L'accueil reste la base : on revient dessus sans empiler d'écrans
                i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            } else {
                // Une page déjà ouverte est ramenée devant au lieu d'être recréée
                i.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            }
            activity.startActivity(i);
            activity.overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            // false : cette page garde SON onglet en évidence (utile au retour en arrière)
            return false;
        });
        // Toucher à nouveau l'onglet actuel ne fait rien
        nav.setOnItemReselectedListener(item -> { });
    }
}
