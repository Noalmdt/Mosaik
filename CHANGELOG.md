# Changelog — Mosaïk

Format : [Keep a Changelog](https://keepachangelog.com/fr/1.1.0/). Les versions suivent un numéro simple `0.x.y` tant que le projet n'est pas publié.

## [Non publié]

### Optimisé

- Session 36 : calcul des catégories automatiques en un seul passage au lieu de six (`VirtualAlbumSummaries.kt`), avec compteurs, couvertures et départage identiques.
- Session 36 : `sampleSizeFor` extrait dans le domaine pur et partagé avec `LocalAnalysisIndexer`, avec 3 tests JVM dédiés.
- Session 36 : bascule d'un favori ne recopie plus toute la visionneuse ni la sélection.
- Session 36 : restauration lit une seule fois les JSON coffre/corbeille au lieu de les décoder deux fois.
- Build `BUILD SUCCESSFUL in 11m 41s`, **159 tests JVM verts sur 29 suites** (7 nouveaux tests), APK debug de **131 249 451 octets** (755 entrées, 20 dex). Aucun appareil connecté ; modifications locales non commitées ni poussées ; aucune clé release.

## [0.2.0-dev] - 2026-11-30

- Publication initiale du dépôt public `Noalmdt/Mosaik` (commit `7cca49c`, signalement privé de vulnérabilité activé), après vérification de l'absence de secrets, de médias personnels et d'adresses privées dans l'historique. Les corrections ci-dessous sont **publiées sur `main` le 2026-11-30**, après le commit initial `7cca49c`.

### Corrigé

- Reconnaissance faciale : les boîtes BlazeFace sans points faciaux confirmés ne comptent plus comme des visages ; validation géométrique ajoutée (`FaceRect` / `FaceGeometry`) et seuils ajustés (`0,45` / `0,3`, Landmarker `0,4`) sans perdre les visages de groupe observés à `0,44` sur le WP56.
- Recadrage des portraits dans « Personnes » : la boîte faciale normalisée est enregistrée comme champ optionnel dans `face_data.enc` (format version 1 inchangé) et appliquée à l'affichage ; les 26 visages / 16 personnes existants restent lisibles et affichent la photo entière s'ils n'ont pas de boîte.
- Plantage avec un grand nombre de visages : chiffrement/déchiffrement AES-GCM par blocs de 64 KiB dans `SecureFaceStore`, sans changement de format ni de clé.
- Session 32 : `AnalysisViewModel` lit désormais l'arrêt d'une analyse de façon thread-safe (`@Volatile`) et charge son état initial hors du thread UI.

### Ajouté

- Compteurs « Personnes enregistrées / visages enregistrés » sur l'écran « Personnes » et 7 tests JVM de validation géométrique.
- Build vérifié (session 30) : **118 tests JVM réussis**, APK debug de **128 848 857 octets** avec modèles et icône lanceur présents. Aucun appareil connecté : installation et validation matérielle en attente.
- Phase 6 V1 — IA locale 100 % locale : écran « Analyse locale », heuristiques de qualité (flou, exposition, contraste, cadrage approximatif), doublons exacts (SHA-256) et similaires (dHash 64 bits), tags à partir des métadonnées déjà présentes. Aucun modèle externe, réseau ou permission ajouté ; aucun média supprimé ou modifié automatiquement.
- Analyse à la demande : limite configurable 25 / 50 / 100 médias par passage, arrêt propre, conservation des résultats partiels ; stockage chiffré séparé `analysis_data.enc` (AES-GCM par blocs, clé Keystore dédiée), sans effet sur `face_data.enc` ni `face_scanned.enc`.
- 17 nouveaux tests JVM (135 au total) ; APK debug de **128 987 852 octets** (511 entrées, modèles et icône vérifiés). Aucun appareil connecté : installation et validation matérielle en attente.
- Session 32 : accessibilité TalkBack et cibles tactiles 48 dp sur les contrôles principaux, nouveau composable `ThumbnailImage` bornant le décodage Coil des vignettes, extraction de `MediaVolumes.collectionUris` pour tests JVM. **144 tests au total**, APK debug de **128 959 495 octets** (511 entrées, modèles vérifiés), non installé faute d'appareil connecté.
- Session 33 : lecteur vidéo **local intégré** avec AndroidX Media3 1.5.1 (`ExoPlayer` + `PlayerView`) — nouveau `VideoPlayerDialog` avec lecture/pause, barre de progression, sauts −10 s / +10 s, bouton Retour et reprise de la position après rotation (`rememberSaveable`). Le tap sur une vidéo et le bouton « Lire » ouvrent ce lecteur ; la visionneuse d'image est fermée au préalable. Un repère « ▶ Lire la vidéo » distingue les vidéos dans la visionneuse. Aucune permission ni accès réseau supplémentaire ; l'ancien `Intent.ACTION_VIEW` n'est plus utilisé pour les vidéos. Build `BUILD SUCCESSFUL in 15m 44s`, **144 tests JVM verts**, APK debug de **131 104 509 octets** (755 entrées, 20 dex ; `androidx/media3/exoplayer/ExoPlayer`, `androidx/media3/ui/PlayerView` et `VideoPlayerDialog` vérifiés dans `classes12.dex`, Media3 aussi dans `classes18.dex`, trois modèles présents), non installé faute d'appareil connecté.
- Session 34 : **catégories automatiques** dans l'écran Albums (Vidéos, Images, Captures, Téléchargements, Récents, Favoris) calculées depuis l'index local, **sans nouvelle table ni migration Room**. Règles pures testables en JVM, filtre SQL optionnel `category`/`recentSince`, couvertures réelles, navigation `album?folder=…&volume=…&category=…` et puce « Catégorie : … ». Le lecteur vidéo local gagne la **vitesse de lecture** (1×, 1,25×, 1,5×, 2×, 0,75×), la **sourdine**, le **masquage des barres système** et des **messages d'erreur traduits** (fonction pure couverte par 3 tests). Nouveau **`GUIDE_UTILISATEUR.md`**. **Licences** : inventaire des dépendances transitives ajouté à `THIRD_PARTY_LICENSES.md` §2.1 (Media3, Guava, jsr305, protobuf-javalite, Flogger, Datatransport, OkHttp/Okio), avec contrôle des `classes*.dex`. **CI** : `.github/workflows/ci.yml` (JDK 17, SDK Android, cache Gradle open source, tests JVM et APK debug en artefacts de 7 jours, aucun secret), déclenché par la publication du 2026-11-30 et **vert sur les deux runs** (`e2c8f41` puis `86c92aa`). Build `BUILD SUCCESSFUL in 6m 31s`, **152 tests JVM verts sur 27 suites**, APK debug de **131 247 757 octets** (755 entrées, 20 dex, trois modèles intacts), non installé faute d'appareil connecté.
- Aucune version release signée n'est encore produite.

### Validé sur le WP56 (session 35)

- APK debug de la session 34 (**131 247 757 octets**) installé par `adb install -r` → **Success** et lancé (`Status: ok`, `LaunchState: COLD`) sur Android 15 / SDK 35.
- **Catégories automatiques** : cartes réelles **Vidéos 723**, **Images 5112**, **Captures 316**, **Téléchargements 25**, **Récents 37** ; **Favoris omis** faute de favori local. Ouverture avec puce « Catégorie : … », vignettes cohérentes (Vidéos 16 visibles ; Images 32 avec 0 vidéo ; Téléchargements 16 images ; Récents 24 images + 6 vidéos visibles) et « Effacer » qui rétablit la grille mixte.
- **Lecteur vidéo** : cycle de vitesse `1.0 → 1.25 → 1.5 → 2.0 → 0.75 → 1.0`, sourdine/réactivation, masquage/réaffichage des barres système, sauts −10 s / +10 s ; **AudioTrack Mosaïk `state:started` à 48 kHz stéréo** attestant la lecture réelle ; libération du player à la fermeture (plus aucun AudioTrack Mosaïk). **`fatal_count=0`, aucune ANR.**
- **Accessibilité** : TalkBack installé mais non activé ; content-descriptions des contrôles du lecteur présentes. Synthèse vocale réelle, niveau CPU/RAM/batterie et rendu visuel du plein écran non mesurés (aucune capture d'écran de médias personnels).

## [0.1.0-dev] - 2026-11-29

Version de développement installée et partiellement validée techniquement sur l'appareil de référence. Build `assembleDebug` vert, 111 tests JVM réussis, APK debug de 129 502 442 octets. Aucune release signée ni tag public.

### Ajouté

- Galerie chronologique, vignettes, sélection multiple, partage et export SAF, favoris et recherche par nom/date/dossier.
- Albums par dossier, visionneuse plein écran et panneau EXIF avec GPS local si présent dans le fichier.
- Éditeur V1 : rotation, symétrie, recadrage, filtres, annuler/rétablir et export copie JPEG/PNG sans écraser l'original.
- Corbeille applicative avec restauration contrôlée par SHA-256 et suppression définitive confirmée.
- Coffre médias chiffré : AES-256-GCM + Android Keystore, index Room chiffré avec SQLCipher 4.9.0, PIN/biométrie, `FLAG_SECURE`, verrouillage automatique et garde-fou d'espace.
- Reconnaissance faciale locale : détection, embeddings, regroupement, nommage/fusion, conservation du format `face_data.enc` (26 visages / 16 personnes sur l'appareil de référence).
- Analyse des photos non testées : bouton unique, progression, arrêt propre, mémorisation des photos sans visage dans `face_scanned.enc`, réglage « Analyse automatique » désactivé par défaut et déclenché à l'ouverture de « Personnes ».
- Sauvegarde/restauration locale chiffrée par mot de passe, avec catégories au choix et manifeste SHA-256.
- Migration locale entre téléphones : QR code, code de jumelage, TLS mutuel, fusion sans suppression.
- Thèmes Système/Clair/Sombre et icône vectorielle adaptive.

### Non terminé

- Validation réelle de la migration entre deux appareils et de l'USB OTG (matériel indisponible).
- Lecteur vidéo intégré : reporté dans cette version 0.1.0-dev, puis codé en session 33 et publié sur `main` le 2026-11-30 avec les sessions 30-35 (voir `[0.2.0-dev]`). Recherche sémantique et souvenirs automatiques toujours reportés.
- Aucune clé de signature release : uniquement des APK debug.
