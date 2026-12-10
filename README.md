# StudentHub

Application Android (Java) qui aide l'étudiant à organiser sa vie universitaire :
matières, tâches et devoirs, échéances, rappels et suivi de sa progression.

![Android CI](https://github.com/NihedJamaaoui/StudentHub/actions/workflows/android-ci.yml/badge.svg)

## Auteur
Nihed Jamaoui — nihedjamaoui2002@gmail.com

## Version actuelle : 2.1 (TP 8)

| Domaine | Fonctionnalités |
|---|---|
| Compte | Inscription, connexion, profil, changement de mot de passe, suppression du compte |
| Matières | Ajout, modification, suppression, recherche, détail avec ses tâches et ses notes |
| Notes et moyennes (v2.1) | Notes avec coefficient, moyenne par matière, moyenne générale, mention |
| Recherche globale (v2.1) | Un seul champ pour retrouver une matière ou une tâche |
| Tâches (TP 7) | Ajout, liste, détail, modification, statut, suppression, filtres, tri, retards, compteurs |
| Rappels (TP 8) | Notification chaque matin : tâches du jour, du lendemain et en retard |
| Mes données (TP 8) | Export CSV des tâches, sauvegarde et restauration JSON |
| Préférences (TP 8) | Thème clair / sombre / système, langue français / anglais |
| Sécurité (TP 8) | Mots de passe PBKDF2, blocage après 5 essais, mots de passe forts, session de 30 jours, données exclues des sauvegardes cloud |
| Accessibilité (v2.1) | Descriptions pour lecteur d'écran, titres de section, retards annoncés, animations des listes |
| Qualité (TP 8) | Tests unitaires, intégration continue GitHub Actions (tests + APK), Release automatique |

## Technologies
- Android (Java 11), Android Studio, Gradle (Kotlin DSL)
- Material Components 3 (BottomNavigationView, MaterialSwitch, Chips, Cards…)
- SQLite (`SQLiteOpenHelper`, clés étrangères, index)
- AlarmManager + notifications (`NotificationCompat`)
- Storage Access Framework (export / import de fichiers)
- JUnit 4, GitHub Actions

## Architecture
```
tn.isims.studenthubtn.tp.studenthub
├── *Activity.java        écrans (connexion, accueil, matières, tâches, profil…)
├── StudentHubApp.java    démarrage : thème, canal de notification, rappels
├── adapter/              affichage des listes (RecyclerView)
├── dao/                  accès SQLite (UserDAO, SubjectDAO, TaskDAO, GradeDAO)
├── db/                   DatabaseHelper (instance unique, versions du schéma)
├── data/                 DataTransfer : export CSV, sauvegarde / restauration JSON
├── model/                User, Subject, Task, Grade
├── reminders/            ReminderScheduler, ReminderReceiver, BootReceiver
└── utils/                Validator, PasswordUtils, LoginThrottle, SessionManager, GradeCalculator, GradeUi,
                          AppPrefs, BottomNav, TaskForm, TaskUi, UiUtils…
```

## Lancer le projet
1. `git clone https://github.com/NihedJamaaoui/StudentHub.git`
2. Ouvrir le dossier dans **Android Studio** (File → Open) et laisser Gradle synchroniser.
3. Lancer sur un téléphone ou un émulateur (Android 7.0 / API 24 minimum) avec **Run ▶**.

## Lancer les tests
- Android Studio : clic droit sur `app/src/test` → **Run 'Tests in…'**
- Terminal : `./gradlew testDebugUnitTest` (Windows : `gradlew.bat testDebugUnitTest`)

À chaque `git push` sur `main`, GitHub Actions relance les tests et produit l'APK
(onglet **Actions** du dépôt → dernier passage → *Artifacts*).

## Publier une version
```
git tag v2.1
git push origin v2.1
```
Le workflow `release.yml` lance les tests, compile l'APK et crée une **Release**
GitHub avec le fichier `StudentHub-v2.1.apk` à télécharger.

## Historique des versions
Voir [CHANGELOG.md](CHANGELOG.md).
