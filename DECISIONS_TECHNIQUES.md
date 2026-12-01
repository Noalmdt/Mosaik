# DECISIONS_TECHNIQUES.md — Mosaïk

> Version 1 — créé le 2026-11-23.
> Statut des choix ci-dessous : **validés par l'auteur le 2026-11-23** (voir `CONTEXTE_PROJET.md` §8.1), sauf mention contraire.
> Ne pas confondre « version prévue » et « version réellement utilisée » : l'outillage est installé et les versions ci-dessous ont été validées par compilation (voir `ETAT_ACTUEL.md`).
> Les options écartées sont conservées à titre d'historique.
> **Chemin du projet : `<chemin-du-projet>` (sans accent).** Le chemin initial `<ancien-chemin-accentue>` a provoqué un échec de compilation AGP (`Your project path contains non-ASCII characters`). L'option `android.overridePathCheck=true` a été écartée : elle masque l'alerte mais reste risquée avec les dépendances natives prévues (SQLCipher, LiteRT). Le déplacement a été validé par l'auteur le 2026-11-23.

## 1. Analyse de l'environnement de développement (mesurée le 2026-11-23)

| Élément | Résultat réel observé | Conséquence |
| --- | --- | --- |
| Dossier `<ancien-chemin-accentue>` | Vide (0 entrée) | Aucun code ni document hérité |
| Système | Windows 11 Professionnel Éducation, build 10.0.26100 | Compatible Android SDK |
| CPU / RAM | AMD Athlon Silver 7120U, **2 cœurs** / 7,5 Go RAM | Builds Gradle lents à prévoir ; limiter les tâches parallèles et la taille du daemon Gradle |
| Espace disque | ~42,6 Go libres sur C: | Suffisant (SDK + dépendances + APK), mais à surveiller |
| Java | **JRE 8 uniquement** (`java 1.8.0_503`) ; aucun `javac` sur le PATH | **Bloquant** : JDK 17 nécessaire pour AGP 8.x |
| Android SDK | **Absent** (`%ANDROID_HOME%`/`%ANDROID_SDK_ROOT%` vides ; ni platform 35 ni build-tools trouvés) | **Bloquant** : installer cmdline-tools + platform + build-tools |
| Android Studio | Absent (`C:\Program Files\Android\Android Studio` inexistant) | Travailler en ligne de commande (Gradle wrapper) ; Studio facultatif |
| Platform-tools | Présents : `C:\Android\platform-tools\adb.exe`, version 37.0.1-15733141 | Utilisable tel quel |
| Appareil connecté | `adb devices` : **aucun appareil** | Aucun test sur matériel pour l'instant ; LDPlayer présent sur C: mais non vérifié comme émulateur fonctionnel |
| Cache Gradle | Présent, contient notamment **AGP 8.6.1** et des artefacts AndroidX | Réutiliser AGP 8.6.1 pour limiter les téléchargements |
| Réseau | `dl.google.com` HTTP 200, `repo1.maven.org` HTTP 200, `services.gradle.org` HTTP 200 | Téléchargement de l'outillage possible (aucune donnée personnelle impliquée) |

**Conclusion historique** : le projet était faisable mais une **phase 0 d'installation de l'outillage** était indispensable. Cette phase est **terminée et validée** le 2026-11-23 : outillage installé, compilation réussie, APK installé sur le WP56.

## 2. Chaîne de compilation retenue

Versions réellement **téléchargées, extraites et installées le 2026-11-23** :

| Composant | Version installée / retenue | Justification |
| --- | --- | --- |
| JDK | **Eclipse Temurin 17.0.21.1+2** (`javac 17.0.21.1`) | Exigence AGP 8.x ; téléchargé depuis l'API officielle Adoptium |
| Outils en ligne de commande Android | **cmdline-tools 23.0**, Android CLI `1.1.16919734` | Téléchargés depuis `dl.google.com` ; `sdkmanager` est déprécié mais fonctionne avec la syntaxe `platforms/android-35` |
| Gradle | **8.7** (`gradle-8.7-bin.zip`, 134 Mo) | Version associée à AGP 8.6.1 |
| Android Gradle Plugin | **8.6.1** | Déjà présent dans le cache Gradle ; minimise les téléchargements |
| Kotlin + plugin Compose compiler | **2.0.21** | Coordonné avec AGP 8.6.1 |
| Compose BOM | **2025.03.01** → Compose **1.7.8** | Compatible Kotlin 2.0.x ; version vérifiée dans le POM officiel Google Maven |
| compileSdk / targetSdk | **35 (Android 15)** | Aligné sur l'appareil de référence |
| **minSdk** | **26 (Android 8.0)** | Validé par l'auteur, voir §3 |
| Langage / UI | Kotlin, Jetpack Compose, Material 3 personnalisé | Recommandations de l'auteur |
| Navigation | Navigation Compose | Recommandation de l'auteur |
| Asynchrone | Coroutines + Flow | Recommandation de l'auteur |
| Persistance | Room + Paging 3 + DataStore | Requêtes structurées, listes longes, préférences typées |
| Médias | MediaStore, SAF, Coil ; vidéos lues localement par **AndroidX Media3 1.5.1** (`ExoPlayer` + `PlayerView`) depuis le 2026-11-30 | Le lecteur système (`ACTION_VIEW`) était le choix V1 ; il est remplacé par `VideoPlayerDialog.kt` pour fonctionner sans application externe. Voir `app/build.gradle.kts` |
| Tâches différées | Coroutines + Flow ; **WorkManager prévu initialement puis non retenu** | Aucune dépendance WorkManager dans `libs.versions.toml` |
| Crypto | Android Keystore + AES-GCM ; SQLCipher Community 4.9.0 pour la BDD privée (décision validée, **intégrée le 2026-11-25**) | Voir §6 |

> Toutes les versions sont figées dans `gradle/libs.versions.toml` (version catalog) et validées par compilation ; les écarts constatés sont documentés dans `ETAT_ACTUEL.md`.
>
> **Écart entre les choix initiaux et le code 0.1.0** : Hilt/Dagger, WorkManager, Kotlinx Serialization et AndroidX Security Crypto ne sont pas des dépendances du projet. L'architecture multi-modules décrite plus bas est la proposition initiale : l'implémentation livrée est un module unique `:app`. Les dépendances réellement embarquées sont listées dans `THIRD_PARTY_LICENSES.md`. Media3, initialement écarté en V1, a été réintroduit le 2026-11-30 (session 33) pour la lecture vidéo locale : le lecteur est désormais intégré à l'application et ne dépend plus d'une application système.

## 3. Choix de la version minimale d'Android (minSdk 26 — validé)

Raisons du choix de **API 26 / Android 8.0** plutôt que 21/23 ou 28+ :

- Jetpack Compose exige au minimum **API 23** (le minSdk par défaut est passé de 21 à 23 sur les versions récentes de Compose) ; API 26 le respecte largement.
- AndroidX Media3 (ExoPlayer) exige **API 21+**, AndroidX Biometric **API 23+** : API 26 couvre ces besoins.
- API 26 apporte des améliorations notables pour la sécurité (Keystore, AES/GCM), les notifications et JobScheduler, utiles aux opérations longues (indexation, analyses, migration).
- API 28+ serait nécessaire pour certaines fonctionnalités **optionnelles** (HEIF via `ImageDecoder` selon le matériel, AVIF à partir de API 31). Plutôt que d'exclure les appareils Android 8/9, ces formats seront **détectés à l'exécution** et signalés clairement s'ils ne peuvent pas être décodés (conforme à la règle « ne jamais prétendre qu'un format est pris en charge sans l'avoir vérifié »).
- L'appareil de référence est sous Android 15 : API 26 est donc largement compatible avec la cible.

**Option écartée** : minSdk 23 (couverture un peu plus large, mais davantage de cas particuliers anciens et de comportements Keystore hétérogènes).
**Option écartée** : minSdk 28+ (simplifierait HEIF, mais exclut inutilement des appareils encore courants).

## 4. Architecture logicielle proposée

### 4.1 Principes

- Architecture **multi-modules Gradle** : séparation stricte UI / métier / données / indexation / multimédia / IA / sécurité / sauvegarde / migration.
- Sens des dépendances : `:app` → `:feature:*` → `:domain:*` → `:data:*` → `:core:*`. Aucun module `core` ne dépend d'un module `feature`.
- Chaque écran : `ViewModel` exposant un `StateFlow<UiState>` + événements (`SharedFlow`), cas d'usage injectés via Hilt, aucune logique métier dans les composables.
- Opérations lourdes : coroutines sur `Dispatchers.IO`/`Default`, WorkManager pour le travail différé, Paging 3 pour les grilles, Coil pour les miniatures, aucun traitement sur le thread principal.
- Erreurs : types d'erreur métier explicites (`MediaResult`, `StorageResult`), `Result`/sealed classes, messages utilisateur compréhensibles, journalisation locale sans donnée personnelle.
- Reprise : journaux d'opérations idempotents (copie/déplacement/migration) stockés localement, avec état par étape.

### 4.2 Arborescence prévue

```
<chemin-du-projet>\
├── CONTEXTE_PROJET.md, DECISIONS_TECHNIQUES.md, ETAT_ACTUEL.md,
│   FEUILLE_DE_ROUTE.md, JOURNAL_DEVELOPPEMENT.md, PROCHAINES_ETAPES.md
├── settings.gradle.kts, build.gradle.kts, gradle.properties,
│   gradle/libs.versions.toml, gradlew, gradlew.bat
├── app/                          # Application, navigation, hôte Compose, thèmes
│   └── src/main/                 # AndroidManifest, MainActivity, MosaikApp
├── core/
│   ├── core-designsystem/        # Couleurs, typographie, espacements, composants communs
│   ├── core-common/              # Result, extensions, horloge, di, utilitaires
│   ├── core-model/               # Media, Album, Person, Tag, BackupManifest, TransferManifest
│   ├── core-database/            # Room : DAO, entités, migrations
│   ├── core-datastore/           # Préférences (thème, grille, sections, seuils IA)
│   ├── core-media/               # MediaStore, SAF, décodeurs, EXIF, empreintes
│   ├── core-security/            # Keystore, AES-GCM, coffre privé, verrou, FLAG_SECURE
│   ├── core-network-local/       # Serveur TLS local, découverte, jumelage, transfert resumable
│   └── core-testing/             # Fakes, règles de test, données de test
├── domain/
│   ├── domain-gallery/           # Indexation incrémentale, chronologie, albums, recherche, favouris
│   ├── domain-organization/      # Copie, déplacement, corbeille, tags, collections
│   ├── domain-privacy/           # Masquage, coffre, règles de confidentialité
│   ├── domain-ai/                # Visages, qualité, doublons, recherche sémantique
│   ├── domain-editor/            # Pipeline d'édition, historique, sauvegarde original
│   └── domain-transfer/          # Sauvegarde/restauration, migration, fusion, conflits
├── data/
│   ├── data-media/               # Repositories MediaStore + SAF
│   ├── data-index/               # Observateurs, WorkManager d'indexation, déduplication
│   ├── data-vault/               # Stockage chiffré privé + miniatures chiffrées
│   ├── data-ai/                  # Modèles LiteRT, embeddings, clustering, file d'analyse
│   └── data-transfer/            # Écriture manifestes, conteneurs chiffrés, reprise
├── feature/
│   ├── feature-home/             # Accueil personnalisable, sections réorganisables
│   ├── feature-gallery/          # Grille chronologique, albums, catégories
│   ├── feature-viewer/           # Visionneuse photo + panneau EXIF
│   ├── feature-video/            # Lecteur Media3
│   ├── feature-albums/           # Albums, collections, favoris
│   ├── feature-search/           # Recherche classique + sémantique (option)
│   ├── feature-memories/         # Souvenirs, carte locale, diaporama manuel
│   ├── feature-private/          # Médias masqués, albums privés, déverrouillage
│   ├── feature-editor/           # Éditeur photo
│   ├── feature-settings/         # Thèmes, grille, sections, analyse IA, permissions
│   ├── feature-backup/           # Export/import local
│   └── feature-migration/        # Écrans émetteur/récepteur, QR, récapitulatif, bilan
└── tests/                        # Tests unitaires, intégration, navigation, end-to-end
```

## 5. Stratégie de stockage et d'indexation

- **Stockage interne / médias partagés** : MediaStore (`Files`, `Images`, `Video`), `ContentObserver` + WorkManager pour une indexation incrémentale. Aucune lecture récursive de tout le stockage.
- **microSD / USB OTG** : SAF (`ACTION_OPEN_DOCUMENT_TREE`) avec `takePersistableUriPermission`, vérification de la disponibilité du volume à chaque accès, gestion explicite des supports retirés. `ACTION_OPEN_DOCUMENT`/`ACTION_CREATE_DOCUMENT` pour les opérations unitaires. Le 2026-11-25, l'indexation et l'affichage d'une image de test sur la microSD du WP56 ont été validés **sans changement de code** via `EXTERNAL_CONTENT_URI` (`volume_name=<volume-microsd>`) ; l'USB OTG reste non testé faute de clé. Le même jour, corbeille et coffre ont été validés sur la carte avec confirmation système, mais les restaurations replaçaient le média sur `external_primary`. Le 2026-11-25, l'auteur a choisi de **corriger** : le `volumeName` est conservé depuis `MediaStore.MediaColumns.VOLUME_NAME` jusque dans les index chiffrés, la base Room passe en version 2 avec migration additive, et la restauration cible la collection MediaStore du volume d'origine avec repli sur le stockage interne si le support est absent. Correctif codé, build vert (78 tests, 0 échec), APK 128 835 214 octets ; **validation matérielle effectuée sur le WP56** : les deux restaurations reviennent sur `volume_name=<volume-microsd>`.
- **Doublons** : clé stable = `(volume, documentId MediaStore)` ; détection des doublons réels par taille + empreinte partielle puis SHA-256 complet (calcul différé). Ne jamais indexer deux fois le même fichier.
- **Fichiers déplacés/supprimés** : rapprochement par documentId puis par empreinte ; statut `missing` conservé avant suppression logique de l'index.
- **Grande quantité de médias** : Paging 3 avec clés chronologiques, miniatures Coil avec cache disque borné, chargement progressif, aucune liste complète en mémoire.
- **Formats** : registre des capacités réelles du décodeur déterminé à l'exécution (`MediaExtractor`/`ImageDecoder`/décodeurs Media3). Formats non décodables → information claire dans l'UI, jamais d'écran vide ni d'erreur silencieuse. Aucune annonce de support HEIC/AVIF/RAW/TIFF avant vérification sur l'appareil réel. **Inventaire réel fait sur le WP56 le 2026-11-26 via `dumpsys media.player` et `dumpsys media.extractor`** : type image `image/vnd.android.heic` présent ; types vidéo AVC/HEVC/VP8/VP9/AV1/MPEG2/3GPP/MP4V présents ; extracteurs MP4/MOV/3GP/QTL, MKV/WEBM/MKA et MPEG-TS présents ; **aucun extracteur AVI listé et aucun type `image/avif` listé**. Il s'agit d'un inventaire des composants système, **pas d'un décodage réel de fichiers HEIC/AVIF/RAW/MKV/AVI/MOV par Mosaïk** : aucune prise en charge fonctionnelle n'est revendiquée tant qu'un fichier concret n'a pas été ouvert avec succès.
- **Opérations sur supports externes** : copie/déplacement transactionnels avec fichier temporaire puis rename atomique quand possible, journal d'étapes, reprise, contrôle d'espace libre, messages d'erreur explicites (support retiré, permissions expirées, espace insuffisant). **État réel le 2026-11-27 (session 27)** : le contrôle d'espace est **implémenté pour le stockage privé** uniquement. `StorageSpacePolicy` garde une réserve de 64 MiO et `InternalStorageSpaceGuard` lit `StatFs(filesDir.path).availableBytes` ; le garde-fou est appelé avant la copie vers la corbeille et avant le chiffrement vers le coffre (avec overhead GCM et aperçu en cache). Le message remonte par l'état d'erreur existant. 6 tests JVM couvrent la règle ; le chemin corbeille a été validé sur le WP56. Le chemin coffre reste à valider avec le PIN de l'auteur ; le support retiré, le journal et la reprise ne sont pas encore traités. **État réel le 2026-11-27 (session 28)** : les refus d'accès SAF sont désormais traduits par `SafAccessPolicy` pour l'export de copies, la création de la sauvegarde et la lecture du fichier de sauvegarde ; trois messages français disent de choisir de nouveau le dossier ou le fichier via Android. Les autres erreurs gardent leur message et leur cause. Aucune nouvelle permission ni réseau. 6 tests JVM couvrent la règle ; les parcours normaux ont été revérifiés sur le WP56, mais aucune URI réellement expirée n'a été déclenchée sur l'appareil.

## 6. Stratégie de sécurité et de confidentialité

- **Médias masqués** : simple exclusion de la galerie publique, sans chiffrement (fonction distincte des albums privés, à expliquer dans l'UI).
- **Albums privés** : chiffrement **réel** des fichiers (AES-256-GCM, clé aléatoire par fichier, IV unique, streaming par blocs pour les vidéos), clés protégées par Android Keystore (matériel quand disponible), miniatures et caches également chiffrés, aucun chemin en clair dans l'index public, `FLAG_SECURE` sur les écrans privés, verrouillage automatique après inactivité, PIN + biométrie via AndroidX Biometric.
- **Base de données privée — décision validée puis appliquée le 2026-11-25** : **SQLCipher Community Edition 4.9.0** (licence BSD-style avec attribution obligatoire dans l'application et la documentation) pour chiffrer la BDD Room, en plus du chiffrement AES-GCM des fichiers et miniatures.
  - Option écartée : coffre de fichiers chiffrés + métadonnées opaques dans Room (sans SQLCipher), moins de dépendances natives mais garanties plus faibles sur la liste des éléments privés.
  - Modalité de migration choisie par l'auteur : **reconstruction**, pas de rekey. Au premier lancement, l'ancien index en clair est détecté par l'en-tête `SQLite format 3\0` puis supprimé avec ses fichiers `-wal`, `-shm` et `-journal` ; l'index est recréé depuis MediaStore par `GalleryViewModel.init`. Aucun média ni favori n'est touché (les favoris sont lus dans MediaStore). La phrase secrète aléatoire de 32 octets est chiffrée par la clé Keystore non exportable `mosaik_db_key` dans `files/db_key.enc` (60 octets) ; aucun PIN n'est ajouté. Vérifié sur le WP56 : en-tête chiffré, persistance après redémarrage, 47 tests verts.
- **Aucune fuite** : contrôle automated par tests : un média privé ne doit apparaître ni dans MediaStore public, ni dans les Recherches récentes Android, ni dans les widgets/caches Mosaïk, ni dans la sauvegarde non chiffrée.
- **Réseau** : permission `INTERNET` nécessaire uniquement pour les sockets **localhost/locaux** de la migration ; aucune URL distante dans le code, aucun SDK publicitaire/analytics, audit des permissions et du trafic à chaque phase.
- **Transparence** : ne jamais afficher « protégé » si le chiffrement n'a pas effectivement été appliqué (stockage externe non fiable → proposer copie vers le stockage interne privé puis chiffrement, ou chiffrement direct seulement si fiable, avec explication du lieu de stockage).
- **Données faciales — décision du 2026-11-23, précisée le 2026-11-24** : **stockage chiffré des embeddings et des noms** (AES-256-GCM, clé dans Android Keystore), **suppression totale** possible (vecteurs, groupes, noms et fichier chiffré), aucun vecteur ni nom écrit dans la base d'index public `mosaik_index.db`. L'auteur a précisé le 2026-11-24 que **la page Personnes ne doit pas demander de déverrouillage** : PIN/biométrie et `FLAG_SECURE` sont retirés de cet écran. L'option « base locale non chiffrée » reste écartée : le chiffrement au repos est conservé, mais sans prompt à l'ouverture. État technique session 12 (pas une nouvelle décision de l'auteur) : le format version 1 de `face_data.enc` est conservé. **Mise à jour session 30** : la boîte faciale est désormais sérialisée comme champ **optionnel** `box` (x, y, largeur, hauteur normalisées) dans ce même format version 1 ; les embeddings historiques sans boîte restent lisibles et affichent la photo entière via `FaceRect.FULL`. Le recadrage des vignettes est fait à l'affichage par `FaceCropTransformation` (Coil), sans stocker d'image supplémentaire. Les faux positifs sont écartés par confirmation des points faciaux et validation géométrique (`FaceRect` / `FaceGeometry`), avec les seuils BlazeFace `0,45` / suppression `0,3` et Landmarker `0,4` retenus après lecture des scores du WP56.
- **Chiffrement des données faciales — correction technique de la session 30** : `SecureFaceStore` utilise toujours AES-256-GCM avec la clé Android Keystore et le même format de fichier (IV 12 octets + payload + tag 128 bits), mais chiffre et déchiffre par blocs de **64 KiB** (`update()` puis `doFinal()`). Un appel `doFinal` sur tout le JSON transmettait une transaction trop volumineuse au service système et faisait planter l'application avec un grand nombre de visages. Le format version 1 reste inchangé et les 26 visages / 16 personnes existants restent lisibles. **Non validé sur appareil : aucun téléphone connecté lors de la session 30.**
- **Coffre médias — décision du 2026-11-24** : c'est ici que s'appliquent PIN/biométrie, `FLAG_SECURE`, auto-verrouillage et chiffrement AES-256-GCM avec clé Android Keystore. « Ajouter au coffre » signifie **déplacer** : copie chiffrée d'abord, vérification de lecture (taille + SHA-256) ensuite, puis confirmation système de suppression MediaStore (`MediaStore.createDeleteRequest`, sans `MANAGE_EXTERNAL_STORAGE`). Une restauration réécrit le média dans MediaStore et retire la copie chiffrée. La clé Keystore n'est **pas** liée cryptographiquement au PIN (le prompt vérifie le PIN/biométrie de l'appareil) : cette limite est documentée, aucune garantie supplémentaire n'est revendiquée.
- **Corbeille — décision du 2026-11-24** : l'auteur a choisi **une corbeille dans l'application** plutôt que la corbeille système Android. `MediaStore.createTrashRequest` existe dans l'SDK 35, mais Android n'expose pas d'API publique fiable pour restaurer ensuite, et cette corbeille système n'existe pas avant Android 11. La corbeille Mosaïk copie le média dans le stockage privé de l'app, chiffre son **index** avec une clé Android Keystore (`mosaik_trash_key`, AES-256-GCM), demande la suppression avec `MediaStore.createDeleteRequest` (sans `MANAGE_EXTERNAL_STORAGE`), puis vérifie taille et SHA-256 avant toute restauration. Les fichiers de la corbeille ne sont **pas chiffrés** et ne sont pas protégés par PIN : ce n'est pas le coffre. Cette limite est explicite dans l'interface.

- **Sauvegarde/restauration locale — décisions du 2026-11-24** : l'auteur a choisi (1) un **dossier choisi via Android** (`ACTION_CREATE_DOCUMENT` / `ACTION_OPEN_DOCUMENT`), (2) un **mot de passe choisi par lui**, jamais stocké, et (3) **toutes les propositions dans une liste avec cases à cocher ou à décocher**. Les catégories proposées sont : Photos et vidéos, Favoris, Albums, Personnes, Coffre, Corbeille, Réglages. Aucun réseau n'est utilisé. Format conteneur version 1 : en-tête `MOSAIKB1`, sel 16 octets, IV 12 octets, PBKDF2WithHmacSHA256 à 120 000 itérations, AES-256-GCM avec tag 128 bits, streamé ; le clair est un ZIP temporaire contenant un manifeste `MOSAIK-MANIFEST-1` avec chemin relatif, catégorie, SHA-256 et taille par fichier. Les clés Android Keystore étant non exportables, le coffre, les visages et l'index de la corbeille sont exportés sous forme logique puis **réencryptrés avec la clé Keystore de l'appareil cible** lors de la restauration. Les identifiants locaux (MediaStore, URI des visages, noms de fichiers du coffre et de la corbeille) sont régénérés ou vérifiés à l'import. Restauration des médias avec contrôle d'existence (nom + taille) pour éviter les doublons, `IS_PENDING` puis `IS_PENDING=0`, favoris uniquement sur Android 11+. Limite connue : la catégorie « Albums » est listée mais aucun album n'est géré dans cette version ; l'interface le dit explicitement.

## 7. Intelligence artificielle locale

| Brique | Choix envisagé | Licence / statut |
| --- | --- | --- |
| Inférence | **LiteRT** (successeur de TensorFlow Lite), delegate CPU XNNPACK, GPU optionnel | Apache-2.0 pour la version 2.16.1 retenue (voir `THIRD_PARTY_LICENSES.md`) |
| Détection/alignement de visages | **MediaPipe Face Detector + Face Landmarker** | Apache-2.0 vérifié le 2026-11-23, y compris le fichier `face_landmarker.task` retenu (voir `THIRD_PARTY_LICENSES.md`) |
| Embedding facial | **MobileFaceNet TFLite** (`qualcomm/MobileFaceNet` v0.67.0, dérivé de `foamliu/MobileFaceNet`) | **Apache-2.0 vérifié** le 2026-11-23. Entrée 112×112 RGB, embedding **128-dim**, deux entrées `img1`/`img2` (vérification par paire). Fichier `mobile_facenet.tflite` (3 988 392 octets, SHA-256 `153e303d70dcefa0b5052c0a1719dde417eb6f48020cd13f5bdc6e39c48c59f7`). Le prototype fournit la même image deux fois. **Validation réelle sur le WP56** : stabilité 1,0000 sur la même image, inférence 89 ms, vraies paires 0,93–0,98 et fausses paires ≤ 0,54. |
| Regroupement | Similarité cosinus + clustering incrémental simple, seuil **0,75** mesuré et confirmé visuellement sur le WP56 (vraies paires 0,93–0,98, fausses paires ≤ 0,54), avec seuils **confirmables/corrigeables** par l'utilisateur | Pas de modèle supplémentaire ; suggestions jamais imposées |
| **Priorisation (décision du 2026-11-23)** | Prototype lancé après la phase 1 : détection MediaPipe intégrée (`face_landmarker.task` vérifié), embedding TFLite à tester, intégration complète de la page Personnes en **phase 4.5**, avant l'éditeur photo et la sauvegarde | La recherche en mots reste seule reportée ; le prototype sert à valider licences, précision et consommation réelles |
| Qualité / doublons | Variance du Laplacian (flou), statistiques de luminance, dHash/pHash + roi de recadrage | Implémentation propre, sans dépendance lourde |
| Recherche sémantique | **Reportée en option ultérieure** (décision validée le 2026-11-23) : hors première version, aucun modèle embarqué en V1 | MobileCLIP resterait à étudier plus tard ; licences code/poids et conditions d'usage à vérifier précisément avant toute intégration |
| Écarté | **InsightFace / ArcFace `buffalo_l`, `antelopev2`, etc.** | Poids officiellement **réservés à la recherche non commerciale** ; licence commerciale payante → incompatible avec la contrainte « gratuit/open source/usage commercial » |
| Écarté | **ML Kit Face Detection / Firebase ML** | SDK propriétaire Google (pas open source), Firebase ML en cours d'arrêt ; peut être une solution de repli seulement avec accord explicite de l'auteur |
| Écarté | **NNAPI** | Déprécié depuis Android 15 ; ne pas écrire de nouveau code NNAPI |

Ressources : analyse via WorkManager, exécution incrémentale et par lots, pause/reprise/relance/désactivation/suppression des données d'analyse, trois modes (conso limitée / prioritaire en charge / à la demande), aucun traitement massif au premier démarrage.

## 8. Fonctionnement technique de la migration locale

### 8.1 Choix revu et validé par l'auteur le 2026-11-25

Le plan initial (point d'accès Wi-Fi temporaire ou Wi-Fi Direct) est **remplacé** par le choix suivant, validé après présentation en langage simple :

- **Même réseau, minimum de permissions** : les deux téléphones sont connectés au même réseau Wi-Fi (éventuellement un point d'accès créé **manuellement** dans les réglages Android, sans que l'application ne le pilote).
- **Une seule permission ajoutée : `INTERNET`**, pour le socket TLS local. Aucune permission Wi-Fi, aucune localisation, aucune caméra, aucune notification.
- Le **récepteur affiche le QR code** ; l'émetteur saisit l'adresse IP, le port, le **code à 6 chiffres** et l'**empreinte courte** (12 caractères hexadécimaux = 48 bits). Aucun scan QR dans l'application, donc aucune permission caméra.
- L'auteur ne dispose que du WP56 : **le transfert réel entre deux appareils reste à vérifier**. Les tests locaux ne pourront porter que sur la logique et l'ouverture de l'écran.

### 8.2 Protocole retenu pour la V1

1. Le récepteur génère un certificat auto-signé dans Android Keystore (alias `mosaik_migration_receiver`), un nonce aléatoire de 16 octets, un code de jumelage dérivé du nonce et une empreinte courte du certificat. Il ouvre un `SSLServerSocket` lié au port local indiqué à l'écran.
2. Le QR code contient uniquement `MOSAIKM1`, l'IP, le port, l'empreinte courte et le code. Il ne contient **ni SSID, ni mot de passe Wi-Fi, ni nonce** : le nonce ne circule jamais sur le réseau.
3. L'émetteur génère son propre certificat (alias `mosaik_migration_sender`), se connecte en **TLS 1.3 si disponible, sinon TLS 1.2**, épingle l'empreinte saisie et présente un certificat client. Le serveur exige ce certificat client.
4. L'émetteur envoie le code saisi, un **mot de passe aléatoire éphémère** et le manifeste. Le récepteur vérifie le code à partir de son nonce, puis **confirme explicitement** avant d'accuser réception. L'ancien téléphone ne supprime rien.
5. Manifeste `MOSAIKM1` version 1 : nom d'appareil, nonce d'identification, taille totale et une entrée `files/archive.bin` avec taille et SHA-256. L'archive est le conteneur `MOSAIKB1` déjà validé pour la sauvegarde (AES-256-GCM, PBKDF2 120 000 itérations). Le mot de passe est généré à la session, jamais stocké, et ne circule que dans le canal TLS déjà authentifié. **L'auteur a confirmé le 2026-11-25 garder ce mot de passe aléatoire** ; la variante « mot de passe choisi et saisi des deux côtés » est écartée.
6. Transfert par trames de 64 KiB : type, numéro de séquence, décalage, contenu, SHA-256 de l'en-tête et du contenu ; un accusé par trame, puis vérification SHA-256 globale avant fusion. Le décalage permet une reprise manuelle ; la reconnexion automatique n'est pas dans la V1.
7. **Fusion sans suppression** (`BackupArchive.restoreForMigration()`) : les réglages et les visages déjà présents sont **conservés** ; les médias déjà présents sont ignorés par comparaison nom/taille ; le coffre et la corbeille sont ajoutés avec de nouveaux identifiants et réencrypés par le Keystore local. Les albums ne sont pas gérés dans cette version et le bilan le dit explicitement.
8. Bilan affiché : médias ajoutés/ignorés, éléments du coffre et de la corbeille, avertissements de conservation. L'ancien téléphone n'est jamais modifié ni nettoyé.

**Options écartées** : Wi-Fi Direct / point d'accès automatique (permissions sensibles et localisation), Google Nearby Connections (dépendance Google Play Services propriétaire), scan QR par caméra (permission supplémentaire inutile).

## 8bis. Phase 6 — IA locale V1 (choix de l'auteur du 2026-11-30, session 31)

- **Périmètre retenu** : « Qualité + doublons + tags simples ». Qualité : flou (variance du Laplacian), exposition (luminance moyenne), contraste (écart-type) et cadrage approximatif (centre de gravité des contours), calculés sur une miniature 64 × 64 en niveaux de gris. Doublons : SHA-256 pour les copies exactes, dHash 64 bits avec distance de Hamming ≤ 8 pour les similaires. Tags : type de média, dossier générique, favori, avertissements de qualité et doublons, uniquement à partir de données déjà présentes dans l'index.
- **Options écartées** : aucun modèle de classification visuelle externe, aucun réseau, aucune permission supplémentaire. La recherche sémantique reste reportée hors V1. L'**indexation** V1 ne décode pas les vidéos (tag « Vidéo » seulement), afin de ne pas lire de fichiers de plusieurs gigaoctets ; cela n'empêche pas leur lecture à la demande via Media3 (session 33).
- **Déclenchement** : « À la demande + limite par passage ». Bouton « Analyser maintenant », limites 25 / 50 / 100 médias, arrêt propre entre deux médias avec conservation des résultats partiels, aucun lancement au démarrage de l'application.
- **Interface** : écran « Analyse locale » dédié dans le menu principal, avec sections Qualité, Doublons et Tags. Les choix « Garder » et « Ignorer le groupe » sont enregistrés ; aucune suggestion n'est imposée, aucun média n'est supprimé ni modifié automatiquement.
- **Données** : fichier chiffré séparé `analysis_data.enc` (format version 1, AES-256-GCM par blocs de 64 KiB, clé Android Keystore `mosaik_analysis_data_key`). Ni `face_data.enc` (26 visages / 16 personnes) ni `face_scanned.enc` ne sont touchés. La suppression des données IA n'efface aucun média. Les catégories de sauvegarde/migration ne sont pas encore étendues à ce fichier.
- **État** : codé et compilé (135 tests JVM verts, APK debug de 128 987 852 octets) ; **non installé ni validé sur le WP56**, aucun appareil connecté. Aucune mesure CPU/RAM/batterie revendiquée. Publié avec les sessions 30-35 sur `main` le 2026-11-30 ; aucune clé release.

## 9. Interface galerie V1 (décisions validées le 2026-11-25, session 20)

| Sujet | Décision retenue | Précision |
| --- | --- | --- |
| Vignette | Aucun bouton texte permanent ; clic sur l'image, menu « ⋮ » discret | L'auteur a signalé le texte sur les images ; le menu propose **Coffrer / Corbeille / Modifier** (Modifier absent pour les vidéos) |
| Visionneuse | Plein écran, `HorizontalPager`, zoom pincement, déplacement, commandes masquables au toucher, compteur et retour | Aucune dépendance tierce de zoom ; un repère « ▶ Lire la vidéo » distingue les vidéos des photos |
| Vidéo dans la visionneuse | Depuis la session 33 : `VideoPlayerDialog` (Media3/ExoPlayer), ouvert par le tap vidéo ou le bouton « Lire » ; la visionneuse d'image est fermée avant l'ouverture | Remplace `Intent.ACTION_VIEW` (lecteur système) qui restait sans lecture intégrée. Contrôles : lecture/pause et barre de progression du `PlayerView`, sauts −10 s / +10 s, retour, reprise de position après rotation via `rememberSaveable`. Aucun format n'est affirmé décodable avant test réel sur l'appareil |
| Sélection multiple | Appui long sur une vignette, cases à cocher, compteur, « Tout sélectionner », annulation | Les médias sélectionnés sont conservés dans le ViewModel, pas seulement leurs identifiants |
| Actions groupées | Coffrer, corbeille, partager, exporter une copie | Choix explicites de l'auteur |
| Coffre/corbeille groupés | Copies toutes vérifiées d'abord, puis **une seule** `MediaStore.createDeleteRequest(uris)` | Aucune suppression partielle : si une copie échoue, toutes les copies préparées sont effacées et rien n'est supprimé |
| Partage | `ACTION_SEND` ou `ACTION_SEND_MULTIPLE`, choix de la destination par l'utilisateur | Aucun envoi automatique, aucun réseau propre à l'application |
| Export | Dossier choisi via `ACTION_OPEN_DOCUMENT_TREE` (SAF), `DocumentsContract.createDocument` | Copie seulement ; originaux jamais modifiés ; noms préfixés par horodatage pour éviter l'écrasement ; depuis la session 28, refus d'accès traduit en « Accès au dossier d’export expiré ou refusé… » |

**État (2026-11-25)** : **terminé et validé sur le WP56**. Confirmation visuelle de l'auteur (« Oui, c'est bon »). Quatre actions groupées exécutées sur une image de test : partage système sans envoi automatique, export SAF (bug d'URI `tree` → `document` corrigé puis copie SHA-256 conforme), corbeille et coffre avec une seule confirmation système chacun et restaurations vérifiées. Build final `BUILD SUCCESSFUL in 56s`, **78 tests verts**. Nettoyage complet des fichiers de test. Défaut de la barre basse de la visionneuse corrigé par `padding(bottom = 32.dp)` après cinq tentatives.

## 10. Contrats futurs avec l'explorateur de fichiers (V1 non développée à cette date)

- Exposer des URI de contenu via `ContentProvider` avec permissions temporaires (`FLAG_GRANT_*`), jamais de chemin brut en clair entre applications.
- Intents Android explicites avec actions et extras documentés, versions des contrats dans le manifeste.
- Bibliothèques de modèles/URI partageables (`core-model`, `core-media`) sans dépendance UI.
- Aucune communication réseau, aucun service lié permanent ; chaque application reste installable seule.

## 11. Limites techniques connues à ce jour

- ~~Aucune compilation n'a encore été faite~~ → résolu : Kotlin 2.0.21, AGP 8.6.1 et Compose 1.7.8 compilent réellement ; voir `ETAT_ACTUEL.md` §4bis.
- ~~Aucun appareil ni émulateur Android fonctionnel identifié~~ → résolu : WP56 connecté en USB, APK installé et interface vérifiée. Les tests matériels complets restent à faire.
- Le décodage HEIF/HEIC/AVIF/TIFF/RAW dépend des décodeurs du WP56 ; à inventorier sur l'appareil avant de revendiquer un format.
- Le volume de travail (8 phases) est très important : la migration et l'IA sont les points les plus risqués en temps et en complexité.
- Le PC de développement (2 cœurs) impose de limiter les builds et tests parallèles.

## 12. Sources consultées pour les vérifications (2026-11-23)

- Oukitel WP56 specs (site officiel / GSM Arena) : Android 15, Dimensity 7050, 12 Go / 512 Go.
- Android Developers : Compose minSdk, Media3 minSdk, SAF persistable permissions, NNAPI migration guide.
- InsightFace / UniFace : avertissement de licence non commerciale des poids ArcFace/SCRFD.
- MediaPipe / Google AI Edge : Face Landmarker, licence Apache-2.0 annoncée.
- Qualcomm AI Hub (MobileFaceNet) : licence modèle Apache-2.0 annoncée.
- Zetetic : SQLCipher Community Edition BSD-style avec attribution obligatoire.
- Apple ML Research / Hugging Face : MobileCLIP (licences à vérifier avant usage).

## 13. Publication GitHub et licence du projet (décisions du 2026-11-23)

- **Licence du code Mosaïk : Apache 2.0** (validée). Le fichier `LICENSE` est présent à la racine avec le texte complet ; le titulaire du copyright est **Noa (Noalmdt)**, finalisé le 2026-11-29 dans `NOTICE` et dans les en-têtes source.
- **Publication : préparation locale au 2026-11-29, puis publication autorisée et effectuée** dans `Noalmdt/Mosaik` (commit initial `7cca49c`), puis sessions 30-35 publiées sur `main` le 2026-11-30 (`e2c8f41`, doc `86c92aa`, deux runs CI verts). Toute publication ultérieure reste soumise à un accord explicite et à un contrôle final de l'absence de secrets.
- Fichiers créés le 2026-11-23 puis finalisés le 2026-11-29 (préparation locale puis **publication autorisée et effectuée** dans `Noalmdt/Mosaik`, commit initial `7cca49c`) : `LICENSE` (texte officiel Apache 2.0), `NOTICE` (titulaire **Noa (Noalmdt)**), `.gitignore` (exclut `*.jks`, `*.keystore`, `local.properties`, `build/`, `.gradle/`, `*.apk` de test, caches, médias personnels), `THIRD_PARTY_LICENSES.md` (versions et licences vérifiées, texte officiel de la licence SQLCipher). Les en-têtes Apache sont présents dans les fichiers source.
- **Secret de signature** : la clé `release.jks` et le mot de passe associé restent **hors du dépôt** ; seules des valeurs de référence via variables d'environnement ou fichiers locaux ignorés sont utilisées. Aucune clé de migration, aucun mot de passe de test, aucune donnée faciale réelle ne sera versionné.
- Conséquence du choix Apache 2.0 : attribution des dépendances et conservation des avis de licence ; compatible avec SQLCipher Community (BSD-style), MediaPipe, LiteRT et MobileFaceNet sous réserve de vérification des poids.
- **Répercussion sur les visages** : la reconnaissance faciale reste une priorité (prototype tôt, intégration en phase 4.5). Cela impose de vérifier **avant intégration** que chaque modèle utilisé autorise la redistribution dans un dépôt public — les poids InsightFace/ArcFace restent donc écartés.

## 14. Finition sans appareil (session 32, 2026-11-30)

- **Cibles tactiles** : la règle 48 dp est centralisée dans `ui/Accessibility.kt` (`Modifier.minimumTouchTarget`) plutôt que dupliquée dans chaque écran. Elle est appliquée aux boutons, puces et cases concernés ; la hauteur réelle sera confirmée au TalkBack sur le WP56.
- **Sémantique** : les contrôles purement graphiques (« ⋮ », « ★/☆ ») reçoivent un nom et, pour le favori, un état. Les lignes `Checkbox` de Sauvegarde/Migration deviennent une cible unique avec rôle `Checkbox`, libellé et état ; le curseur de l'éditeur expose son libellé et sa valeur.
- **Décodage Coil** : un composable `ThumbnailImage` applique `.size(...)` en pixels (selon la densité) aux vignettes de listes/grilles. Le lecteur plein écran reste sans redimensionnement ; le prototype hors interface n'est pas modifié. Aucune bibliothèque ajoutée.
- **Testabilité MediaStore** : `MediaVolumes.restoreCollections` garde son comportement Android ; la décision des collections est extraite dans `collectionUris(isVideo, volumeName, sdkInt)`, fonction pure testable en JVM. Aucun changement de repli : support amovible d'abord, stockage interne ensuite.
- **Concurrency** : `AnalysisViewModel.stopRequested` est `@Volatile` et le chargement initial passe par `Dispatchers.IO`. Aucun changement de données chiffrées ni de format de fichier.
- **Portée de la session 32** : aucune clé release, aucun commit/push à ce stade, aucun nouveau modèle, réseau ou permission. Ces choix techniques restent à valider matériellement avant de déclarer la phase 8 terminée.

## 15. Catégories automatiques et lecteur vidéo enrichi (session 34, 2026-11-30)

- **Catégories calculées, pas stockées** : Vidéos, Images, Captures, Téléchargements, Récents et Favoris sont déduits de l'index chiffré existant (`media_items`). Aucune table, colonne ni migration Room n'est ajoutée ; `MediaDao.FILTER_WHERE` reçoit seulement deux paramètres optionnels `category` et `recentSince`.
- **Règles pures** : `domain/gallery/VirtualAlbumRules.kt` porte `VirtualMediaFacts`, `matchesVirtualAlbum`, `recentSinceSeconds` et `categoryLabel`, sans `Uri`, MediaStore ni base. La fenêtre « Récents » (7 jours) est injectée pour rester testable en JVM ; 5 tests couvrent MIME vidéo, accents/casse du chemin, frontière de 7 jours, favori privé et libellés.
- **Sémantique des filtres** : `VIDEOS` = `isVideo` ou MIME `video/*` ; `IMAGES` = inverse ; `CAPTURES` = chemin contenant `dcim`, `camera` ou `capture` ; `DOWNLOADS` = `download`, `télécharg` ou `telecharg` ; `FAVORITES` = **`isLocalFavorite`** (favori privé Mosaïk), jamais `IS_FAVORITE` MediaStore ; `RECENTS` = `dateAddedSeconds` supérieur ou égal à la borne calculée à l'ouverture. Le filtrage se fait en SQL avant pagination, donc la visionneuse et « Tout sélectionner » suivent le même jeu via `filteredItems`.
- **Navigation compatible** : la route devient `album?folder={folder}&volume={volume}&category={category}` avec trois arguments nullables et valeurs par défaut `null`. Un lien existant `album?folder=…&volume=…` continue de fonctionner ; l'ouverture d'une catégorie passe par `album?category=<kind>`. La clé Compose des cartes reste préfixée `virtual:` pour ne jamais collisionner avec `"<volume>|<relativePath>"`.
- **Lecteur vidéo** : `VideoPlayerDialog.kt` ajoute un cycle de vitesse `1× / 1,25× / 1,5× / 2× / 0,75×`, la sourdine (`Player.setVolume`), le masquage des barres système via `DialogWindowProvider` + `WindowInsetsControllerCompat`, et des messages d'erreur traduits par la fonction pure `describePlaybackError` (codes Media3 en littéraux, 3 tests JVM). Aucune permission, aucun réseau, aucun format déclaré décodable avant test réel.
- **Catégories vides omises** : `MediaRepository.virtualAlbums` ne retourne que les catégories ayant au moins un média ; sur le WP56, « Favoris » n'apparaît donc pas tant qu'aucun favori local n'existe. C'est le comportement attendu, pas une régression.
- **Validation matérielle (session 35)** : sur le WP56 (Android 15 / SDK 35), les cartes Vidéos 723, Images 5112, Captures 316, Téléchargements 25 et Récents 37 s'ouvrent avec leur puce et des vignettes cohérentes ; « Effacer » rétablit la grille mixte. Le lecteur vidéo a été vérifié de bout en bout (cycle de vitesse, sourdine, plein écran, ±10 s, `AudioTrack` en `state:started` à 48 kHz, libération à la fermeture), avec `fatal_count=0` et aucune ANR. TalkBack est installé mais non activé ; la synthèse vocale réelle et les performances ne sont pas mesurées.
- **Portée** : publication sur `main` effectuée le 2026-11-30 ; aucune clé release, aucun nouveau modèle ou permission.

## 16. Intégration continue (session 34, 2026-11-30)

- **Emplacement** : `.github/workflows/ci.yml`, un seul job `ubuntu-latest`. Déclencheurs : `push` sur `main`, `pull_request` et `workflow_dispatch`. `permissions: contents: read` et concurrence annulable par référence.
- **Chaîne** : `actions/checkout@v7`, `actions/setup-java@v6` (Temurin 17), `android-actions/setup-android@v4` (accepte les licences SDK et installe `platform-tools`), `gradle/actions/setup-gradle@v6` avec `cache-provider: basic` (cache 100 % open source plutôt que le cache propriétaire par défaut), puis `./gradlew testDebugUnitTest assembleDebug --no-daemon`.
- **Wrapper** : l'index Git stockait `gradlew` en mode `100644` (dépôt initialisé sous Windows). Le workflow exécute `chmod +x ./gradlew` avant l'appel et le mode exécutable a été enregistré dans l'index lors de la publication.
- **Artefacts** : rapports de tests sous `app/build/reports/tests/testDebugUnitTest` (publiés même en cas d'échec) et APK debug (publié en cas de succès), avec une rétention de 7 jours. Les fichiers `*.apk` restent ignorés par Git.
- **Absence de secrets** : aucun jeton, clé, `local.properties` ni configuration de signature n'est nécessaire ; le SDK Android est fourni par `ANDROID_SDK_ROOT` posé par l'action. Le workflow est **publié sur `main` le 2026-11-30** ; ses deux runs sur les commits `e2c8f41` puis `86c92aa` sont **verts** (job unique `Tests JVM et APK debug`, succès, rapports de tests et APK debug publiés en artefacts).
- **Portée** : publication sur `main` effectuée le 2026-11-30, aucune clé release. La validation matérielle reste nécessaire pour les points non couverts (performances, TalkBack réel, coffre avec PIN, migration entre deux appareils, USB OTG).

## 17. Optimisations RAM/CPU de faible risque (session 36, 2026-12-01)

- **Retenues** : catégories automatiques calculées en un seul passage (`VirtualAlbumSummaries.kt`), taille d'échantillon extraite dans le domaine pur (`BitmapSampling.kt`), bascule d'un favori sans recopier la liste, lecture unique des JSON coffre/corbeille lors d'une restauration. Ces choix ne modifient ni le format `face_data.enc`, ni le format d'archive, ni le schéma Room, ni les autorisations, ni l'interface visible.
- **Écartées** : réécriture des flux de chiffrement des stores (risque sur le format IV/ciphertext et les blocs AES-GCM), lot de `commit` corbeille/coffre, suppression du reindex MediaStore, liste complète de la visionneuse, réduction du décodage facial (risque de précision), indexation FTS/ajout de colonnes Room et mise en cache de la clé Keystore. Elles nécessiteraient une validation matérielle ou une revue de sécurité préalable.
- **Vérification** : 7 nouveaux tests JVM (4 catégories, 3 échantillonnage) ; `BUILD SUCCESSFUL in 11m 41s`, **159 tests, 0 échec, 0 erreur, 0 ignoré** sur 29 suites ; APK debug de **131 249 451 octets** (755 entrées, 20 dex). Le repli hors daemon Kotlin a été utilisé après un refus de connexion du daemon, sans incidence sur le résultat.
- **État** : modifications **locales, non commitées ni poussées** ; `HEAD` reste à `86c92aa`. Aucune clé release. Toute publication ultérieure reste soumise à un accord explicite et à un nouveau contrôle de l'absence de secrets.
