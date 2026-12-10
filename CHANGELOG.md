# Historique des versions

## 2.1 — TP 8 : notes, recherche et accessibilité
### Ajouté
- Notes et moyennes : notes avec coefficient dans chaque matière, moyenne pondérée, moyenne générale et mention.
- Écran « Mes notes » et carte « Ma moyenne » sur l'accueil.
- Recherche globale dans les matières et les tâches (depuis l'accueil).
- Animation d'apparition des listes de matières et de tâches.
- Les notes sont incluses dans la sauvegarde / restauration JSON.
- Release automatique : une étiquette `v*` publie l'APK sur GitHub.
- Tests unitaires des calculs de moyennes (GradeCalculatorTest).

### Accessibilité
- Lecteur d'écran : retard des tâches annoncé (pas seulement en rouge), cartes de moyennes décrites en une phrase, titres de section signalés.

### Performance
- Index SQLite sur les matières et les notes ; recherche lancée 300 ms après la dernière lettre tapée.

### Base de données
- Version 3 : ajout de la table `grades`, **sans modifier ni effacer les données existantes**.

## 2.0 — TP 8 : qualité, sécurité et professionnalisation
### Ajouté
- Rappels quotidiens des échéances (notification vers 8 h, reprogrammés après redémarrage).
- Export des tâches en CSV ; sauvegarde et restauration des données en JSON.
- Choix du thème : clair, sombre ou comme le téléphone.
- Indicateur de robustesse du mot de passe à l'inscription.
- Tests unitaires (validation, mots de passe, dates, CSV, blocage de connexion).
- Intégration continue GitHub Actions : tests + APK à chaque push.

### Sécurité
- Mots de passe protégés par PBKDF2 (20 000 itérations, sel aléatoire) ; anciens comptes convertis automatiquement.
- Connexion bloquée 30 s après 5 échecs (délai doublé à chaque nouvelle série).
- Nouveaux mots de passe : 8 caractères minimum, lettres et chiffres.
- Session expirée après 30 jours sans utilisation.
- Matières : lecture, modification et suppression limitées à leur propriétaire.
- Base de données et préférences exclues des sauvegardes cloud Android.

### Performance
- Une seule connexion SQLite partagée (`DatabaseHelper.getInstance`) au lieu d'une ouverture/fermeture par requête.
- Export, sauvegarde et restauration exécutés en arrière-plan.

## 1.2 — Navigation
- Barre de navigation du bas (Accueil, Matières, Tâches, Profil), choix de la langue, filtres par cadres.

## 1.1 — TP 7 : gestion des tâches
- Tâches liées aux matières : ajout, liste, détail, modification, statut, suppression, filtres, retards.
- Profil : nom, mot de passe, suppression du compte.

## 1.0 — TP 5 et 6
- Comptes utilisateurs, gestion des matières, SQLite.
