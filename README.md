# 🎵 Salon Musical

Juke-box collaboratif Android : une **file d'attente partagée en temps réel**, où chacun
peut ajouter des sons et tout le monde voit la même file. Lecture universelle via un lecteur
YouTube intégré (gratuit, pas besoin de Premium) + bouton « Ouvrir dans Spotify » pour ceux
qui préfèrent leur appli.

Modèle : **file partagée, chacun sa plateforme**. La sync n'est pas au millimètre — tout le
monde est sur le même morceau, à peu près au même endroit (alignement via un timestamp partagé).

## Stack
- Kotlin + Jetpack Compose (Material 3)
- Firebase Firestore (file/salon temps réel) + Auth anonyme
- Lecteur : `androidyoutubeplayer` (IFrame, aucune clé requise pour la lecture)
- Recherche : YouTube Data API v3 (Retrofit) — clé requise
- Coil (miniatures), Navigation Compose, MVVM

---

## ⚙️ Mise en route (3 trucs à brancher)

### 1) Firebase
1. Va sur https://console.firebase.google.com → **Créer un projet**.
2. Ajoute une app Android avec le package exact : **`com.shaun.salonmusical`**.
3. Télécharge le **`google-services.json`** et place-le dans **`app/`**.
   *(Non inclus dans le zip — Android Studio affichera une erreur « google-services.json is missing » tant qu'il n'est pas là, c'est normal.)*
4. Dans la console Firebase → **Authentication** → Sign-in method → active **Anonyme**.
5. **Firestore Database** → Créer une base (mode production ou test).
6. Onglet **Rules** → colle le contenu de `firestore.rules` (à la racine du projet) → Publier.

### 2) Clé YouTube Data API
1. https://console.cloud.google.com → ton projet → **APIs & Services**.
2. Active **YouTube Data API v3**.
3. **Credentials** → Create credentials → **API key**.
4. Ouvre `local.properties` (créé auto par Android Studio) et ajoute :
   ```
   YOUTUBE_API_KEY=AIzaSy...ta_cle...
   ```
   *(Sans clé, la recherche est désactivée mais « Ajouter par lien » marche quand même.)*

### 3) Ouvrir & lancer
1. Ouvre le dossier dans **Android Studio** (« Open »).
2. Laisse Android Studio gérer le Gradle wrapper / la version de Gradle s'il te le propose.
3. Sync Gradle → Run sur un téléphone/émulateur (minSdk 24).

---

## 🎮 Utilisation
- **Créer** un salon → tu obtiens un code à 4 lettres. Partage-le (bouton partage).
- Tes potes **rejoignent** avec le code + un pseudo.
- **Cherche** un son (ou ajoute par lien YouTube via l'icône 🔗) → il rentre dans la file.
- Le 1er son ajouté se lance tout seul. Tape une ligne de la file pour la jouer maintenant.
- Play/pause/suivant sont partagés (tout le monde peut piloter).
- **Ouvrir dans Spotify** lance une recherche du titre dans l'appli Spotify.

## 📝 Notes
- **Spotify** : la lecture synchronisée native est impossible (le SDK exige Premium + pas de
  flux audio brut). D'où le choix : lecteur YouTube comme socle universel + deep-link Spotify.
- **Quota YouTube** : une recherche coûte 100 unités (quota gratuit ≈ 10 000/jour → ~100
  recherches/jour). L'ajout par lien ne coûte quasi rien.
- Le créateur du salon est « l'hôte » : lui seul fait avancer la file automatiquement en fin de
  morceau (évite que deux clients sautent un titre en même temps).

## 💡 Pistes d'évolution
- Vote pour skip, réactions emoji, avatars (style blob).
- Résolution Spotify précise (track id via l'API search en client-credentials).
- Mode hôte verrouillé pour les contrôles.
- Port web pour rejoindre via simple lien (comme Void Odyssey).
