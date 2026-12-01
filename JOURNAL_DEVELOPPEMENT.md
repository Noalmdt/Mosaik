# JOURNAL_DEVELOPPEMENT.md — Mosaïk

> Historique chronologique. Ne pas supprimer les entrées anciennes ; ajouter une nouvelle entrée datée à chaque session.

## 2026-11-23 — Session 1 : analyse initiale et création du socle documentaire

**Demande de l'auteur** : fournir, avant tout code, une analyse de faisabilité, les risques, l'architecture, l'arborescence, les bibliothèques et modèles IA avec licences, les stratégies de stockage/sécurité, le fonctionnement de la migration locale et une feuille de route ; attendre validation avant implémentation ; créer et maintenir six documents Markdown.

### Travail effectué

1. Analyse de l'environnement local (listage du dossier, outils présents/absents, versions Java, variables d'environnement, SDK, appareils `adb`, espace disque, CPU/RAM, accès réseau, cache Gradle).
2. Recherches documentaires externes : spécifications Oukitel WP56, exigences minSdk de Compose et Media3, licences MediaPipe / MobileFaceNet / InsightFace / SQLCipher, dépréciation de NNAPI sur Android 15, bonnes pratiques SAF.
3. Rédaction des six documents obligatoires à la racine :
   - `CONTEXTE_PROJET.md`
   - `DECISIONS_TECHNIQUES.md`
   - `ETAT_ACTUEL.md`
   - `FEUILLE_DE_ROUTE.md`
   - `JOURNAL_DEVELOPPEMENT.md` (ce fichier)
   - `PROCHAINES_ETAPES.md`

### Fichiers créés

Les six fichiers ci-dessus. **Aucun fichier source, aucun fichier Gradle, aucun test, aucun APK.**

### Décisions techniques proposées (non encore validées)

- Kotlin + Jetpack Compose + Material 3, architecture multi-modules, Hilt, Room, Paging 3, WorkManager, DataStore.
- minSdk 26 (Android 8.0), compileSdk/targetSdk 35 (Android 15), JDK 17, AGP 8.6.1, Gradle 8.7 (versions Kotlin/Compose à figer en phase 0).
- MediaStore + SAF ; pas de `MANAGE_EXTERNAL_STORAGE` par défaut.
- Chiffrement AES-GCM + Android Keystore ; option SQLCipher Community pour la BDD privée à trancher.
- IA : LiteRT + MediaPipe Face Detector/Landmarker + MobileFaceNet ; **rejet des poids InsightFace/ArcFace** (non commercial) et de NNAPI (déprécié).
- Migration : Wi-Fi local + QR/code de jumelage + TLS mutuel + manifeste SHA-256 + fusion sans suppression + réencryption des médias privés sur le nouvel appareil.

### Problèmes rencontrés

- Environnement **non prêt** : JDK 8 uniquement, SDK Android absent, aucun appareil connecté.
- PC peu puissant (2 cœurs) : prévoir des builds lents.
- Certaines licences de modèles IA nécessitent une vérification approfondie avant intégration (MobileCLIP notamment).

### Corrections apportées

Aucune correction de code (aucun code produit). Documents corrigés si besoin lors des sessions suivantes.

### Tests exécutés et résultats

Aucun test applicatif exécuté. Les seules vérifications réelles portent sur l'environnement et sont consignées dans `ETAT_ACTUEL.md` §4. Aucune compilation, aucun test unitaire, aucune installation d'APK.

### Attendu de l'auteur

Validation de la présentation initiale et des points ouverts listés dans `PROCHAINES_ETAPES.md` avant le démarrage de la phase 0.

---

## 2026-11-23 — Session 2 : validation de l'auteur et lancement de la phase 0

### Travail effectué

1. Reformulation en langage simple des six points ouverts (l'utilisateur a indiqué ne pas comprendre la terminologie technique).
2. Recueil des décisions via un questionnaire à choix simple. **Toutes les options recommandées ont été validées** :
   - Android 8 et plus (minSdk 26), cible Android 15 ;
   - coffre privé complet avec SQLCipher ;
   - recherche en langage naturel reportée en option ultérieure ;
   - migration Wi-Fi direct + QR code, sans Internet ni services Google ;
   - création d'une clé de signature locale conservée par l'utilisateur ;
   - téléphone Oukitel WP56 physiquement disponible pour les tests.
3. Intégration de ces décisions dans `CONTEXTE_PROJET.md` (§8.1), `DECISIONS_TECHNIQUES.md`, `ETAT_ACTUEL.md`, `FEUILLE_DE_ROUTE.md` et `PROCHAINES_ETAPES.md`.
4. Démarrage de la **phase 0 — outillage** : installation du JDK 17 et du SDK Android.

### Fichiers modifiés

`CONTEXTE_PROJET.md`, `DECISIONS_TECHNIQUES.md`, `ETAT_ACTUEL.md`, `FEUILLE_DE_ROUTE.md`, `JOURNAL_DEVELOPPEMENT.md`, `PROCHAINES_ETAPES.md`. Aucun code source pour l'instant.

### Problèmes rencontrés

Incompréhension initiale du vocabulaire technique par l'auteur ; corrigée par une explication avec analogies et des choix à boutons. À poursuivre avec le même niveau de langage.

### Tests exécutés et résultats

Aucun test applicatif. Les résultats de l'installation de l'outillage seront consignés ici dès qu'elle sera terminée.

---

## 2026-11-23 — Session 3 : priorité visages, licence GitHub et recherche d'un JDK/SDK existant

### Nouvelles décisions de l'auteur

1. La **reconnaissance des visages est une priorité** : prototype tôt, intégration de la page Personnes avant l'éditeur photo et la sauvegarde. Précision apportée : l'outil écarté pour licence était InsightFace/ArcFace, pas MediaPipe/MobileFaceNet qui restent retenus.
2. Licence du projet publié sur GitHub : **Apache 2.0**.
3. GitHub : **préparer les fichiers localement**, ne publier qu'après obtention de l'adresse du dépôt et des accès, sans secrets ni données personnelles versionnées.

### Travail effectué

- Intégration de ces décisions dans `CONTEXTE_PROJET.md` (§8.1), `DECISIONS_TECHNIQUES.md` (§7 et nouveau §13), `FEUILLE_DE_ROUTE.md` (nouvelle phase 4bis, phase 6 recentrée), `ETAT_ACTUEL.md`.
- L'auteur a suggéré qu'un JDK 17 et un SDK soient déjà présents : recherche approfondie lancée (`javac.exe`, `android.jar`, `sdkmanager`, registre Windows, winget).
- Résultats déjà obtenus : winget et registre ne montrent que **Java 8 Update 503** ; une application « Boîte à outils Android 2.0.0 » est installée mais son dossier `platforms` est un plugin Qt, **pas un SDK Android** ; recherche sur tout le disque en cours au moment de cette écriture.

### Fichiers créés et modifiés

Créés : `LICENSE` (Apache 2.0 officiel), `NOTICE`, `.gitignore`, `THIRD_PARTY_LICENSES.md` (avec reproduction exacte de la licence SQLCipher Community téléchargée depuis le dépôt officiel). Modifiés : `CONTEXTE_PROJET.md`, `DECISIONS_TECHNIQUES.md`, `FEUILLE_DE_ROUTE.md`, `ETAT_ACTUEL.md`, `JOURNAL_DEVELOPPEMENT.md`.

### Tests exécutés et résultats

Recherches d'environnement uniquement. Aucun test applicatif, aucune compilation. Résultat définitif de la recherche disque : **aucun `android.jar` ni `sdkmanager` trouvé** ; seuls trois `gradlew.bat` dans des exemples Qt. Conclusion : JDK 17 et SDK à installer.

---

## 2026-11-23 — Session 4 : installation de l'outillage et création du squelette

### Travail effectué

1. Vérification approfondie demandée par l'auteur : registre Windows, winget, recherche `javac.exe`/`android.jar`/`sdkmanager` sur tout le disque. Résultat : Java 8 uniquement ; la « Boîte à outils Android 2.0.0 » n'est pas un SDK.
2. Explication chiffrée des besoins (≈1,2 Go) puis **accord de l'auteur** pour installer le minimum, sans Android Studio ni émulateur.
3. Téléchargements officiels réussis : Temurin 17.0.21.1 (191 Mo), cmdline-tools 23.0 (155 Mo), Gradle 8.7 (134 Mo).
4. Extraction et configuration : `JAVA_HOME`, `ANDROID_HOME`, `ANDROID_SDK_ROOT`, PATH utilisateur.
5. Installation SDK réussie : platform-tools 37.0.3, `platforms/android-35`, `build-tools/35.0.0`. Le nouveau `sdkmanager` exige la syntaxe `platforms/android-35` au lieu de `platforms;android-35`.
6. Création du squelette Gradle (AGP 8.6.1, Kotlin 2.0.21, Compose BOM 2025.03.01/Compose 1.7.8, minSdk 26, targetSdk 35) et de l'activité Compose minimale.
7. Génération du wrapper Gradle lancée ; compilation pas encore exécutée.

### Fichiers créés

`settings.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml`, `gradle.properties`, `local.properties`, `app/build.gradle.kts`, `app/proguard-rules.pro`, `app/src/main/AndroidManifest.xml`, `app/src/main/res/values/themes.xml`, `app/src/main/java/com/mosaik/gallery/MainActivity.kt`, `app/src/main/java/com/mosaik/gallery/ui/theme/MosaikTheme.kt`.

### Problèmes rencontrés

- `sdkmanager` a rejeté la syntaxe historique avec `;` ; corrigé avec la syntaxe `/` du nouvel Android CLI.
- Aucun appareil Android branché : les tests sur le WP56 restent à faire.

### Tests exécutés et résultats

Vérifications d'installation uniquement (versions, présence des fichiers). **Aucune compilation, aucun test unitaire, aucun APK.** Résultat de la compilation à consigner ici dès réception.

### Résultat réel de la première tentative de compilation (session 5)

- Commande : `gradle wrapper --gradle-version 8.7 --distribution-type bin --no-daemon` dans `<ancien-chemin-accentue>`.
- **Échec** : `An exception occurred applying plugin request [id: 'com.android.application', version: '8.6.1']` → `Your project path contains non-ASCII characters.`
- `BUILD FAILED in 2m 42s`, exit code 1. Aucun wrapper généré, aucun APK.
- Cause : le `ï` dans `Mosaïk`.
- Options expliquées à l'auteur : déplacer vers `<chemin-du-projet>` (recommandé) ou forcer avec `android.overridePathCheck=true` (écarté : risques avec les dépendances natives).
- **Décision de l'auteur : déplacer vers `<chemin-du-projet>`.**
- Copie effectuée avec `robocopy` : 63 fichiers source, 63 fichiers destination, code 1 (normal : fichiers copiés). Le dossier d'origine est conservé.
- Deuxième génération du wrapper dans `<chemin-du-projet>` : **réussie** (`BUILD SUCCESSFUL in 1m 11s`, exit code 0, `gradlew` + `gradlew.bat` créés).

### Compilation et vérifications (session 6)

- `gradlew assembleDebug --no-daemon` : **BUILD SUCCESSFUL in 6m 50s**, 35 tâches exécutées, exit code 0.
- APK produit : `<chemin-du-projet>\app\build\outputs\apk\debug\app-debug.apk`, 9,01 Mo, le 2026-11-23 à 13 h 44.
- Avertissement non bloquant : `SDK processing. This version only understands SDK XML versions up to 3 but an SDK XML file of version 4...` ; AGP a installé automatiquement `build-tools 34.0.0`.
- Aucune erreur de compilation Kotlin/Compose : les versions retenues (Kotlin 2.0.21, Compose 1.7.8, AGP 8.6.1) sont donc compatibles en pratique.
- `gradlew test --no-daemon` : **BUILD SUCCESSFUL in 1m 30s**, mais tâches `NO-SOURCE` : **aucun test unitaire n'existe encore**, donc aucun test réellement exécuté.
- `adb devices` : aucun appareil connecté ; l'APK n'est pas encore installé sur le WP56.

### Fin de la phase 0 (session 7)

- L'auteur a activé le mode développeur et le débogage USB sur le WP56.
- `adb devices -l` : **<appareil-de-test>**, model **WP56**, état `device`.
- `adb install -r app-debug.apk` : **Success**.
- `adb shell am start -n com.mosaik.gallery/.MainActivity` : intent lancé.
- `dumpsys activity activities` : `topResumedActivity=com.mosaik.gallery/.MainActivity`, `visible=true`.
- `adb logcat -d -t 300` : aucun `FATAL`/crash ; seul un message `artd` informatif (`no usable artifacts`) normal au premier démarrage.
- Une capture d'écran a été extraite vers le dossier temporaire, mais **je n'ai pas pu la visualiser** (modèle sans entrée image) : je ne prétends donc pas avoir vérifié visuellement le rendu. La preuve d'exécution repose sur l'activité au premier plan et l'absence de crash.
- **Phase 0 validée.** Progression globale : 1/10.

---

## 2026-11-23 — Session 8 : phase 1 (fondations) implémentée et validée sur le WP56

### Nouvelle décision technique

- Pour limiter le temps de compilation sur le PC 2 cœurs, la phase 1 est implémentée dans le module unique `:app` avec une séparation stricte des packages `core/`, `data/`, `domain/` et `feature/`. Hilt et le découpage multi-modules réels sont reportés, sans être abandonnés.

### Travail effectué

1. Design system Material 3 avec thèmes clair, sombre et système ; Navigation Compose ; garde des permissions médias (API 26+).
2. Base Room, DAO avec `PagingSource`, indexeur MediaStore compatible API 26+, dépôt, préférences DataStore.
3. Écran Galerie : grille Paging 3, vignettes Coil, regroupement par jour, en-têtes de date, badge vidéo ; écran Réglages.
4. Quatre tests unitaires du regroupement par date (`DateGroupingTest`).

### Problème rencontré et correction

- Première compilation : `Unresolved reference 'stickyHeader'` (`BUILD FAILED in 6m 58s`). Vérification par décompilation de `foundation-android-1.7.8.aar` (`javap`) : `stickyHeader` n'existe pas dans Compose Foundation 1.7.8.
- Correction retenue : un élément de grille avec `span = { GridItemSpan(maxLineSpan) }`, sans bibliothèque supplémentaire. Vérifié sur l'appareil : l'en-tête occupe `[5,280][1075,392]`.

### Tests exécutés et résultats réels

- `assembleDebug testDebugUnitTest --no-daemon` : `BUILD SUCCESSFUL in 3m 3s`, puis `BUILD SUCCESSFUL in 1m 57s` après l'ajustement des en-têtes ; APK 11,46 Mo.
- `DateGroupingTest` : 4 tests exécutés, 0 échec, 0 erreur, 0 ignoré (rapport JUnit XML).
- `adb install -r` sur `<appareil-de-test>` : `Success`.
- `uiautomator dump` : en-têtes « Lundi 23 novembre 2026 », vrais noms de fichiers (`IMG-20261123-WA0000.jpg`, `VID-20261122-WA0000.mp4`), badge vidéo.
- `adb logcat -d -t 400` : aucun `FATAL`.
- Aucune capture d'écran visualisée : la vérification repose sur le dump XML de l'interface, pas sur une inspection visuelle.

**Phases 0 et 1 validées.** Progression globale : 2/10. Prochaine étape : prototype visages (phase 4bis).

---

## 2026-11-23 — Session 9 : prototype visages, première exécution sur le WP56

### Travail effectué

1. Téléchargement et vérification d'empreinte de `face_landmarker.task` (3 758 596 octets, SHA-256 conforme).
2. Recherche d'un embedding TFLite licencié : modèle `qualcomm/MobileFaceNet` v0.67.0 (Apache 2.0, dérivé de `foamliu/MobileFaceNet`). Fichier `mobile_facenet.tflite` (3 988 392 octets, SHA-256 `153e303d70dcefa0b5052c0a1719dde417eb6f48020cd13f5bdc6e39c48c59f7`). Métadonnées vérifiées : deux entrées `img1`/`img2` (1×3×112×112 RGB, 0..1) et sortie `embeddings` (2×128) — il s'agit d'un modèle de vérification par paire.
3. Ajout de `tasks-vision` 1.2.3 et `tensorflow-lite` 2.16.1 ; signatures d'API vérifiées par décompilation des AAR avant écriture du code.
4. Écran prototype « Visages » avec détection locale sur une photo MediaStore, bouton de test, factory ViewModel et route de navigation.

### Tests exécutés et résultats réels

- `assembleDebug testDebugUnitTest` : **BUILD SUCCESSFUL**, 44 tâches, `libmediapipe_tasks_jni.so` et `libtensorflowlite_jni.so` empaquetés. APK **101,28 Mo**.
- `adb install -r` : **Success** sur le WP56.
- Test UI via `uiautomator dump` + `input tap` : écran « Prototype détection de visages » atteint, bouton « Tester sur une photo » actionné.
- Résultat affiché : **Terminé — Visages détectés : 0 — Durée détection : 10 ms — Chargement modèle : 163 ms — Image : IMG-20261123-WA0000.jpg — Taille décodée : 270x480**.
- `adb logcat` : aucun `FATAL`, aucune erreur MediaPipe/TensorFlow Lite.

### Limite constatée

Le moteur de détection s'exécute correctement, mais **aucun visage n'a encore été détecté** : la photo testée pourrait ne pas en contenir, ou être trop petit après sous-échantillonnage. Je ne considère donc pas la détection de visage comme validée. Un balayage des 20 photos récentes a été ajouté au prototype pour obtenir un cas réel ; compilation en cours.

### Résolution et résultat du balayage

- Deux tentatives de script ont échoué à cause de l'encodage de l'accent dans « récentes » dans PowerShell ; corrigé en cherchant « Tester 20 photos » sans accent avec un motif assoupli.
- **Balayage réel sur le WP56 : 20 photos analysées, 2 visages détectés** : `<photo-de-groupe-1.jpg>` (43 ms) et `<photo-de-groupe-2.jpg>` (39 ms). Durées par image comprises entre 5 et 43 ms. Aucun `FATAL`.
- ~~**La détection de visages est donc validée sur le matériel réel.**~~ **Correction après vérification utilisateur** : l'utilisateur a regardé les deux photos et confirmé qu'il y a **8 personnes sur chacune** (prises à quelques secondes d'intervalle), alors que le programme n'en a détecté **qu'1 par photo**. La détection technique fonctionne (inférence sans erreur) mais **sa précision est insuffisante** ; je ne la considère pas comme validée. Cause probable : décodage à `inSampleSize = 4` (environ 270×480), donc visages trop petits. À retester en pleine résolution puis, si nécessaire, avec des seuils de confiance abaissés. La classe d'embedding MobileFaceNet a été préparée (entrée NCHW 112×112, deux images identiques fournies au modèle, lecture du premier vecteur 128-dimensions) ; son test reste à faire.
- **Test en pleine résolution effectué** (`inSampleSize = 1`) : résultat réel — **toujours 1 visage détecté par photo** (95 ms et 98 ms, contre 39–43 ms en 1/4 de résolution). La résolution n'était donc pas la cause. Les trois seuils (`MinFaceDetectionConfidence`, `MinFacePresenceConfidence`, `MinTrackingConfidence`) sont abaissés de 0,5 à 0,3 pour un nouveau test.
- **Test à 0,3 effectué** : résultat réel — 2 visages sur `<photo-de-groupe-1.jpg>` (169 ms) et 1 sur `<photo-de-groupe-2.jpg>` (121 ms), total 3 sur 20 photos. L'abaissement aide mais reste très insuffisant au regard des 8 personnes présentes. Nouveau test à 0,1 lancé ; si le résultat reste faible, il faudra changer de détecteur (modèle longue distance pour photos de groupe) plutôt que de simplement jouer sur les seuils.
- **Test à 0,1 effectué** : résultat réel — 2 visages sur chaque photo (4 au total), 255 ms et 236 ms. Le gain est faible et le temps doublé : le réglage des seuils est abandonné.
- Ajout du détecteur dédié aux photos de groupe : modèle officiel **BlazeFace full-range** (Apache 2.0 vérifié, 1 083 786 octets, SHA-256 `3698b18f...ed2b181b` conforme), classe `FaceBoxDetector`, et bouton prototype « Tester detecteur groupe » qui affiche le nombre de boîtes et leurs scores. Cette étape mesure d'abord le nombre de visages détectés avant d'envisager le recadrage + landmarker sur chaque boîte.
- **Test du détecteur de groupe réussi sur le WP56** (résultat réel) : **8 boîtes sur `<photo-de-groupe-1.jpg>`** (scores 0,91 / 0,86 / 0,83 / 0,76 / 0,76 / 0,73 / 0,54 / 0,44, en 98 ms) et **8 boîtes sur `<photo-de-groupe-2.jpg>`** (0,96 / 0,90 / 0,87 / 0,82 / 0,75 / 0,71 / 0,52 / 0,49, en 78 ms). Cela correspond aux 8 personnes vues par l'utilisateur, dont 4 au second plan d'après lui. Aucun `FATAL`. Le Face Landmarker intégré seul trouvait 1–2 visages : le changement de détecteur est donc justifié par la mesure, pas par une supposition.
- Intégration suivante : `FaceDetector.detectGroup()` recadre chaque boîte avec 25 % de marge, demande les 478 points au Face Landmarker, puis renormalise les points sur l'image entière. Le balayage affichera désormais séparément le nombre de boîtes et le nombre de visages avec points.
- **Premier test de cette intégration échoué** (réel) : message UI « Erreur : cannot use a recycled source in createBitmap ». Cause : `Bitmap.createBitmap(source, …)` peut partager le tampon de pixels avec la source ; je recyclais chaque recadrage, ce qui invalide l'image d'origine au visage suivant. Correction : ne plus recycler les recadrages. **Test après cette correction : même erreur.** Investigation bytecode (`javap -c -p` sur `tasks-core-1.2.3.aar`) : la méthode `com.google.mediapipe.framework.image.BitmapImageContainer.close()` contient uniquement `bitmap.recycle()`. Donc **tout `BitmapImageBuilder(bitmap).build().use { … }` recycle le bitmap fourni**. C'est la vraie cause : `FaceBoxDetector.detect(bitmap)` recyclait l'image d'origine, puis `detectGroup()` essayait de faire `Bitmap.createBitmap(bitmap, …)` dessus. Correction retenue : fournir à MediaPipe des copies détachées (`bitmap.copy(config, false)`), et construire chaque recadrage avec `Canvas.drawBitmap` dans un bitmap indépendant plutôt qu'avec `Bitmap.createBitmap(source, …)` (qui partage le tampon de pixels).
- **Test du pipeline complet réussi sur le WP56** (résultat réel, 2026-11-23 20:39) : plus d'erreur `cannot use a recycled source`. Sur les 20 photos : **31 visages détectés**, dont **8 visages / 8 boîtes sur `<photo-de-groupe-1.jpg>`** (527 ms) et **8 visages / 8 boîtes sur `<photo-de-groupe-2.jpg>`** (476 ms). Aucun `FATAL`. Le nombre correspond aux 8 personnes vues par l'utilisateur, dont 4 au second plan. Le test d'embedding MobileFaceNet est lancé ensuite.
- **Premier test d'embedding échoué sur le WP56** (réel) : `Erreur : Internal error: Unexpected failure when preparing tensor allocations: tensorflow/lite/util.cc BytesRequired number of elements overflowed. Node number 73 (DEPTHWISE_CONV_2D) failed to prepare.` Pour ne pas deviner, la signature du fichier `mobile_facenet.tflite` a été lue directement dans le flatbuffer avec le paquet Python `tflite`, puis le modèle a été exécuté avec succès sur PC via `ai-edge-litert` : entrées `img1` et `img2` `[1,3,112,112]` float32, sortie `embeddings` `[2,128]`. Le modèle est donc valide ; le défaut venait du code Kotlin qui passait un tableau 3D `[1][3][12544]` (même nombre d'éléments, mais rang incorrect) au lieu d'un tableau 4D `[1][3][112][112]`. Correction appliquée dans `FaceEmbedder.embed()`.
- **Test d'embedding réussi sur le WP56** (résultat réel, 2026-11-23 20:47) : chargement des modèles **182 ms**, stabilité même image **1,0000** sur les deux photos, inférence **89 ms** par embedding, similarité entre les deux visages sélectionnés **0,5250**. Aucun `FATAL`. Comme je ne peux pas interpréter les images moi-même, j'ajoute un test qui affiche les recadrages alignés et la matrice complète des similarités entre les 8 visages de chaque photo, afin que l'utilisateur puisse vérifier visuellement les correspondances.
- **Premier test multi-visages réel** : chargement modèles **180 ms**, **8 visages détectés et 8 alignés** sur `<photo-de-groupe-1.jpg>` et autant sur `<photo-de-groupe-2.jpg>`. Les 8 boîtes donnent donc toutes des points MediaPipe exploitables. Limite observée du dump `uiautomator` : le `LazyRow` ne compose que 5 vignettes visibles (A1–A5) et la matrice est hors écran. Corrections : affichage des recadrages en deux rangées de 4 (plus de `LazyRow`) et duplication de la matrice dans le logcat avec le tag `MosaikMatrix`. Le logcat s'est révélé peu fiable (lignes évacuées par le volume de logs système) : la matrice a été remontée directement sous le statut dans l'UI, et la colonne rendue défilable avec `verticalScroll`. Erreur de compilation réelle corrigée au passage : `rememberScrollState` vient de `androidx.compose.foundation`, pas de `androidx.compose.runtime`.
- **Matrice 8×8 réelle obtenue sur le WP56** (2026-11-23, chargement 183 ms) : A1→B3 **0,98**, A2→B1 **0,97**, A3→B2 **0,95**, A4→B6 **0,93**, A5→B5 **0,93**, A6→B4 **0,96**, A7→B7 **0,93**, A8→B8 **0,96**. Tous les autres scores : **≤ 0,54** (le plus élevé hors diagonale est A2→B3 à 0,54 ; le 0,525 du test précédent correspondait à A1→B1, donc à deux personnes différentes). Chaque visage a un correspondant unique et les deux photos ont été prises à quelques secondes d'intervalle. C'est une mesure très encourageante, mais **la confirmation visuelle des paires par l'utilisateur reste nécessaire** avant de choisir un seuil de regroupement.
- **Interprétation visuelle finale confirmée par l'auteur** (2026-11-23) : la liste A1=B3, A2=B1, A3=B2, A4=B6, A5=B5, A6=B4, A7=B7, A8=B8 était la vraie correspondance ; le programme l'a retrouvée avec des scores 0,93–0,98, tous les autres à ≤ 0,54. Le questionnaire A1-B1, A2-B2, … a donné « Non » sauf A5-B5, A7-B7 et A8-B8, ce qui confirme la mesure. **Seuil de regroupement retenu : 0,75** (entre 0,54 et 0,93). Reconnaissance faciale **validée sur le WP56**. Leçon : ne pas présupposer l'appariement quand je demande une confirmation visuelle ; ici la correction de l'auteur était la liste de vérité, pas le questionnaire.

### Session 10 — câblage alignement / embedding

- Ajout de `FacePoint` (points normalisés MediaPipe conservés dans `FaceDetection`) et de `FaceAligner.kt` : recadrage 112×112 par similarité (yeux, nez, bouche), gabarit classique 112×112, ordonnancement gauche-droite pour éviter un visage à l'envers.
- Ajout dans le prototype d'un bouton « Tester embedding 2 visages » qui mesure la similarité d'une image avec elle-même (stabilité) et la similarité entre les deux visages détectés. L'interprétation « même personne ou non » est explicitement laissée à la vérification visuelle de l'utilisateur.
- **Premier build échoué** (réel) : `FaceAligner.kt:106` — `Math.toDegrees()` attendait un `Double` mais recevait un `Float` (`BUILD FAILED`, `ExitCode=1`). Corrigé par conversion explicite `.toDouble()`.
- **Deuxième build échoué** (réel) : `FacePrototypeViewModel.kt:264` et `:292` — « No value passed for parameter 'uri' ». Cause : j'ai édité les fichiers pendant que la compilation tournait, donc le compilateur a vu une signature `LoadedImage` modifiée avec d'anciens appels. Le fichier est désormais cohérent ; ces erreurs ne sont pas des problèmes de logique métier. Leçon : ne plus modifier `app/src` pendant un build.
- À la demande de l'utilisateur, ajout d'une **bande de vignettes des photos contenant des visages détectés** (`LazyRow` + Coil `AsyncImage`, avec le nombre de visages affiché sur chaque vignette). Cela permet une vérification visuelle directe de la détection, en complément du `uiautomator dump` qui ne donne que du texte.
- **Troisième build échoué** (réel) : `FacePrototypeScreen.kt:40` et `:106` — `Unresolved reference 'ContentScale'`. J'avais importé `coil.compose.ContentScale` alors que la classe vient de `androidx.compose.ui.layout.ContentScale` (vérifié dans `GalleryScreen.kt:39`). Import corrigé.

---

## 2026-11-24 — Session 11 : correction de cible — protection déplacée vers le coffre médias

### Demande de l'auteur

L'auteur a précisé : « je voulais un dossier protégé pour mettre les photos et vidéos qu'on veut, les personnes y a pas besoin de les protéger ». J'avais donc protégé le mauvais écran. Un questionnaire a confirmé deux choix :
1. données faciales : **chiffrées au repos mais sans prompt** sur la page Personnes ;
2. coffre : **déplacer** le média (copie chiffrée vérifiée, puis suppression de l'original de la galerie, avec restauration possible).

J'ai aussi expliqué simplement ce qu'est le stockage privé de l'app : dossier Android réservé à Mosaïk (`/data/user/0/com.mosaik.gallery/files`), invisible des autres apps et de la galerie, supprimé à la désinstallation, distinct de la carte SD et du cloud.

### Travail effectué

- Retrait du PIN/biométrie, de `FLAG_SECURE` et de l'auto-verrouillage de `PeopleScreen.kt` et `PeopleViewModel.kt`. Le chiffrement `face_data.enc` avec clé Keystore reste inchangé (`setUserAuthenticationRequired(false)`).
- Mise à jour des textes d'écran et des commentaires pour ne plus revendiquer une protection de l'écran Personnes.
- Création du coffre médias :
  - `data/vault/VaultStore.kt` : fichiers chiffrés en AES-256-GCM (IV aléatoire par fichier, tag 128 bits), clé `mosaik_vault_key` dans Android Keystore, index JSON chiffré, vérification taille + SHA-256 après chiffrement, aperçus déchiffrés seulement dans le cache privé et effacés au verrouillage, vignettes vidéo extraites avec `MediaMetadataRetriever`.
  - `data/vault/MediaStoreDeleter.kt` : `MediaStore.createDeleteRequest` à partir d'Android 11 ; suppression directe ou `RecoverableSecurityException` sur les anciennes versions. Pas de `MANAGE_EXTERNAL_STORAGE`.
  - `data/vault/VaultRepository.kt` : flux en deux phases (préparer la copie chiffrée, puis valider/annuler après la confirmation système), restauration dans MediaStore, suppression définitive, nettoyage des fichiers orphelins au démarrage.
  - `feature/vault/VaultViewModel.kt` et `feature/vault/VaultScreen.kt` : déverrouillage PIN/biométrie, `FLAG_SECURE`, verrouillage en arrière-plan, liste, restauration, suppression définitive.
  - `feature/gallery/GalleryScreen.kt` et `GalleryViewModel.kt` : bouton « Coffrer » sur chaque vignette, dialogue de confirmation, lancement de l'intent système de suppression, messages de résultat.
- Câblage dans `AppContainer`, `MosaikNavHost` (route `vault`, bouton « Coffre ») et `AndroidManifest.xml` (`WRITE_EXTERNAL_STORAGE` limité à `maxSdkVersion="28"` pour les anciens Android uniquement).
- Mise à jour de `DECISIONS_TECHNIQUES.md` et `PROCHAINES_ETAPES.md` pour enregistrer le changement de cible. La clé du coffre n'est **pas** liée cryptographiquement au PIN : seul le prompt vérifie le PIN/biométrie de l'appareil ; cette limite est documentée explicitement.

### Erreurs de compilation réellement rencontrées

1. `Mutex` importé depuis `kotlinx.coroutines` au lieu de `kotlinx.coroutines.sync` → corrigé.
2. J'ai écrit `java.io.DigestInputStream` alors que la classe est `java.security.DigestInputStream` → corrigé.
3. `rememberLauncherForActivityResult` importé depuis `androidx.compose.runtime` au lieu de `androidx.activity.compose` → corrigé.
4. `withLock` non importé alors que `Mutex` l'était → extension `kotlinx.coroutines.sync.withLock` ajoutée. Les erreurs « Cannot infer type » et les champs introuvables sur `PreparedVaultMove` dans `GalleryViewModel` étaient des erreurs en cascade de ce point.
5. Aucun de ces builds n'a produit d'APK : je ne considère donc pas cette étape comme terminée tant que la compilation n'est pas réussie.

### Tests exécutés et résultats

- Compilations réelles de la session 11 : après correction des imports et des doubles `Result`, `assembleDebug testDebugUnitTest` a réussi à trois reprises (`BUILD SUCCESSFUL`, 44 tâches). APK debug final : **108 617 122 octets**. Rapports JUnit : `FaceClusteringTest` 6 tests / 0 échec, `DateGroupingTest` 4 tests / 0 échec.
- Installation sur le WP56 : **Success**. Ouverture de « Personnes » sans prompt : textes réels observés « Données faciales chiffrées localement… » et « Aucun déverrouillage n'est demandé ici… », avec les personnes déjà enregistrées. Aucun `FATAL` dans le logcat.
- Ouverture du coffre : écran verrouillé puis fenêtre système `BiometricPrompt` confirmée dans les logs WindowManager ; l'auteur a validé le PIN/biométrie. Capture d'écran tentée sur l'écran du coffre : **contenu entièrement noir**, donc `FLAG_SECURE` vérifié visuellement.
- Test de déplacement avec un seul fichier choisi par l'auteur, `<capture-de-test.png>` (`_id=31566`, 1 388 737 octets) :
  1. Premier essai interrompu par l'erreur réelle **« Caller-provided IV not permitted »** : Android Keystore refusait l'IV fourni par l'app en chiffrement. Le média était toujours présent et aucun fichier chiffré valide n'avait été créé.
  2. Correctif : l'IV est désormais généré par le Keystore (`cipher.iv`), comme dans `SecureFaceStore`. Deuxième essai : dialogue système « Autoriser Mosaïk à supprimer cette photo ? » accepté, message « est dans le coffre chiffré », plus aucune ligne MediaStore pour `_id=31566`, fichier chiffré de **1 388 765 octets** (`12 + 1 388 737 + 16`), `index.enc` de 521 octets, 0 occurrence de `Screenshot`, `Pictures`, `content://`, `displayName` ou `PNG` dans les fichiers du coffre.
  3. Restauration : nouveau fichier MediaStore `_id=31581`, `<copie-test-coffre.png>`, même taille et même dossier `Pictures/Screenshots/` ; fichier chiffré et aperçu déchiffré supprimés du coffre.

### Bugs réels trouvés pendant le test matériel

1. **IV Keystore** : corrigé comme décrit ci-dessus.
2. **Index non réécrit après restauration/suppression** : `VaultStore.delete()` supprimait le fichier chiffré mais laissait l'entrée dans `index.enc` ; l'écran affichait encore le média avec un fichier introuvable. Corrigé par réécriture de l'index avant suppression, plus réparation automatique au chargement des entrées dont le fichier n'existe plus.
3. **`index.enc` effacé au démarrage** : `cleanupOrphans()` supprimait tous les fichiers d'extension `enc`, y compris l'index lui-même. Risque de perte de la liste du coffre. Corrigé en excluant explicitement `index.enc` du nettoyage. Ce bug a été observé après réinstallation : dossier `files/vault` vidé de son index.

### Vérification finale du 2026-11-24

Après le dernier correctif, un second cycle complet a été exécuté avec l'auteur :

- déplacement du même fichier de test recoffré, confirmation système acceptée, `index.enc` de 542 octets ;
- `am force-stop` puis relance : **fichier chiffré et index toujours présents** (le bug d'effacement de l'index est corrigé) ;
- déverrouillage validé par l'auteur : **article toujours affiché** dans le coffre ;
- passage en arrière-plan puis retour : écran **verrouillé** et dossier `cache/vault_preview` **vide** ;
- restauration : message « Média restauré dans la galerie et retiré du coffre », écran « Aucun média dans le coffre », `index.enc` réduit à 52 octets, nouvelle ligne MediaStore `_id=31595` de 1 388 737 octets ;
- aucun `FATAL EXCEPTION` dans le logcat (seules des lignes informatives `AndroidRuntime` provenant de `run-as`).

APK jalon final : `<chemin-du-projet>\app\build\outputs\apk\debug\app-debug.apk`, **108 660 861 octets**, `BUILD SUCCESSFUL in 1m 35s`, 44 tâches, 10 tests unitaires verts. Aucune suppression définitive d'un média n'a été demandée ni effectuée. Aucun commit ni publication GitHub.

---

## 2026-11-24 — Session 12 : finition de la page Personnes

### Demande de l'auteur

« On continue ? Tu me dis quand il faut le tel. » L'objectif était de continuer sans téléphone, puis de demander le WP56 seulement après compilation réussie.

### Travail effectué

1. Lecture complète de `PeopleViewModel.kt`, `PeopleScreen.kt`, `FaceEmbedding.kt`, `FaceIndexer.kt` et `SecureFaceStore.kt` : renommage, fusion, réassignation et suppressions existaient déjà, mais la suppression d'une seule personne n'était pas confirmée et l'écran présentait une liste de cartes.
2. Ajout dans `PeopleViewModel.kt` d'un état de recherche (`query`), d'une fonction pure `filterPeople()`, d'une confirmation avant suppression d'une personne (`confirmDeleteClusterId`, `askDeleteCluster`, `cancelDeleteCluster`) et du nettoyage des états de dialogue après suppression.
3. Réécriture de `PeopleScreen.kt` : champ de recherche, grille de portraits (`LazyVerticalGrid`), message « aucune correspondance », dialogue de confirmation avec le nom de la personne. Les dialogues de renommage, fusion et suppression totale existants sont conservés.
4. Création de `PeopleViewModelTest.kt` : 4 tests du filtrage (requête vide, casse, plusieurs résultats, aucun résultat).
5. **Choix volontaire** : pas de changement du format `face_data.enc` (version 1). Le recadrage des portraits à partir des boîtes faciales exigerait de stocker de nouveaux champs et de rendre le stockage rétrocompatible ; les 26 visages / 16 personnes déjà analysés sur le WP56 restent ainsi lisibles (décompte corrigé le 2026-11-25 ; 13 personnes avaient été notées par erreur). Ce point est documenté dans `DECISIONS_TECHNIQUES.md` et `PROCHAINES_ETAPES.md`, sans nouvelle décision de l'auteur.

### Erreur réelle et correction

- Premier build : `assembleDebug` réussi, mais `testDebugUnitTest` a échoué avec `14 tests completed, 1 failed` et `BUILD FAILED in 2m 7s`. Cause : mon test attendait un seul résultat pour la recherche « ALI », alors que « Alice » et « Alix » contiennent toutes les deux « ali ». Ce n'était pas un défaut de l'application. Correction : requête de test remplacée par « ALIC ». Leçon : vérifier que les données de test ne correspondent pas à plusieurs éléments avant d'écrire l'assertion.

### Tests exécutés et résultats réels

- Second build : `BUILD SUCCESSFUL in 1m 7s`, 44 tâches, `compileDebugKotlin` et `compileDebugUnitTestKotlin` réussis.
- Rapports JUnit : `FaceClusteringTest` 6 tests / 0 échec, `DateGroupingTest` 4 tests / 0 échec, `PeopleViewModelTest` 4 tests / 0 échec. Total **14 tests, 0 échec, 0 erreur, 0 ignoré**.
- APK : `<chemin-du-projet>\app\build\outputs\apk\debug\app-debug.apk`, **108 714 483 octets**, modifié le 2026-11-24 à 16:32:46.
- Installé sur le WP56 avec `adb install -r` : **Success**. Ouverture de « Personnes » **sans prompt PIN/biométrie** ; textes réels observés : « Données faciales chiffrées localement… », « Aucun déverrouillage n’est demandé ici… », champ « Rechercher une personne » et cartes « Personne 1…6 » en grille.
- Test réel de la recherche : saisie de « Personne 3 » → **une seule carte affichée** (« Personne 3 », 2 visages) ; après effacement, les cartes réapparaissent. La recherche fonctionne sur l'appareil.
- Test du bouton « Tout supprimer » : dialogue « Supprimer toutes les données faciales ? » affiché puis **annulé**, sans suppression.
- **Bug réel trouvé sur le WP56** : dans une carte dépliée, la ligne horizontale « Renommer / Fusionner / Supprimer » débordait de la cellule de grille ; le dump d'interface montrait « Renommer » mais **pas « Supprimer »**, donc la confirmation avant suppression d'une personne était inatteignable. Correction : les trois boutons sont empilés verticalement avec `fillMaxWidth()` dans `PersonCard`.
- Build après correction : `BUILD SUCCESSFUL in 1m 35s`, 44 tâches, 14 tests unitaires toujours verts. APK corrigé : **108 714 811 octets**. Réinstallation sur le WP56 : **Success**.
- Vérification finale sur l'APK corrigé, après réinstallation : carte dépliée avec « Masquer », « #1 », « Déplacer », « Renommer », « Fusionner » et **« Supprimer » tous présents dans le dump** (`Supprimer` à `[101,2334][297,2358]`) ; tap sur « Supprimer » → dialogue « Supprimer Personne 1 ? » avec texte d'avertissement, « Annuler » et « Supprimer » ; tap sur « Annuler » → dialogue fermé, « Personne 1 » toujours affichée, `files/face_data.enc` toujours à **71 002 octets** et daté du 2026-11-23, aucun `FATAL EXCEPTION` dans le logcat. Le rendu visuel des portraits doit encore être confirmé par l'auteur, car je ne peux pas interpréter les images.
- Aucun commit, push ou publication GitHub. Aucune clé release générée.

---

## 2026-11-24 — Session 13 : corbeille réelle dans l'application

### Demande de l'auteur

« On peut y aller » après la confirmation visuelle de la page Personnes. Objectif : implémenter la corbeille réelle, puis valider sur le WP56.

### Décision prise avec l'auteur

Deux options lui ont été proposées : corbeille système Android 11+ ou corbeille dans l'application. Il a choisi **la corbeille dans l'application**. Vérification préalable dans l'SDK 35 : `MediaStore.createTrashRequest` existe, mais aucune API publique fiable de restauration n'a été trouvée, et cette corbeille système est absente d'Android 8–10. Le choix retenu fonctionne donc sur `minSdk 26` et garantit la restauration.

### Travail effectué

1. `TrashStore.kt` : copie du média dans `files/trash`, contrôle de la taille copiée et calcul SHA-256 pendant la copie, index `trash_index.enc` chiffré en AES-256-GCM avec la clé Keystore `mosaik_trash_key`. L'IV est généré par le Keystore (`cipher.iv`) puis fourni au déchiffrement via `GCMParameterSpec`, comme pour le coffre.
2. `TrashPaths.kt` : helpers purs pour le dossier et le nom de restauration, afin de pouvoir les tester en JVM sans Android.
3. `TrashRepository.kt` : copie d'abord, suppression MediaStore avec `MediaStore.createDeleteRequest` ensuite, index écrit seulement après confirmation ; annulation ou échec supprime la copie. La restauration vérifie la taille **et** le SHA-256 avant de réécrire dans MediaStore, puis retire l'entrée de l'index et le fichier copié.
4. `TrashViewModel.kt` et `TrashScreen.kt` : liste des médias, vignette, taille, date, « Restaurer », « Supprimer » et confirmation avant suppression définitive. Aucun PIN n'est demandé sur cet écran ; l'interface précise que la corbeille n'est pas le coffre chiffré.
5. Galerie : deuxième launcher système, dialogue « Déplacer vers la corbeille ? » et bouton « Corbeille » sur chaque vignette en plus de « Coffrer ».
6. Navigation : ajout de la route `trash` et du titre « Corbeille ». Comme cinq boutons textuels ne tiennent pas dans la barre supérieure du WP56, « Visages », « Corbeille » et « Réglages » ont été regroupés dans un menu « Menu » ; « Coffre » et « Personnes » restent accessibles directement.
7. `TrashPathsTest.kt` : 5 tests unitaires des chemins et noms de restauration.

### Tests exécutés et résultats

- `assembleDebug testDebugUnitTest --no-daemon` : **BUILD SUCCESSFUL in 2m 39s**, 44 tâches (13 exécutées, 31 à jour), seul l'avertissement non bloquant sur la version XML du SDK.
- Rapports JUnit : `TrashPathsTest` 5 tests / 0 échec, `FaceClusteringTest` 6 / 0, `DateGroupingTest` 4 / 0, `PeopleViewModelTest` 4 / 0. Total **19 tests, 0 échec, 0 erreur, 0 ignoré**.
- APK : `<chemin-du-projet>\app\build\outputs\apk\debug\app-debug.apk`, **108 711 060 octets**.
- Première tentative d'installation : **`adb devices` a renvoyé `no devices/emulators found`** et la commande a été interrompue après 5 minutes. Après que l'auteur a rebranché le téléphone, `adb devices` a montré `<appareil-de-test> device` et `adb install -r` a renvoyé **Success**.
- Interface vérifiée sur le WP56 après installation : titre « Mosaïk », boutons « Coffre », « Personnes » et « Menu » dans la barre supérieure ; sur les vignettes, les boutons « Coffrer » et « Corbeille » sont tous deux visibles ; le menu affiche « Galerie », « Corbeille », « Visages » et « Réglages ». Aucun `FATAL EXCEPTION` dans le logcat avant la coupure.
- Nouvelle instabilité adb : le transport a été perdu juste après l'ouverture du menu, puis est revenu brièvement (`transport_id:2`) avant de retomber. Après que l'auteur a de nouveau stabilisé le câble, la validation complète ci-dessous a pu être menée à bien.

### Validation matérielle complète (2026-11-24)

1. Une image de test de **344 octets** a été générée localement puis poussée dans `/sdcard/DCIM/MosaikTest/test_corbeille.png` et indexée par MediaStore (`_id=31601`). Aucune photo personnelle n'a été utilisée.
2. Après rafraîchissement de la galerie, la vignette `test_corbeille.png` était visible avec les boutons « Coffrer » et « Corbeille ».
3. Tap sur « Corbeille » → dialogue « Déplacer vers la corbeille ? » nommant le fichier → tap sur « Déplacer » → fenêtre système « Autoriser Mosaïk à supprimer cette photo ? » avec « Refuser » et « Autoriser » → autorisation acceptée.
4. Résultat : message « « test_corbeille.png » est dans la corbeille. », **aucune ligne MediaStore** pour ce fichier, copie privée `files/trash/<uuid>.bin` de **344 octets** et index chiffré `trash_index.enc` de **434 octets**.
5. Ouverture de l'écran « Corbeille » via le menu : texte « Médias conservés dans le stockage privé de Mosaïk. L'index est chiffré localement. », carte « test_corbeille.png », « Photo • 344 o », « Retiré le 24/11/2026 17:55 », boutons « Restaurer » et « Supprimer ».
6. Restauration : message « Média restauré dans la galerie et retiré de la corbeille. », nouvelle ligne MediaStore `_id=31602`, nom `mosaik_1795539368076_test_corbeille.png`, taille **344 octets**, chemin `DCIM/MosaikTest`, copie supprimée et index réduit à **52 octets**.
7. Second déplacement du même fichier, puis tap sur « Supprimer » → dialogue « Supprimer définitivement ? » avec avertissement et « Annuler » → confirmation acceptée. Résultat : message « Média supprimé définitivement de la corbeille. », corbeille vide, index **52 octets**, aucune ligne MediaStore `test_corbeille`, dossier `/sdcard/DCIM/MosaikTest` vidé puis supprimé.
8. Aucun `FATAL EXCEPTION` dans le logcat. `files/face_data.enc` reste à **71 002 octets** et daté du 2026-11-23 : les 26 visages / 16 personnes ne sont pas affectés (décompte corrigé le 2026-11-25).

La corbeille est donc **terminée et validée sur matériel réel**. L'auteur a répondu « c bon, continue » après la suppression définitive. Aucun commit, push ou publication GitHub. Aucune clé release générée.

---

## 2026-11-25 — Session 14 : sauvegarde/restauration locale implémentée, build vert, validation réelle en attente

### Demande de l'auteur

La question posée était : « est ce que tu as besoin du telephone ou tu peux avancer sans ? ». Réponse donnée : le téléphone reste nécessaire pour la validation réelle de la sauvegarde/restauration (saisie du mot de passe, refus d'un mauvais mot de passe, restauration du thème), mais les documents et l'avertissement de taille peuvent être préparés sans lui.

### Travail effectué avant cette session (code de la sauvegarde)

- `BackupCrypto.kt` : conteneur `MOSAIKB1`, sel 16 octets, IV 12 octets, PBKDF2WithHmacSHA256 120 000 itérations, AES-256-GCM tag 128 bits, streaming.
- `BackupManifest.kt` : manifeste `MOSAIK-MANIFEST-1`, chemin, catégorie, SHA-256 et taille par fichier, contrôle des chemins.
- `BackupSelection.kt` : 7 catégories toutes présentées dans une liste avec cases à cocher, wording conservé.
- `BackupArchive.kt` : export ZIP temporaire puis chiffrement, restauration fichier par fichier, contrôle nom + taille, `IS_PENDING`, favoris Android 11+, réencryption des clés Keystore non exportables (coffre, visages, corbeille).
- `BackupViewModel.kt` et `BackupScreen.kt` : dossier choisi via SAF, mot de passe jamais stocké (`char[]` remis à zéro), progression, messages et erreurs.
- Exports/imports ajoutés dans `SecureFaceStore`, `VaultStore`, `TrashStore` et `SettingsDataStore` ; câblage dans `AppContainer` et `MosaikNavHost`.

### Erreur réelle et correction

- Premier build : `Suspend function 'suspend fun allItems(): List<MediaItemEntity>' should be called only from a coroutine or another suspend function` à `BackupArchive.kt:247`. `exportMedia()` a été rendue `suspend`. Aucun APK n'a été produit par cette tentative.

### Tests exécutés et résultats réels

- Build final : `BUILD SUCCESSFUL in 3m 40s`, puis `BUILD SUCCESSFUL in 3m 23s` après l'ajout de l'avertissement de taille, 44 tâches (9 exécutées, 35 à jour), seul l'avertissement non bloquant sur la version XML du SDK.
- Rapports JUnit : `BackupCryptoTest` 5/5, `BackupManifestTest` 9/9, `TrashPathsTest` 5/5, `FaceClusteringTest` 6/6, `DateGroupingTest` 4/4, `PeopleViewModelTest` 4/4 = **33 tests, 0 échec, 0 erreur, 0 ignoré**.
- APK : `<chemin-du-projet>\app\build\outputs\apk\debug\app-debug.apk`, **108 758 503 octets** ; installation sur le WP56 : **Success**.
- Interface vérifiée sur le WP56 : menu « Sauvegarde locale », 7 propositions avec cases à cocher, décochage fonctionnel, sélecteur Android ouvert et fichier choisi `content://com.android.providers.downloads.documents/document/34`.
- **Validation réelle non obtenue** : la saisie de `<mot-de-passe-fictif>` n'a pas montré les points du mot de passe dans le dump `uiautomator` ; aucune archive chiffrée créée, aucun mauvais mot de passe refusé, aucune restauration du thème observée.

### Problème de taille observé et correction

- Un export avec tout coché a créé une archive temporaire de **1 245 616 544 octets** avant arrêt. Requêtes MediaStore réelles : 5 089 images pour 2 767 058 895 octets et 716 vidéos pour 12 424 824 976 octets, soit environ 15 Go. Ce n'est pas un défaut du chiffrement : l'interface n'avertissait simplement pas de la taille.
- Correction ajoutée le 2026-11-25 dans `BackupScreen.kt` : un avertissement apparaît en mode « Sauvegarder » quand « Photos et vidéos » est coché, en indiquant le volume observé (~15 Go sur le téléphone de test) et la possibilité de décocher la case pour une petite sauvegarde.
- Vérification après cette correction : `BUILD SUCCESSFUL in 3m 23s`, 33 tests toujours verts, APK toujours à 108 758 503 octets. Aucune installation de cette version n'a encore été faite sur le WP56.

### Nettoyage et état documentaire

- Restent sur l'appareil : `/sdcard/DCIM/MosaikTest/test_backup.png` (343 octets) et `/sdcard/Download/mosaik-sauvegarde.bin` (0 octet). Le cache `cache/mosaik_backup/archive.zip` de 1,2 Go a été supprimé après `force-stop`.
- `PROCHAINES_ETAPES.md`, `ETAT_ACTUEL.md`, `FEUILLE_DE_ROUTE.md` et ce journal ont été mis à jour sans présenter la sauvegarde comme validée.
- Aucun commit, push ou publication GitHub. Aucune clé release générée.

### Suite sans téléphone (2026-11-25, même session)

L'auteur a confirmé qu'il ne pouvait pas brancher le WP56 pour l'instant et a demandé s'il restait d'autres choses à faire. Travaux effectués sans appareil :

1. `git init` dans `<chemin-du-projet>` puis `git add -A` : **fichiers indexés**, aucun commit, aucun `push`, aucun dépôt distant configuré.
2. Contrôle des fichiers staged : aucune correspondance pour `jks`, `keystore`, `secret`, `.env`, `local.properties`, `.apk`, `.bin`, `.enc` ou `private`. Les trois modèles Apache 2.0 (`blaze_face_full_range.tflite`, `face_landmarker.task`, `mobile_facenet.tflite`) sont bien présents dans `app/src/main/assets/models`.
3. Création de `release/README.md` : procédure `keytool` avec mot de passe **choisi par l'auteur**, jamais écrit dans le dépôt, et commandes de vérification de la future signature. Aucune clé générée.
4. `.gitignore` déjà conforme : `*.jks`, `*.keystore`, `*.p12`, `*.pem`, `*.key`, `keystore.properties`, `signing.properties`, `secrets.properties`, `.env` sont exclus.

L'auteur a ensuite choisi « Plan de l'éditeur (recommandé) » parmi les travaux possibles sans téléphone.

### Plan de l'éditeur — préparé, non validé, sans code

- `FEUILLE_DE_ROUTE.md` §5 a été développé : principe de **non-écrasement de l'original**, paramètres d'édition stockés dans le stockage privé, aperçu recalculé, export d'une copie via SAF, aucun réseau.
- Périmètre V1 proposé : recadrage, rotation 90°, retournements, luminosité, contraste, saturation, exposition, filtres simples, annuler/rétablir, comparaison avant/après, export JPEG/PNG. Exclus : courbes, balance des blancs avancée, texte, dessin, retouche localisée, vidéo, IA générative.
- L'option « modifier directement l'original avec sauvegarde récupérable » est écartée dans ce plan au profit du non-écrasement ; elle doit être confirmée par l'auteur.
- Points encore à valider avant tout code : médias du coffre éditables ou non, stockage et nettoyage des paramètres, formats d'export.
- Critères prévus : SHA-256 de l'original identique avant/après, fichier exporté lisible, undo/redo fiables, aucun crash sur cas limite, aucune permission réseau ajoutée, tests sur image de test puis confirmation visuelle.
- **Aucun fichier source d'éditeur n'a été créé** ; `PROCHAINES_ETAPES.md` indique explicitement que la validation est nécessaire avant implémentation.

### Session 15 — validation du plan, implémentation de l'éditeur V1, sauvegarde validée

L'auteur a répondu « Plan proposé (recommandé) » : l'éditeur est implémenté sans écraser les originaux, médias du coffre non éditables en V1, export copie JPEG/PNG via SAF.

**Fichiers créés** : `domain/editor/EditParams.kt`, `EditMath.kt`, `EditHistory.kt`, `data/editor/EditStore.kt`, `ImageEditor.kt`, `feature/editor/EditorViewModel.kt`, `EditorScreen.kt`, `test/.../EditMathTest.kt`. **Fichiers modifiés** : `MosaikApplication.kt`, `MosaikNavHost.kt`, `GalleryScreen.kt`.

**Erreurs réelles corrigées** :
1. `MosaikNavHost.kt:208` — `Uri.decode()` renvoie `String`, pas `Uri` ; remplacé par `Uri.parse(Uri.decode(...))`.
2. `EditMathTest.kt:50` — le coefficient alpha de la matrice 4×5 est à l'indice 18, pas 17 ; le test a été corrigé, pas le code.
3. Un premier build lancé avec un délai de 600 s a été coupé pendant `compileDebugKotlin` ; relance avec 1 800 s.

**Résultats de build** : `BUILD SUCCESSFUL in 1m 24s`, 44 tâches ; rapports JUnit `BackupCryptoTest` 5, `BackupManifestTest` 9, `TrashPathsTest` 5, `EditMathTest` 8, `FaceClusteringTest` 6, `DateGroupingTest` 4, `PeopleViewModelTest` 4 = **41 tests, 0 échec, 0 erreur, 0 ignoré**. APK **108 820 314 octets**, `adb install -r` → **Success** sur `<appareil-de-test>`.

**Validation sauvegarde/restauration sur le WP56** (après réautorisation USB) :
- Sélection réduite à « Personnes + Réglages » : décochage de Corbeille, Coffre, Albums, Favoris et Photos et vidéos vérifié dans le dump ; les positions des cases n'ont pas bougé.
- Le clavier ouvert masquait le bouton « Choisir le dossier » : fermeture avec `input keyevent 4` avant le tap. Mot de passe `<mot-de-passe-fictif>` → 14 points dans `EditText`.
- SAF : fichier `content://com.android.providers.downloads.documents/document/35`, création → « Sauvegarde terminée : 3 fichier(s) protégé(s) par le mot de passe. », fichier `mosaik-sauvegarde (1).bin` de **33 255 octets**.
- En-tête `4d 4f 53 41 49 4b 42 31` (`MOSAIKB1`), version 1, sel 16 octets ; `strings` ne renvoie que `MOSAIKB1` : aucun `DARK`, `LIGHT`, `theme_mode`, `preferences_pb` ou `face_data` en clair.
- `<mot-de-passe-fictif-incorrect>` (11 points) → « Mot de passe incorrect ou sauvegarde corrompue », thème inchangé.
- Thème passé en `LIGHT` (`2a 05 4c 49 47 48 54`) puis restauré avec le bon mot de passe → « Restauration terminée : 0 média(s) restauré(s), 0 média(s) du coffre, 0 média(s) de la corbeille, 1 sauvegarde(s) de vis… », thème revenu `DARK` (`2a 04 44 41 52 4b`).
- Après restauration, `face_data.enc` fait toujours **71 002 octets** et l'écran Personnes s'ouvre sans PIN. Le décompte affiché dans l'UI a donné 16 cartes « Personne N » lors d'un passage, alors que l'état historique notait 13 personnes : point laissé ouvert à ce stade, puis résolu en session 16 (voir ci-dessous).

**Validation éditeur terminée sur le WP56** : image de test `editor_test.png` (360×240, 1 979 octets) poussée dans `DCIM/MosaikTest`, SHA-256 `ba64419d34baf25220a2fc1ee9d342124486fb42a1f75e063372e24b485d7cb8`, indexée `_id=31615`. Ouverture via « Modifier » → écran éditeur affiché, aperçu `ImageView` visible, rotation ↻ → `files/editor/31615.txt` contient `rotation=90`, Annuler → `rotation=0`, Rétablir → `rotation=90`. Filtre « Noir et blanc » → `filter=NOIR_BLANC`. Export JPG `mosaik-edit-31615.jpg` de 4 660 octets puis PNG `mosaik-edit-31615.png` de 1 547 octets, tous deux 240×360, avec le message « Copie exportée. L'original n'a pas été modifié. ». SHA-256 de l'original inchangé après les deux exports ; aucun `FATAL` dans le logcat. Plusieurs coupures `adb unauthorized` sont survenues pendant les tests et ont nécessité de réaccepter le débogage USB.

**Confirmation visuelle reçue** : l'auteur a ouvert l'original et les deux copies exportées sur son PC et a répondu « c bon ». Nettoyage effectué ensuite : entrées MediaStore `31615` et `31603` supprimées, images de test et archives supprimées du téléphone, paramètre privé `files/editor/31615.txt` supprimé.

**Point initialement non résolu** : l'écran Personnes a affiché 16 cartes « Personne N » lors d'un comptage après restauration, alors que l'état historique notait 13 personnes. Il a été résolu en session 16, ci-dessous.

### Session 16 — clarification du décompte Personnes

L'auteur a choisi « Clarifier Personnes (recommandé) ». Aucune donnée faciale n'a été modifiée.

1. Premiers comptages par `uiautomator dump` : 13 cartes puis 4 cartes selon les défilements. La cause était double : les gestes partaient parfois de l'en-tête hors de la liste, et les défilements sautaient des lignes. Un passage plus lent a montré les cartes 7, 8 et 9, puis un passage complet du haut vers le bas a donné 16 cartes.
2. Un script de comptage UI a annoncé 28 visages, en attribuant 2 visages aux cartes 11 et 12 ; un dump direct montrait 1 visage pour ces cartes. Le comptage UI par position n'étant pas fiable, une vérification autoritaire a été faite.
3. Lecture du code : `PeopleViewModel.refreshUi()` génère le nom par position (`displayName ?: "Personne ${index + 1}"`) et `SecureFaceStore.exportJson()` exporte un JSON logique version 1. Le conteneur `MOSAIKB1` contient `data/people.json` dans un ZIP chiffré.
4. Sauvegarde temporaire sur le WP56 avec la **seule catégorie Personnes** cochée, mot de passe de test `<mot-de-passe-fictif>`, SAF → `mosaik-verify.bin`, **33 032 octets**, message « Sauvegarde terminée : 2 fichier(s) protégé(s) par le mot de passe. ».
5. Déchiffrement sur le PC avec un programme JDK 17 lisant l'en-tête (`MOSAIKB1`, version 1, sel 16 octets, IV 12 octets, 120 000 itérations, taille claire 32 956 octets), PBKDF2WithHmacSHA256 + AES-256-GCM. ZIP ouvert : entrées `data/people.json` et `manifest.txt`.
6. **Résultat réel** : `version=1`, **`faces` = 26**, **`clusters` = 16**, 26 `embeddingIds` au total, chaque visage référencé exactement une fois, **aucun `displayName` enregistré**. Les noms « Personne 1 » à « Personne 16 » sont donc bien générés à l'affichage ; les 16 cartes vues à l'écran sont correctes. Le chiffre historique de 13 personnes était une erreur de comptage visuel, pas une perte de données.
7. `face_data.enc` reste à **71 002 octets** et daté du 2026-11-25 13:03, identique avant et après la vérification. Aucune analyse faciale ni fusion ni suppression n'a été lancée.
8. Nettoyage : `mosaik-verify.bin` supprimé du téléphone, entrée MediaStore `downloads/31618` supprimée, fichiers temporaires PC supprimés. Aucun commit ni push.

### Session 17 — intégration SQLCipher et chiffrement de l'index

L'auteur a choisi « Reconstruire (recommandé) » pour la migration de l'index en clair : suppression au premier lancement puis reconstruction depuis MediaStore, sans toucher aux médias ni aux favoris.

1. Vérification de l'artefact avant intégration : `net.zetetic:sqlcipher-android:4.9.0` présent sur Maven Central (AAR de **9 121 373 octets**), classe `net.zetetic.database.sqlcipher.SupportOpenHelperFactory(byte[])` compatible Room, `libsqlcipher.so` fourni pour 4 ABI, licence BSD récupérée sur le dépôt officiel.
2. État initial sur le WP56 : `databases/mosaik_index.db` de 1 789 952 octets avec en-tête en clair `53 51 4c 69 74 65 20 66 6f 72 6d 61 74 20 33 00`.
3. Fichiers modifiés : `gradle/libs.versions.toml` (version et library SQLCipher), `app/build.gradle.kts` (dépendance), `THIRD_PARTY_LICENSES.md` (version intégrée). Fichiers créés : `DatabasePassphrase.kt` (phrase aléatoire de 32 octets, chiffrée AES-256-GCM par la clé Keystore non exportable `mosaik_db_key`, fichier `files/db_key.enc`), `MosaikDatabase.kt` (`System.loadLibrary("sqlcipher")`, `openHelperFactory`, suppression de l'ancien index détecté par son en-tête et de ses fichiers `-wal`/`-shm`/`-journal`), `SqliteHeaderTest.kt` (6 tests de détection de l'en-tête en clair).
4. Aucun rekey : l'index est reconstruit automatiquement par `GalleryViewModel.init { refresh() }` via `MediaStoreIndexer`. Les favoris restent lus dans MediaStore, donc conservés.
5. Build : **`BUILD SUCCESSFUL in 17m 24s`**, 44 tâches. Rapports JUnit : **47 tests, 0 échec, 0 erreur, 0 ignoré** (`BackupCryptoTest` 5, `BackupManifestTest` 9, `SqliteHeaderTest` 6 nouveaux, `TrashPathsTest` 5, `EditMathTest` 8, `FaceClusteringTest` 6, `DateGroupingTest` 4, `PeopleViewModelTest` 4).
6. APK : `<chemin-du-projet>\app\build\outputs\apk\debug\app-debug.apk`, **128 274 046 octets** ; `adb install -r` → **Success** sur `<appareil-de-test>`.
7. Validation matérielle : après premier lancement, en-tête de `mosaik_index.db` devenu `ce c8 27 b3 a7 1d 65 89 46 f7 38 bd 23 cd 93 bd`, `files/db_key.enc` de **60 octets**, base de 4 096 octets avec WAL de 1 854 032 octets. La galerie affiche à nouveau les en-têtes de jour (24, 23, 22 novembre 2026) et les boutons sur les vignettes ; aucun `FATAL EXCEPTION`.
8. Persistance : après `am force-stop` puis relance, même en-tête chiffré et même clé, sans erreur. L'écran Personnes fonctionne toujours ; `face_data.enc` reste inchangé (71 002 octets, daté du 2026-11-25 13:03).
9. Contenu de l'APK vérifié : `libsqlcipher.so` présent pour `arm64-v8a`, `armeabi-v7a`, `x86` et `x86_64`. Aucun PIN ajouté, manifeste inchangé (aucune permission réseau).

**Aucun commit, push ou publication GitHub. Aucune clé release générée.**

### Session 18 — migration locale (en cours)

L'auteur a choisi « Même réseau, minimum de permissions (recommandé) » et confirme n'avoir que le WP56. Le plan initial à base de point d'accès / Wi-Fi Direct est donc remplacé.

1. Vérification préalable : aucun code réseau, socket, QR ou TLS n'existait dans `app/src` ; le manifeste ne contenait aucune permission réseau. Vérification de `com.google.zxing:core` : 3.5.3 est la dernière version sur Maven Central et la licence Apache-2.0 a été lue sur le dépôt officiel.
2. Fichiers purement JVM créés : `MigrationFraming` (trames 17 octets d'en-tête + contenu 64 KiB max + SHA-256, lecture/écriture de flux), `MigrationPairing` (code à 6 chiffres dérivé du nonce, comparaison à temps constant), `MigrationManifest` (`MOSAIKM1`, entrées chemin/taille/SHA-256). Tests JUnit correspondants : **9 + 8 + 10 = 27 tests écrits**, non encore exécutés au moment de cette note.
3. Fichiers Android créés : `MigrationIdentity` (certificats EC éphémères dans Android Keystore, TLS 1.3 si disponible sinon 1.2, empreinte courte de 12 caractères, certificat client exigé, adresse IP locale en priorisant `wlan`), `MigrationTransport` (jumelage code + mot de passe éphémère + manifeste, trames accusées, vérification SHA-256 globale).
4. `BackupArchive` : paramètre `workDirectory` optionnel pour isoler le ZIP temporaire de la migration, et `restoreForMigration()` qui **conserve** réglages et visages existants, ajoute coffre/corbeille et ignore les médias déjà présents. La restauration classique garde son comportement d'écrasement.
5. UI : `MigrationViewModel` (rôle récepteur/émetteur, préparation, QR, saisie IP/port/code/empreinte, confirmation du récepteur, progression, bilan) et `MigrationScreen` (QR généré par ZXing **sans caméra**, 7 cases à cocher `BackupCategory`). Câblage : route `migration`, titre, entrée Menu, factory dans `AppContainer` avec répertoire de travail distinct.
6. Manifeste : **une seule permission ajoutée, `INTERNET`**. Aucune permission Wi-Fi, localisation, caméra ou notification. Attribution ZXing ajoutée dans `THIRD_PARTY_LICENSES.md`.
7. **Premier build complet : échec réel de compilation.** `BUILD FAILED in 9m 9s`, 30 tâches exécutées, une seule erreur : `MigrationScreen.kt:155:54 Unresolved reference 'align'` (extension `Modifier.align` non importée). Corrigé en remplaçant l'alignement par un `Box(contentAlignment = Alignment.Center)`, sans ajout de dépendance.
8. **Deuxième build : compilation réussie, tests en échec.** `74 tests completed, 2 failed` ; `BUILD FAILED in 4m 34s`, 44 tâches, APK produit. Échecs : `MigrationManifestTest.un manifeste est decode apres encodage` et `un manifeste vide est valide`. L'APK a été généré malgré l'échec des tests.
9. **Diagnostic réel** : un test temporaire (supprimé depuis) a affiché le texte encodé. `appendLine()` produit un `\r\n` final sur Windows et `String.lineSequence()` renvoie une **8ᵉ ligne vide** au lieu de 7 ; la validation `lines.size != 5 + count` rejetait donc le manifeste. Ce défaut aurait aussi pu varier selon la plateforme. Corrigé en écrivant explicitement `\\n` dans `encode()` et en ignorant une seule ligne vide finale dans `decode()` (avec `removeSuffix("\\r")` pour compatibilité).
10. **Troisième build : réussi.** `BUILD SUCCESSFUL in 1m 47s`, 44 tâches, **74 tests, 0 échec, 0 erreur, 0 ignoré** : `BackupCryptoTest` 5, `BackupManifestTest` 9, `SqliteHeaderTest` 6, `TrashPathsTest` 5, `EditMathTest` 8, `FaceClusteringTest` 6, `MigrationFramingTest` 9, `MigrationManifestTest` 10, `MigrationPairingTest` 8, `DateGroupingTest` 4, `PeopleViewModelTest` 4.
11. APK : `<chemin-du-projet>\app\build\outputs\apk\debug\app-debug.apk`, **128 652 035 octets**. Le premier `adb devices` avait renvoyé une liste vide ; après rebranchement et autorisation USB, l'appareil `<appareil-de-test>` est réapparu.
12. **Installation réussie** : `adb install -r '<chemin-du-projet>\app\build\outputs\apk\debug\app-debug.apk'` → **Performing Streamed Install / Success** sur le WP56.
13. **Vérification matérielle de l'écran** : après `am force-stop` puis relance, `Menu` → « Migration locale » s'ouvre sans crash. Le dump `uiautomator` montre le texte sur le même Wi-Fi, les deux onglets « Recevoir » et « Envoyer » et le bouton « Préparer la réception ». Aucun `FATAL EXCEPTION` dans le logcat.
14. **Préparation réception vérifiée** : après appui sur « Préparer la réception », le dump montre le QR (`content-desc="QR code de migration locale"`), l'adresse IP locale, le port, un code à 6 chiffres, une empreinte de 12 caractères, le message « En attente de l'ancien téléphone… » et « Terminer ». Aucun `FATAL EXCEPTION`. Une capture d'écran a été enregistrée hors du dépôt pour confirmation visuelle ; **le modèle ne peut pas interpréter l'image**, l'avis de l'auteur reste demandé. Les valeurs sont volontairement non recopiées ici car elles sont éphémères.
15. **Interface émetteur vérifiée** : l'onglet « Envoyer » affiche les quatre champs, les 7 cases à cocher, l'avertissement de volume et le bouton « Se connecter et envoyer ». Le champ « Port » contient `8787` par défaut : il devra être remplacé par le port affiché par le récepteur. Aucun transfert réel n'a été lancé.
16. **Bug réel trouvé puis corrigé** : après le passage « Recevoir » → « Envoyer », le dump affichait « Socket closed » et « Réessayer ». Cause : `setRole()` appelle `closeAll()`, ce qui annule le `Job` de réception ; l'exception d'annulation était attrapée par le `catch (Exception)` et réécrivait l'état en `ERROR` après la remise à zéro. Correction : `catch (CancellationException) { throw e }` ajouté dans `startReceiving()` et `startSending()`, avec import correspondant.
17. **Build final et vérification de la correction** : `BUILD SUCCESSFUL in 2m 47s`, 44 tâches (10 exécutées, 34 à jour), **74 tests, 0 échec, 0 erreur, 0 ignoré**. Nouvel APK `<chemin-du-projet>\app\build\outputs\apk\debug\app-debug.apk`, **128 708 542 octets**, réinstallé avec **Success**. Nouveau cycle sur le WP56 : préparation réception → QR/IP/port/code/empreinte affichés → passage « Envoyer » → retour « Recevoir ». `Socket closed` absent des deux dumps, aucun `FATAL EXCEPTION`. **Aucun transfert entre deux appareils lancé** ; une seule capture d'écran hors dépôt permettra à l'auteur de confirmer visuellement le QR.
18. **Décision de l'auteur** : garder le **mot de passe aléatoire éphémère** pour l'archive de migration. La variante « mot de passe choisi et saisi des deux côtés » est écartée ; aucun code à modifier pour ce point.
19. **Confirmation visuelle reçue** : l'auteur a vérifié le QR, l'adresse IP, le port, le code à 6 chiffres et l'empreinte courte affichés sur le WP56, puis a répondu « c bon ». La validation de l'écran de migration est donc terminée ; seul le transfert réel entre deux appareils reste non vérifié.

### Session 19 — supports externes (microSD)

L'auteur a choisi de continuer par les supports externes. Aucune modification de code n'était nécessaire pour la microSD : `MediaStoreIndexer` interroge déjà `EXTERNAL_CONTENT_URI`, qui couvre tous les volumes externes.

1. `adb shell sm list-volumes all` montre `public:179,1 mounted <volume-microsd>`, en plus des volumes privés/émulés. `df -h /storage/<volume-microsd>` indique environ **28 Go libres sur 30 Go**. Les dossiers standards existent, mais aucune photo ou vidéo préexistante n'a été trouvée sur la carte.
2. Une image PNG valide de **180 octets**, 64×64 rouge, a été créée localement puis poussée dans `/storage/<volume-microsd>/DCIM/MosaikTest/mosaik_sd_test.png`. Après un scan média, `content query` renvoie `_id=31622`, `volume_name=<volume-microsd>` et le chemin attendu : MediaStore a donc bien indexé la microSD.
3. Après redémarrage de l'application et retour à « Galerie », le dump `uiautomator` affiche `mosaik_sd_test.png` en première position sous « Mercredi 25 novembre 2026 ». Aucun `FATAL EXCEPTION` ni erreur de décodage Coil dans le logcat. L'auteur a confirmé visuellement : « Oui, elle est visible ».
4. Nettoyage : ligne MediaStore `31622` supprimée, fichier et dossier `DCIM/MosaikTest` supprimés de la carte. Après relance de l'application, `TestStillVisible=False` : la galerie est revenue à son état initial.
5. **USB OTG non testé** : l'auteur a répondu « Non, pas de clé USB ». Aucun fonctionnement USB n'est donc affirmé.
6. L'auteur a choisi de poursuivre avec les actions sur microSD. Une seconde image de test de **179 octets** a été poussée dans `/storage/<volume-microsd>/DCIM/MosaikTest/mosaik_sd_action.png` (`_id=31623`, `volume_name=<volume-microsd>`).
7. **Corbeille depuis la microSD réussie** : le dialogue « Déplacer vers la corbeille ? » puis la confirmation système « Autoriser Mosaïk à supprimer cette photo ? » ont abouti au message « est dans la corbeille ». Plus aucune ligne MediaStore ni fichier sur la carte ; entrée visible dans la corbeille (« Photo • 179 o »). La restauration a réussi (« Média restauré dans la galerie et retiré de la corbeille ») **mais le fichier est revenu sur le stockage interne** : nouvelle ligne `_id=31624`, `volume_name=external_primary`, chemin `/storage/emulated/0/DCIM/MosaikTest/...`. Entrée et fichier supprimés ensuite.
8. **Coffre depuis la microSD réussi** : nouvelle image `_id=31625` sur la carte, dialogue « Déplacer vers le coffre ? » puis confirmation système ; message « est dans le coffre chiffré ». L'auteur a déverrouillé le coffre par PIN/biométrie ; entrée « Photo chiffrée » visible. La restauration a réussi (« Média restauré dans la galerie et retiré du coffre ») **mais là aussi sur le stockage interne** : `_id=31626`, `volume_name=external_primary`, chemin `/storage/emulated/0/DCIM/MosaikTest/...`. Entrée et fichier supprimés ensuite.
9. **Limitation réelle observée** : `MediaItem`, les index chiffrés corbeille/coffre et `insertIntoMediaStore()` ne conservent pas `volume_name`. Une image originaire de la microSD est donc restaurée sur `external_primary`. Aucune perte de données, mais le volume d'origine n'est pas respecté. Tous les fichiers et lignes MediaStore de test ont été nettoyés ; la galerie est revenue à son état initial.
10. **Décision de l'auteur** : corriger la limitation (« Oui, corriger »). Correctif codé : nouvel utilitaire `MediaVolumes` (volume par défaut `external_primary`, collections de restauration avec repli) ; `volumeName` ajouté à `MediaItem`, `MediaItemEntity`, `TrashItem`, `VaultItem` ; lecture de `MediaStore.MediaColumns.VOLUME_NAME` dans `MediaStoreIndexer` ; migration Room additive 1 → 2 ; sérialisation des index chiffrés avec valeur par défaut pour les anciennes entrées ; `insertIntoMediaStore()` des deux dépôts utilisant le volume d'origine puis le stockage interne en repli ; 4 tests unitaires ajoutés. Build `BUILD SUCCESSFUL in 6m`, 44 tâches, **78 tests verts** (0 échec, 0 erreur, 0 ignoré), APK **128 835 214 octets**. Installation `Success` sur le WP56 une fois le téléphone rebranché.
11. **Validation matérielle de la correction terminée** : image de test de 179 octets poussée sur la microSD (`_id=31627`, `volume_name=<volume-microsd>`). Corbeille avec confirmation système puis restauration → `_id=31628`, **`volume_name=<volume-microsd>`**, chemin `/storage/<volume-microsd>/DCIM/MosaikTest/...`, message « Média restauré dans la galerie et retiré de la corbeille ». Ensuite coffre avec confirmation système, déverrouillage par l'auteur puis restauration → `_id=31629`, **`volume_name=<volume-microsd>`**, même dossier, message « Média restauré dans la galerie et retiré du coffre ». Retour à la galerie : image visible, aucun `FATAL EXCEPTION` ni erreur de décodage. Ligne MediaStore `31629`, fichier et dossier `DCIM/MosaikTest` supprimés : plus aucune trace de test. **La correction est donc validée sur le WP56.**

**Aucun commit, push ou publication GitHub. Aucune clé release générée.**

---

## Session 20 — refonte de l'interface galerie (en cours)

1. **Plainte de l'auteur** : « il y a du texte sur les images et quand on clique sur l'image elle n'apparait pas en grand ». Lecture du code : `GalleryScreen.kt` affiche trois `TextButton` (« Coffrer », « Corbeille », « Modifier ») en permanence sur chaque vignette, et aucun écran plein écran n'existe dans l'application. Ce n'est **pas** un régresseur de la correction du volume : la phase 2 était marquée « Non démarrée ».
2. **Choix validés** : le texte signalé est bien ces boutons ; l'auteur veut une vignette propre avec un menu « ⋮ » proposant les trois actions, une visionneuse V1 (clic photo → plein écran, balayage, zoom, commandes masquables) et la sélection multiple. Pour les vidéos, il a choisi « Ouvrir le lecteur système » plutôt que Media3.
3. **Actions de sélection choisies** : déplacer vers le coffre, mettre à la corbeille, partager, exporter une copie.
4. **Code écrit** : `MediaRepository.allItems()`, états `ViewerUiState` / `SelectionUiState` et actions correspondantes dans `GalleryViewModel` ; nouvelle `MediaViewer` (pager horizontal, zoom pincement, déplacement, retour, compteur, commandes masquables) ; `GalleryScreen` réécrit (clic, appui long, cases à cocher, menu « ⋮ », dialogues groupés, lanceurs SAF et partage) ; `MediaStoreDeleter.delete(List<Uri>)`, `PreparedBatchMove` et méthodes groupées dans `VaultRepository` / `TrashRepository` ; `CopyExporter` pour l'export SAF ; dépendance `androidx.compose.foundation` ajoutée au catalogue.
5. **Premier build réellement exécuté : échec de compilation**. `BUILD FAILED in 1h 3m 25s`, tâche `:app:compileDebugKotlin` : quatre erreurs `Unresolved reference 'selection'` dans `GalleryScreen.kt` (lignes 332, 335, 354, 357). Cause réelle : la valeur `selection` avait été déclarée à l'intérieur du `Column` puis utilisée dans les dialogues groupés situés après ce `Column`. Aucun APK issu de cette tentative.
6. **Correction appliquée** : `val selection = uiState.selection` déplacé au niveau du composable, avant le `Column` ; déclaration interne supprimée. Second build : `BUILD SUCCESSFUL in 6m 19s`, 44 tâches (16 exécutées, 28 à jour), **78 tests verts** (12 fichiers de rapports, 0 échec, 0 erreur, 0 ignoré), APK **128 683 760 octets**.
7. **Téléphone rebranché** : `adb devices -l` a montré `<appareil-de-test> device` ; `adb install -r` a renvoyé **Success**.
8. **Vignettes vérifiées sur le WP56** : le dump d'interface ne montre plus les textes « Coffrer », « Corbeille », « Modifier » sur les vignettes ; chaque vignette porte seulement un « ⋮ ». Tap sur « ⋮ » → menu avec exactement **Coffrer / Corbeille / Modifier** (boundings distincts, lignes 573–877).
9. **Visionneuse vérifiée sur le WP56** : tap sur une vignette → écran avec « ← Retour », compteur « 1 / 5804 » et le nom `IMG-20261124-WA0004.jpeg`. **Défaut réel observé** : la barre d'actions du bas (« Coffrer », « Corbeille », « Partager », « Modifier ») est rapportée avec des bounds de 19 px de haut à l'extrémité de l'écran (`[10,2441][276,2460]`), compatible avec un passage sous la barre de navigation. Cause probable : `DialogProperties(decorFitsSystemWindows = false)`. Première correction appliquée : retrait de `decorFitsSystemWindows` ; `assembleDebug` vert en 34 s, APK réinstallé, **même bounds de 19 px observés** : cette piste était fausse. Seconde correction : `Modifier.weight(1f, fill = false)` sur les boutons de la ligne du bas ; après réinstallation, les largeurs ont changé mais la hauteur est restée à **19 px**. Troisième correction : suppression du `Column` avec `Spacer(weight(1f))`, remplacé par un `Box` avec lignes ancrées `Alignment.TopCenter` et `Alignment.BottomCenter` ; après réinstallation, **les bounds sont restés identiques (19 px)**. Quatrième diagnostic : `dumpsys window windows` montre que la fenêtre du dialogue a pour frame `[0,112][1080,2399]` alors que le contenu Compose est mesuré jusqu'à `y=2460` — **61 px de trop**, soit exactement la hauteur réservée à la barre de navigation ; la barre d'actions est donc dessinée hors de la zone visible. Quatrième tentative : `Modifier.navigationBarsPadding()` ajouté au `Box` des commandes ; après réinstallation, **aucun changement** (les insets sont à 0 dans cette fenêtre). Cinquième correction retenue : `Modifier.fillMaxSize().padding(bottom = 32.dp)` sur le `Box` des commandes, compensant la hauteur de fenêtre trop grande. Après réinstallation : textes des quatre actions avec des bounds **normales** (`Coffrer [41,2391][154,2450]`, `Corbeille [216,2391][360,2450]`, `Partager [422,2391][561,2450]`, `Modifier [623,2391][757,2450]`) ; échantillonnage de la capture à `y=2410–2420` montrant des pixels blancs (226–255) à l'emplacement du texte : **la barre est réellement dessinée**. Le compteur est revenu à « 1 / 5804 » après suppression de la capture de test et de sa ligne MediaStore. 12. **Confirmation visuelle reçue** : « Oui, c'est bon » pour les quatre points (vignettes propres, menu ⋮, visionneuse plein écran avec barre basse, sélection multiple).
13. **Actions groupées — premier test sur le WP56** : image de test de 246 octets poussée dans `/sdcard/DCIM/MosaikTest/mosaik_batch_test.png`, indexée `_id=31635` ; appui long → « 1 sélectionné(s) ». **Partager validé** : le choisir système s'ouvre avec « Partager l'image » et des destinations, sans envoi automatique ; fermé sans envoi.
14. **Export — bug réel trouvé** : sélection du dossier via SAF (`Download/MosaikTestExport` créé pour le test, autorisation accordée), puis erreur affichée « Invalid URI: content://com.android.externalstorage.documents/tree/primary%3ADownload%2FMosaikTestExport ». Cause : `DocumentsContract.createDocument()` reçoit l'URI racine `tree` au lieu de l'URI `document` du dossier. Correction : `buildDocumentUriUsingTree(treeUri, getTreeDocumentId(treeUri))` puis `createDocument(resolver, parentUri, ...)`. Build et tests relancés : `BUILD SUCCESSFUL in 56s`, **78 tests verts**. Après réinstallation, nouvel export dans le même dossier SAF : fichier `20261125_192124_1_mosaik_batch_test.png` de 246 octets créé, message « 1 copie(s) exportée(s). Les originaux n'ont pas été modifiés. », **SHA-256 identique à la source** (`291441dbf805224dae48b8f1c640ba197eeb539955a8c9098f68c24fa6471ed3`). Aucune photo personnelle utilisée.

15. **Corbeille groupée validée sur le WP56** : appui long sur l'image de test → « 1 sélectionné(s) », tap « Corbeille » → dialogue applicatif « Déplacer 1 média(s) vers la corbeille ? » avec la phrase sur la copie vérifiée et l'unique confirmation système, puis **une seule** confirmation système « Autoriser Mosaïk à supprimer cette photo ? ». Après autorisation : fichier source retiré, message « 1 média(s) dans la corbeille. ». Restauration depuis la corbeille réussie : fichier réapparu dans `/sdcard/DCIM/MosaikTest/` avec préfixe horodaté, message « Média restauré dans la galerie et retiré de la corbeille. ».

16. **Coffre groupé validé sur le WP56** : même image de test sélectionnée, tap « Coffrer » → dialogue applicatif « Déplacer 1 média(s) vers le coffre ? », puis **une seule** confirmation système. Aucun prompt PIN lors de l'ajout ; le PIN/biométrie a en revanche été demandé à l'ouverture du coffre, et l'auteur l'a saisi lui-même. Copie chiffrée visible dans le coffre avec « Photo chiffrée », message « 1 média(s) dans le coffre chiffré. ». Restauration depuis le coffre réussie : « Média restauré dans la galerie et retiré du coffre. », fichier réapparu avec double préfixe horodaté.

17. **Nettoyage complet** : deux lignes MediaStore de test supprimées (`31637`, `31639`), fichiers `batch_test` retirés, dossiers `/sdcard/DCIM/MosaikTest` et `/sdcard/Download/MosaikTestExport` supprimés. Après redémarrage de l'application, le compteur est revenu à « 1 / 5804 », `TestStillVisible=False`, et aucun `FATAL EXCEPTION` ni « Invalid URI » dans le logcat. Aucune photo personnelle n'a été déplacée, supprimée ou modifiée.

18. **État de la session 20** : refonte galerie **terminée et validée** sur le WP56, avec confirmation visuelle de l'auteur pour les vignettes, le menu « ⋮ », la visionneuse et la sélection multiple, puis validation technique des quatre actions groupées. **Aucun commit, push ou publication GitHub. Aucune clé release générée.**

---

## Session 21 — favoris, recherche, albums et EXIF (en cours)

1. **Choix de l'auteur** : « la 2 » puis, parmi les quatre ajouts proposés, **tout progressivement** : favoris + recherche, albums par dossier, panneau EXIF. L'auteur a également coché les trois options individuelles, ce qui confirme le périmètre complet.
2. **Ordre retenu** : favoris + recherche d'abord, validation matérielle sur le WP56, puis albums par dossier, puis EXIF.
3. **Décisions validées** : favoris **privés dans l'index chiffré**, jamais écrits dans MediaStore ; recherche par **nom de fichier + date d'ajout + dossier**, sans réseau ni permission supplémentaire. Position GPS EXIF : décision à demander avant affichage (donnée sensible).
4. **Code écrit** : `GallerySearch.kt` (analyse locale, dates `JJ/MM/AAAA` ou `AAAA-MM-JJ`, dossier dès que le texte contient « / », jokers `%`/`_` neutralisés, résolveur de date STRICT) et ses 8 tests ; colonne `isLocalFavorite` dans `MediaItemEntity` et `MediaItem`, migration Room `2→3`, requêtes DAO filtrées, préservation des favoris lors de `replaceIndex()`, DAO `setLocalFavorite`, recherche dynamique dans `GalleryViewModel` (`flatMapLatest`), visionneuse et « Tout sélectionner » alignées sur le jeu filtré.
5. **Interface** : champ « Nom, date JJ/MM/AAAA ou dossier », puces « Tous » / « Favoris », bouton « Effacer », état vide « Aucun résultat pour cette recherche », « Ajouter/Retirer des favoris » dans le menu « ⋮ » de chaque vignette, étoile sur les vignettes favorites, étoile « ☆/★ » dans la barre haute de la visionneuse.
6. **Sauvegarde harmonisée** : la catégorie « Favoris » exporte désormais les favoris privés et les restaure dans l'index chiffré après réindexation ; l'écriture de `MediaStore.IS_FAVORITE` a été supprimée (aucune donnée de favori écrite dans le stockage partagé).
7. **Premier build** : échec d'un seul test, « 31/02/2026 » était accepté comme date et corrigé en 28 février par le résolveur SMART. Corrigé par `ResolverStyle.STRICT`.
8. **Build final** : `BUILD SUCCESSFUL in 4m 25s`, **86 tests, 0 échec, 0 erreur, 0 ignoré** (78 existants + 8 nouveaux). APK `128 814 932 octets`.
9. **Première installation** : l'auteur a rebranché le WP56 (`<appareil-de-test>`, `device`) ; `adb install -r` → **Success**. Aucun `FATAL EXCEPTION` au lancement : la migration Room 2→3 de la base chiffrée s'est appliquée sans erreur.
10. **Validation matérielle des favoris** : image de test isolée `mosaik_fav_test.png` (242 octets, 64×64) poussée dans `/sdcard/DCIM/MosaikTest/` et indexée `_id=31642`. Menu « ⋮ » → « Ajouter aux favoris » → étoile ★ visible sur la vignette. Puce « Favoris » → **1 seul média affiché** (l'image de test). Ouverture de la visionneuse depuis ce filtre → compteur « **1 / 1** » et étoile ★ dans la barre haute. Tap sur l'étoile → passage à ☆ ; retour + puce « Favoris » → état vide « Aucun résultat pour cette recherche ».
11. **Validation matérielle de la recherche** : « mosaik » → **2 résultats** (nom de fichier) ; « 25/11/2026 » → **3 résultats** dont l'image de test (date d'ajout) ; « DCIM/MosaikTest » → **1 résultat** (dossier). Les trois recherches ont été saisies dans le champ de l'application, sans réseau ni permission supplémentaire.
12. **Validation matérielle de la sélection filtrée** : avec le filtre « DCIM/MosaikTest » actif, appui long sur l'unique image → « 1 sélectionné(s) », puis « Tout sélectionner » → **toujours 1 sélectionné(s)** (et non 5 806). La visionneuse et « Tout sélectionner » suivent bien le jeu filtré.
13. **Nettoyage complet** : ligne MediaStore `31642` supprimée, fichier et dossier `/sdcard/DCIM/MosaikTest` retirés, application redémarrée. `mosaik_fav_test` n'apparaît plus dans MediaStore ni dans l'UI ; compteur revenu à « **1 / 5806** » (5805 autres médias + aucun résidu de test). Aucun `FATAL EXCEPTION`, aucune erreur URI. Aucune photo personnelle n'a été modifiée ou supprimée.
14. **Confirmation visuelle reçue** : « c bon ça me plait » pour la barre de recherche, les puces « Tous » / « Favoris » et l'étoile sur les vignettes et dans la visionneuse.
15. **État de l'étape** : favoris + recherche **terminés, validés techniquement et confirmés visuellement sur le WP56**. L'auteur a choisi un **écran Albums dédié** (pas une simple rangée dans la galerie) pour les albums par dossier. Panneau EXIF non démarré. Aucun commit, push ou publication GitHub.

---

## Session 22 — albums par dossier (écran dédié)

1. **Choix de l'auteur** : écran **Albums dédié**, accessible depuis le menu « ⋮ », plutôt qu'une rangée dans la galerie.
2. **Modèle** : un album est la paire `relativePath` + `volumeName` déjà présente dans l'index chiffré ; aucune lecture des colonnes `BUCKET_*`, aucune table supplémentaire, aucun réseau ni permission supplémentaire.
3. **Code écrit** : `Album.kt`, `AlbumLabels.kt` (libellés locaux : « Racine », « Stockage interne », volume microSD en majuscules) et `AlbumLabelsTest.kt` (**4 tests**). `MediaDao.albumRows()` regroupe par dossier/volume et prend une couverture réelle ; `MediaRepository.albums()` mappe vers le domaine. `GalleryViewModel` accepte désormais un dossier/volume initial et applique ces filtres à la pagination, à la visionneuse et à « Tout sélectionner » ; la recherche textuelle est neutralisée quand un album est ouvert.
4. **Interface** : écran `AlbumsScreen` en grille de cartes (vraie vignette de couverture, nom du dossier, nombre de médias, volume d'origine), route `albums` dans le menu, route `album?folder=...&volume=...` pour ouvrir la galerie filtrée. Un chip « Dossier : ... » apparaît dans la galerie, « Effacer » le retire, et l'état vide est adapté à un dossier sans média.
5. **Correction avant livraison** : le bouton de l'état vide a été renommé « Actualiser la liste » : il ne relance pas l'indexation MediaStore, il ne fait que relire l'index existant. Aucun comportement réseau ajouté.
6. **Builds** : premier `BUILD SUCCESSFUL in 6m 28s`, puis `BUILD SUCCESSFUL in 2m 45s` après correction du libellé. **90 tests, 0 échec, 0 erreur, 0 ignoré** (86 existants + 4 tests de libellés). APK initial **128 814 932 octets**. Un build vert suivant la correction du bouton « Effacer » a ensuite été installé sur le WP56.
7. **Validation matérielle sur le WP56** : après rebranchement du téléphone, `adb install -r` a renvoyé **Success**. Le menu « ⋮ » contient bien l'entrée « Albums », la liste affiche de **vrais dossiers**, et l'ouverture de `DCIM/Snapchat/` montre le chip « Dossier : DCIM/Snapchat/ » avec **6 médias**. Aucun `FATAL EXCEPTION` dans le logcat.
8. **Bug corrigé** : avec un long nom de dossier, le bouton « Effacer » était hors écran. Il a été placé sur sa propre ligne et le chip est supprimé après effacement. Nouvelle vérification sur le WP56 : bouton visible, chip retiré, `fatal_count=0`.
9. **État de l'étape** : albums **codés, installés et validés techniquement sur le WP56**. Le 2026-11-26, l'auteur a confirmé visuellement le bouton **« Menu »** qui donne accès à la rubrique **« Albums »** ; la grille de dossiers, le chip « Dossier : ... » et le bouton « Effacer » restent validés techniquement. Aucun commit, push ou publication GitHub.

---

## Session 23 — panneau EXIF et position GPS locale

1. **Décision validée par l'auteur** : ajouter `ACCESS_MEDIA_LOCATION`, mais **demander cette autorisation uniquement à l'ouverture du panneau EXIF**. Aucune position en direct, aucun réseau, aucune carte, aucun envoi de données. Le reste du panneau reste accessible sans cette permission.
2. **Code écrit** : `ExifReader.kt` (lecture locale via `ContentResolver`), `ExifDetails.kt`, `ExifFormatter.kt`, `ExifFormatterTest.kt`, `ExifCoordinates.kt` (fractions GPS N/S/E/O vers décimales signées, `Locale.FRANCE`, 6 décimales), `ExifCoordinatesTest.kt`, `ExifDialog.kt` et son entrée « Informations EXIF » dans le menu « ⋮ » des vignettes. Quand AndroidX ExifInterface ne renvoie pas les dimensions, `ExifDialog` affiche « Dimensions fichier » depuis `MediaItem.width`/`height`, déjà présents dans l'index local. Les zones sensibles sont lues localement, sans carte ni service réseau.
3. **Lecture GPS brute** : `RawExifGpsReader.kt` analyse directement les balises TIFF/GPS du JPEG (`GPSInfoIFDPointer`, références N/S/E/O et rationnels) avec ses tests JVM et une image synthétique de 963 octets dans `app/src/test/resources/exif_gps_test.jpg`. `ExifReader` l'utilise en priorité, avec repli sur `ExifInterface.getLatLong()` puis sur les attributs GPS bruts.
4. **Cause réellement diagnostiquée** : sans `ACCESS_MEDIA_LOCATION`, Android remplace les références GPS `N`/`E` par des zéros dans le flux MediaStore, alors que les rationnels restent présents. Le premier panneau affichait donc `0,000000° ; 0,000000°` sans crash. La lecture directe des octets du fichier a permis d'isoler ce masquage avant d'ajouter la permission.
5. **Dépendance et corrections d'API** : `androidx.exifinterface:exifinterface:1.3.7` ajoutée au catalogue Gradle ; import remplacé par `androidx.exifinterface.media.ExifInterface` ; `TAG_ISO` remplacé par `TAG_ISO_SPEED_RATINGS`. Les journaux temporaires `MosaikExif` et `MosaikRawGps` ont été retirés après diagnostic.
6. **Permission intégrée** : `android.permission.ACCESS_MEDIA_LOCATION` déclarée dans le manifeste ; `GalleryScreen.kt` stocke le média en attente, lance `RequestPermission()` seulement quand on tape « Informations EXIF », puis ouvre le panneau. Si l'utilisateur refuse, un message local précise que la position GPS est absente. Aucune autre fonction n'utilise cette permission.
7. **Builds** : premier `BUILD SUCCESSFUL in 4m 43s` avec **99 tests, 0 échec, 0 erreur, 0 ignoré** (90 existants + 9 tests EXIF/GPS), APK **128 784 767 octets**. Après ajout du repli « Dimensions fichier », build final `BUILD SUCCESSFUL in 1m 46s`, **99 tests, 0 échec, 0 erreur, 0 ignoré**, APK `<chemin-du-projet>\app\build\outputs\apk\debug\app-debug.apk` de **128 922 410 octets**. `adb install -r` a renvoyé **Success** à chaque installation. Deux avertissements de dépréciation restent non bloquants (`getLatLong(FloatArray)` et `TAG_ISO_SPEED_RATINGS`).
8. **Validation matérielle sur le WP56** : ouverture de `DCIM/MosaikExifTest/mosaik_exif_test.jpg` (_id `31678` puis `31679` après le second indexage) via le champ de recherche puis le menu « ⋮ » → « Informations EXIF ». Le panneau final affiche « Appareil : MosaikTest EXIF Phone », « Date EXIF : 2026:11:26 12:34:56 », **« Dimensions fichier : 64 × 64 »**, « Fichier : mosaik_exif_test.jpg », « Dossier : DCIM/MosaikExifTest/ », **« Position GPS : <latitude> ; <longitude> »** et « Lecture locale, sans carte ni réseau. ». `fatal=0`. Le repli de dimensions a été vérifié après avoir observé l'absence de « Dimensions EXIF » avec AndroidX ExifInterface.
9. **Précision sur la permission sur le WP56** : `ACCESS_MEDIA_LOCATION` a été accordée pour le test technique (`granted=true`). Android 15 l'accorde automatiquement avec le groupe de permissions « Stockage » déjà autorisé : aucun dialogue distinct n'a donc été observé sur cet appareil. Le code ne demande toujours cette permission qu'à l'ouverture EXIF ; le comportement de dialogue n'est pas affirmé sur un appareil où le groupe ne serait pas déjà accordé.
10. **Nettoyage** : deux indexages de test successifs ont créé les lignes MediaStore `31678` puis `31679` ; les deux ont été supprimées, ainsi que le fichier `/sdcard/DCIM/MosaikExifTest/mosaik_exif_test.jpg` et le dossier `MosaikExifTest`. Vérification finale après le second passage : `deleted_row=31679`, `test_row_present=False`, `file_exists=False`. Aucune photo personnelle n'a été modifiée ou supprimée.
11. **État de l'étape** : panneau EXIF **codé, installé, validé techniquement et confirmé visuellement sur le WP56** (données EXIF affichées sur une vraie image le 2026-11-26 : « c bon pour les données exifs »). La ligne GPS a été validée techniquement sur l'image synthétique à `<latitude> ; <longitude>` ; elle n'apparaît pas sur les photos personnelles du WP56, qui ne contiennent pas de coordonnées, ce qui est le comportement attendu. Aucune version release n'a été préparée ; aucun commit, push ni publication GitHub.

---

## Session 27 — robustesse des erreurs de stockage sur les opérations présentes

1. **Ordre choisi** : l'auteur a dit « on continue je te laisse decider de l'ordre ». J'ai écarté ce qui reste bloqué par le matériel (USB OTG, deuxième téléphone, PIN du coffre) et pris le chantier le plus vérifiable : rendre les erreurs de stockage explicites sur la corbeille et le coffre, sans nouvelle décision produit.
2. **Inventaire système fait sur le WP56** : `dumpsys media.player` liste le type image `image/vnd.android.heic` et les types vidéo AVC/HEVC/VP8/VP9/AV1/MPEG2/3GPP/MP4V ; `dumpsys media.extractor` liste MP4/MOV/3GP/QTL, MKV/WEBM/MKA et MPEG-TS, **mais aucun extracteur AVI et aucun type `image/avif`**. Cet inventaire concerne les composants Android présents sur l'appareil ; **aucun décodage réel d'un fichier HEIC/AVIF/RAW/MKV/AVI/MOV par Mosaïk n'a été effectué** et aucune prise en charge fonctionnelle n'est annoncée. Documenté dans `DECISIONS_TECHNIQUES.md` et `ETAT_ACTUEL.md`.
3. **Règle pure** : `StorageSpacePolicy.kt` réserve **64 MiO** dans le stockage privé. Une copie n'est autorisée que si les octets nécessaires restent disponibles après cette réserve ; les valeurs invalides sont refusées. Le message français indique le besoin arrondi au MiO supérieur et invite à libérer de la place. Aucun réseau, aucune permission supplémentaire.
4. **Lecture réelle** : `InternalStorageSpaceGuard.kt` interroge `StatFs(filesDir.path).availableBytes`. Le garde-fou est appelé dans `TrashStore.prepare()` avant la copie de la corbeille, et dans `VaultStore.prepare()` avant le chiffrement du coffre. Pour le coffre, la réservation compte la copie chiffrée, l'aperçu en cache et `ENCRYPTION_OVERHEAD_BYTES` (IV 12 + tag GCM 16).
5. **Propagation des messages** : les exceptions déjà capturées par `TrashRepository` et `VaultRepository` remontent via `Result.failure` jusqu'à `GalleryViewModel`, qui affiche `throwable.message` dans l'état d'erreur existant. Aucun nouveau dialogue n'a été ajouté ; le comportement en espace insuffisant est couvert par les tests JVM de la règle, pas par un remplissage artificiel du téléphone.
6. **Tests ajoutés** : `StorageSpacePolicyTest.kt` avec **6 tests** (copie autorisée avec réserve, réserve non consommée, limite exacte, stockage trop petit, valeurs invalides, message arrondi). Total après build : **105 tests, 0 échec, 0 erreur, 0 ignoré**.
7. **Build et installation** : `.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon` → **BUILD SUCCESSFUL in 4m 35s** ; APK `<chemin-du-projet>\app\build\outputs\apk\debug\app-debug.apk` de **128 922 588 octets** ; `adb install -r` → **Success** sur `<appareil-de-test>`.
8. **Validation matérielle du chemin corbeille** : image de test `mosaik_space_test.jpg` poussée dans `DCIM/MosaikSpaceTest` (_id `31695`, puis `31696` après remise en place). Recherche par dossier `DCIM/MosaikSpaceTest` (les `_` sont neutralisés par la recherche), appui long sur la vignette, `1 sélectionné(s)`, `Coffrer` / `Corbeille` / `Partager` / `Exporter`, dialogue applicatif « Déplacer 1 média(s) vers la corbeille ? », bouton « Déplacer », confirmation système « Autoriser Mosaïk à supprimer cette photo ? ». Message obtenu : **« 1 média(s) dans la corbeille. »**. Écran Corbeille : `mosaik_space_test.jpg`, `Photo • 963 o`, `Retiré le 27/11/2026 14:41`, `Restaurer` / `Supprimer`. Tap sur « Restaurer » → **« Média restauré dans la galerie et retiré de la corbeille. »** puis « La corbeille est vide. ». `fatal_count=0`.
9. **Incident de test isolé** : un premier essai avait accepté la confirmation système alors que l'application avait été arrêtée ; la copie est restée orpheline dans `files/trash` et l'index n'a pas été consolidé. Le fichier de test a été repoussé, l'orphelin supprimé et le script corrigé pour refuser un dialogue système résiduel au démarrage et cibler exactement le bouton « Autoriser ». Le parcours final ci-dessus a été rejoué du début avec l'APK session 27.
10. **Nettoyage** : la restauration a créé `_id=31697` avec le nom préfixé `mosaik_1795786905100_mosaik_space_test.jpg`. La ligne MediaStore et le dossier `DCIM/MosaikSpaceTest` ont été supprimés ; plus aucune occurrence de `mosaik_space_test` dans MediaStore, `files/trash` ne contient que l'index chiffré vide de 52 octets. Aucune photo personnelle n'a été modifiée ou supprimée.
11. **État de l'étape** : garde-fou d'espace **codé, testé en JVM, installé et validé sur le chemin corbeille du WP56**. Le même garde-fou est présent dans le chemin coffre mais sa validation d'interface reste à faire avec l'auteur, car l'ouverture du coffre demande son PIN/biométrie. Aucun commit, push, publication GitHub ni version release.

---

## Session 28 — messages explicites pour les accès SAF expirés ou refusés

1. **Ordre conservé** : suite de la session 27 sans nouvelle décision produit. J'ai traité l'URI SAF devenue invalide sur les opérations déjà présentes : export d'une copie, création de la sauvegarde locale et lecture du fichier de sauvegarde pour la restauration. Aucune nouvelle permission, aucun réseau, aucun changement d'écran.
2. **Règle pure** : `domain/saf/SafAccessPolicy.kt` traduit uniquement les refus d'accès à un document choisi via Android (`SecurityException`, `IllegalArgumentException` avec marqueurs d'URI, messages « Permission denied », « EACCES », « Dossier de destination inaccessible », « Dossier de sauvegarde inaccessible », « Sauvegarde illisible »). Les erreurs d'espace, de mot de passe ou de média illisible gardent leur message d'origine et leur cause.
3. **Messages retenus** : « Accès au dossier d’export expiré ou refusé. Choisis de nouveau le dossier via Android, puis réessaie. » ; « Accès au dossier de sauvegarde expiré ou refusé. Choisis de nouveau le dossier via Android, puis réessaie. » ; « Accès au fichier de sauvegarde expiré ou refusé. Choisis de nouveau le fichier via Android, puis réessaie. »
4. **Applications** : `CopyExporter.kt` entoure la création du document et l'ouverture du flux de destination ; `BackupViewModel.kt` entoure l'ouverture du flux de sauvegarde, l'écriture de l'archive, l'ouverture du flux de lecture et la restauration. La source de l'export n'est pas une URI SAF : ses erreurs restent inchangées.
5. **Tests ajoutés** : `SafAccessPolicyTest.kt` avec **6 tests JVM** (permission refusée, dossier inaccessible, URI invalide, flux refusé, erreur hors SAF conservée, cause conservée). Total après build : **111 tests, 0 échec, 0 erreur, 0 ignoré**.
6. **Build et installation** : `.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon` → **BUILD SUCCESSFUL in 1m 45s** ; APK de **128 923 044 octets** ; `adb install -r` → **Success** sur `<appareil-de-test>`.
7. **Export SAF revérifié sur le WP56** : dossier `Download/MosaikSafExport` choisi via « Fichiers sur WP56 » puis « AUTORISER », image `mosaik_saf_test.jpg` exportée. Message **« 1 copie(s) exportée(s). Les originaux n'ont pas été modifiés. »**, SHA-256 source/copie identique (`59afdc52…c3218fe4`), `fatal_count=0`.
8. **Sauvegarde et restauration revérifiées** : sélection « Réglages » seule, mot de passe `<mot-de-passe-fictif>`, fichier `Download/MosaikSafBackup/mosaik-sauvegarde.bin` de **499 octets**. Message **« Sauvegarde terminée : 2 fichier(s) protégé(s) par le mot de passe. »**, puis restauration du fichier choisi via Android : **« Restauration terminée : 0 média(s) restauré(s), 0 média(s) du coffre, 0 média(s) de la corbeille, 0 sauvegarde(s) de visages. »**. `fatal_count_apres_sauvegarde=0` et `fatal_count_apres_restauration=0`.
9. **Limites honnêtes** : aucune URI SAF réellement expirée n'a été déclenchée sur le téléphone ; les trois messages sont couverts par les tests JVM et par le parcours normal sans régression. Les scripts ont été corrigés après deux perturbations sans rapport avec l'application (sélecteur resté ouvert, saisie parasite dans la recherche).
10. **Nettoyage** : ligne MediaStore et dossier `DCIM/MosaikSafTest`, dossier `Download/MosaikSafExport` et dossier `Download/MosaikSafBackup` supprimés ; aucune photo personnelle touchée, aucun fichier de test laissé sur le téléphone. Aucun commit, push, publication GitHub ni version release.

---

## Session 29 — analyse des photos non testées et logo de l'application

1. **Demande de l'auteur** : simplifier la section visages — remplacer la multitude de boutons de test par une analyse automatique des photos pas encore testées — et créer le logo de l'application. Aucune autre fonction n'a été ouverte.
2. **Décisions retenues** : un seul bouton « Analyser les photos non testées » et un réglage « Analyse automatique » **désactivé par défaut**. L'option déclenche l'analyse à l'ouverture de « Personnes », pas au lancement de l'application. Tout reste local : aucun réseau, aucune permission ni notification supplémentaire. L'entrée « Visages » est retirée du menu, mais le code du prototype est conservé.
3. **`FaceIndexer.kt` réécrit** : une seule photo décodée à la fois, `limit: Int?` (toutes les photos en attente), progression `onProgress(scanned, total)`, arrêt propre `isCancelled()` entre deux photos et conservation des résultats partiels. `FaceIndexResult.scannedUris` contient aussi les photos sans visage, pour ne pas les re-tester.
4. **`SecureFaceStore.kt` étendu sans casser le format** : les URI déjà traitées sont enregistrées dans un fichier chiffré distinct `face_scanned.enc` ; `face_data.enc` reste inchangé, donc les **26 visages / 16 personnes** déjà présents sur le WP56 restent lisibles. La suppression totale efface les deux fichiers. Les URI des embeddings existants sont comptées comme déjà testées au chargement, afin de ne pas recréer une personne supprimée.
5. **Interface et logique** : `PeopleViewModel.kt` et `PeopleScreen.kt` affichent le bouton unique, « Arrêter » pendant l'analyse, le compteur « Photos vérifiées : X / Y » et l'état du réglage ; `SettingsDataStore.kt`, `SettingsViewModel.kt` et `SettingsScreen.kt` ajoutent l'interrupteur « Analyse automatique », exporté et restauré avec les réglages.
6. **Navigation** : entrée « Visages » et route `faces` retirées de `MosaikNavHost.kt`. `FacePrototypeScreen.kt` et `FacePrototypeViewModel.kt` restent dans le projet mais ne sont plus câblés : le prototype est conservé comme demandé, sans accès depuis l'interface.
7. **Logo** : la génération d'image a échoué côté fournisseur (`Invalid credential`) ; aucun fichier raster n'a été produit. Un logo vectoriel Android a été créé à la place : fond vert profond `#3F5E5B`, mosaïque de tuiles arrondues menthe/sable/crème, icône adaptive pour Android 8+ et secours pour les versions antérieures. Le manifeste utilise `android:icon="@mipmap/ic_launcher"` et `android:roundIcon="@mipmap/ic_launcher_round"`. `aapt2 dump badging` confirme `application-icon...:'res/mipmap-anydpi-v26/ic_launcher.xml'` dans l'APK.
8. **Build** : `.\gradlew assembleDebug testDebugUnitTest --no-daemon` → **BUILD SUCCESSFUL in 4m 32s**, **111 tests, 0 échec, 0 erreur, 0 ignoré** (19 suites). Aucun nouveau test JVM n'a été ajouté : le total reste celui de la session 28. APK `<chemin-du-projet>\app\build\outputs\apk\debug\app-debug.apk` de **129 502 442 octets**.
9. **Installation sur le WP56** : le téléphone a été rebranché (`<appareil-de-test>`, `device`) après la présentation du bilan. La version installée datait encore du 27 novembre (session 28) : `adb install -r <chemin-du-projet>\app\build\outputs\apk\debug\app-debug.apk` → **Success**, puis redémarrage de l'activité.
10. **Validation technique sur le WP56** : menu « ⋮ » (`Galerie | Albums | Corbeille | Sauvegarde locale | Migration locale | Réglages`) **sans entrée « Visages »** (`VisagesPresent=False`) ; écran « Personnes » avec le message « Analyse automatique désactivée… » et le bouton **« Analyser les photos non testées »**, les cartes existantes toujours affichées ; écran Réglages avec la rubrique « Visages », l'interrupteur « Analyse automatique » **désactivé** (`checked=false`) ; `fatal_count=0` après vidage du logcat et relance. La progression et l'arrêt n'ont pas été déclenchés : cela lancerait l'analyse des photos encore non testées.
11. **Confirmation de l'auteur** : « c bon » après la présentation du bilan de la session 29. Cette confirmation porte sur le travail présenté ; la validation technique d'interface ci-dessus a été effectuée après l'installation. Le rendu de l'icône dans le lanceur n'a pas fait l'objet d'une vérification visuelle distincte au-delà du contrôle `aapt2` de l'APK.
12. **État de l'étape** : analyse simplifiée et logo **codés, compilés, installés et validés techniquement sur le WP56**. Aucun commit, push, publication GitHub ni version release ; les fichiers de la session 29 ne sont pas encore ajoutés à l'index Git.

---

## Session 30 — publication GitHub, faux positifs faciaux, recadrage et grand nombre de visages

1. **Publication initiale** : l'auteur a choisi « Oui, public (recommandé) ». Dépôt `Noalmdt/Mosaik` créé, **signalement privé de vulnérabilité activé**, `LICENSE`, `NOTICE`, `.gitignore` et `THIRD_PARTY_LICENSES.md` vérifiés sans secret ni média personnel. Push initial sur `main` : commit **`7cca49c`**, `remote_head=7cca49c`, arbre propre à ce moment. `gh` absent : création et signalement effectués via l'API avec identifiants en cache, **jamais affichés**. Identité Git locale : `Noa (Noalmdt) <250013999+Noalmdt@users.noreply.github.com>`.
2. **Plainte de l'auteur** : faux positifs dans la reconnaissance faciale, portraits non recadrés sur un visage, puis « ah et aussi l'app a planté quand je suis arrivé après 999 visages ». L'auteur a choisi « Corriger et rebuild (recommandé) », puis demandé de continuer le cahier des charges.
3. **Diagnostic des faux positifs** : des boîtes BlazeFace sans points faciaux confirmés étaient comptées comme des visages. `FaceDetector.kt` écarte désormais toute boîte sans landmarks, avec validation géométrique (`FaceRect`, `FaceGeometry` : taille minimale, rapport hauteur/largeur, débordement du cadre, distance inter-oculaire minimale). `FaceBoxDetector.kt` filtre aussi les boîtes invraisemblables.
4. **Seuils retenus** : BlazeFace `DETECTION_THRESHOLD = 0,45f`, `SUPPRESSION_THRESHOLD = 0,3f`, Landmarker `0,4f`. Un seuil BlazeFace à `0,6` aurait supprimé des visages de groupe réellement observés à `0,44` sur le WP56 ; le filtrage repose donc sur les points et la géométrie, pas sur un seuil élevé. `FaceAligner` utilise la même distance inter-oculaire minimale que la validation.
5. **Recadrage livré** : `FaceEmbedding` accepte une boîte normalisée `FaceRect` ; `FaceIndexer` l'enregistre ; `SecureFaceStore` la sérialise dans un champ `box` **optionnel** de `face_data.enc` (format version 1 inchangé). `PeopleViewModel` transmet la boîte aux vignettes et `FaceCropTransformation` (transformation Coil) recadre les portraits avec 15 % de marge, sans stocker d'image supplémentaire. Les **26 visages / 16 personnes** historiques restent lisibles : sans champ `box`, `FaceRect.FULL` affiche la photo entière. Sept tests JVM nouveaux dans `FaceGeometryTest.kt`.
6. **Plantage après 999 visages** : `SecureFaceStore.decrypt()` / `encrypt()` faisaient un seul appel `doFinal` avec un payload entier transmis au service système AndroidKeyStore. Le chiffrement et le déchiffrement se font maintenant par blocs de **64 KiB** avec `update()` puis `doFinal()`, en conservant le format de fichier (IV 12 octets + données + tag GCM 128 bits) et la clé Keystore inchangés.
7. **Interface** : l'écran « Personnes » affiche « Personnes enregistrées : X — visages enregistrés : Y », afin de lever l'ambiguïté du signalement de l'auteur sur « 999 visages ». L'analyse reste désactivée par défaut et déclenchée à l'ouverture de « Personnes » seulement si le réglage est actif, comme en session 29.
8. **Correction d'API réelle** : la première compilation a échoué car `Transformation.transform` de Coil 2.6.0 attend `coil.size.Size`, pas `androidx.compose.ui.geometry.Size`. La signature a été vérifiée dans `coil-base-2.6.0.aar` avec `javap`, puis l'import corrigé.
9. **Builds et tests** : premier build vert après correction de l'import (`BUILD SUCCESSFUL in 7m 12s`), puis jeu de seuils définitif recompilé : **`BUILD SUCCESSFUL in 2m 30s`**, **118 tests, 0 échec, 0 erreur, 0 ignoré** (contre 111 en session 29). APK debug `<chemin-du-projet>\app\build\outputs\apk\debug\app-debug.apk` de **128 848 857 octets**, modifié le 2026-11-29T18:24:38+01:00. Vérification de l'archive ZIP : **510 entrées**, modèles `assets/models/blaze_face_full_range.tflite` (1 083 786 octets), `face_landmarker.task` (3 758 596) et `mobile_facenet.tflite` (3 988 392), icône lanceur présente.
10. **Limites de validation** : `adb devices` renvoie « List of devices attached » sans entrée. L'APK n'a donc **pas été installé** sur le WP56 ; faux positifs, recadrage visuel, arrêt après 999 visages et `fatal_count=0` restent à vérifier sur l'appareil quand il sera reconnecté. Aucune mesure CPU/batterie n'a été revendiquée pour cette version.
11. **État Git (fin de session 30)** : `git status --short` donnait ` M=16` (8 fichiers de code + 8 documents), `??=3` ; les fichiers de la session 30 n'étaient **ni commités ni poussés**. Voir session 31 pour l'état courant (` M=18`, `??=13`). Aucune clé release générée, aucune version signée produite. **Aucun nouveau commit, push ou publication sans accord explicite de l'auteur.**
12. **État de l'étape** : corrections **codées, compilées et documentées** ; l'auteur a ensuite choisi la phase 6 IA locale (session 31), et l'installation sur le WP56 reste à faire dès qu'un appareil sera disponible.

---

## Session 31 — phase 6, IA locale V1 (qualité, doublons, tags)

1. **Choix de l'auteur** : après la correction faciale, l'auteur a choisi de continuer le cahier des charges avec la **phase 6 — IA locale**. Les trois arbitrages validés sont : périmètre « Qualité + doublons + tags simples », déclenchement « À la demande + limite par passage » et écran « Analyse » dédié accessible depuis le menu. Aucun modèle externe, aucun réseau, aucune permission supplémentaire.
2. **Domaine pur et tests JVM** : `ImageQuality.kt` (variance du Laplacian pour le flou, luminance moyenne, écart-type pour le contraste, centre de gravité des contours pour un cadrage approximatif), `ContentFingerprint.kt` (SHA-256, dHash 64 bits, distance de Hamming, regroupement par union transitive), `AutoTags.kt` (tags déduits du type de média, du dossier générique, du favori, des avertissements de qualité et des doublons ; fréquences triées). **17 nouveaux tests JVM** dans `domain/ai/` (6 + 7 + 4). Les seuils sont `BLUR_THRESHOLD = 60`, `DARK_MEAN_THRESHOLD = 45`, `BRIGHT_MEAN_THRESHOLD = 215`, `LOW_CONTRAST_THRESHOLD = 18`, `OFF_CENTER_THRESHOLD = 0,18` et `DEFAULT_MAX_HAMMING_DISTANCE = 8`.
3. **Stockage** : `SecureAnalysisStore.kt` écrit `analysis_data.enc` dans `filesDir`, en AES-256-GCM par blocs de 64 KiB avec la clé Keystore dédiée `mosaik_analysis_data_key`, format version 1. API `exists`, `load`, `save`, `clear`, `exportJson`, `importJson`. Le fichier est **séparé** de `face_data.enc` et `face_scanned.enc` : les 26 visages / 16 personnes historiques ne sont pas touchés ; supprimer les données IA n'efface aucun média. Aucune catégorie de sauvegarde/migration n'est ajoutée pour ce fichier dans cette version.
4. **Indexeur local** : `LocalAnalysisIndexer.kt` décode une miniature de 64 × 64 pixels par rééchantillonnage au plus proche voisin, calcule les heuristiques et le dHash, et hache le fichier par flux SHA-256 par blocs de 64 KiB. Les vidéos ne sont pas décodées en V1 : elles reçoivent seulement le tag « Vidéo ». Un média illisible est compté comme traité sans résultat de qualité ; l'arrêt est vérifié entre deux médias pour conserver les résultats partiels.
5. **Écran et ViewModel** : `AnalysisViewModel` charge l'état, écarte les médias déjà vus, limite le passage à 25 / 50 / 100, fusionne les résultats même en cas d'arrêt, enregistre les choix « Garder » et « Ignorer le groupe » ; `AnalysisScreen` affiche « Qualité à revoir », « Doublons et images similaires », « Tags automatiques » et un dialogue de confirmation avant suppression des données IA. Le bouton « Analyser maintenant » est le seul déclencheur : aucun lancement au démarrage de l'application, aucune suppression automatique.
6. **Intégration** : `AppContainer` expose `analysisViewModelFactory` ; `MosaikNavHost` ajoute la route `analysis`, le titre « Analyse locale » et l'entrée de menu correspondante. Aucune nouvelle dépendance Gradle : Coil, JUnit et les API Android déjà présentes suffisent.
7. **Erreurs réelles corrigées** : le test de dHash utilisait un damier parfaitement aliasé, remplacé par un motif de bandes pour rester discriminant ; `SecureAnalysisStore.decode()` appelait `JSONArray.getJSONObject` sur une valeur nullable, remplacé par `array?.getJSONObject(index) ?: continue`. Après une première revue, le sélecteur de limite utilisait `enabled = limit == state.maxPerPass`, ce qui interdisait de changer la valeur : il est remplacé par un `FilterChip` (`selected` + `enabled = !state.isRunning`), les écritures du ViewModel passent en `Dispatchers.IO` et « Effacer les données » est désactivé pendant une analyse. Recompilation complète après ces corrections.
8. **Builds et tests** : `.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon` → premier build vert en `3m 29s`, puis **build final après correction du sélecteur `BUILD SUCCESSFUL in 5m 41s`**, **135 tests, 0 échec, 0 erreur, 0 ignoré** (contre 118 en session 30). APK `app\build\outputs\apk\debug\app-debug.apk` de **128 987 852 octets**, modifié le 2026-11-30T09:44:21+01:00 ; archive ZIP de **511 entrées** avec les trois modèles faciaux (1 083 786 / 3 758 596 / 3 988 392 octets), l'icône lanceur et les chaînes « FilterChip », « Analyser maintenant » et « Analyse locale » présentes dans les DEX. Avertissement SDK XML v4 non bloquant.
9. **Limites de validation** : `adb devices` renvoie une liste vide. L'APK n'a **pas été installé** sur le WP56 ; l'ouverture de l'écran, la limite par passage, l'arrêt, les suggestions qualité, les groupes de doublons, les tags et `fatal_count=0` restent à vérifier sur l'appareil. Aucune mesure CPU/RAM/batterie ni trafic réseau n'a été mesuré sur l'appareil.
10. **État Git** : après mise à jour des documents, `git status --short --untracked-files=all` donne ` M=18` (10 fichiers de code + 8 documents) et `??=13` (nouveaux fichiers de code), soit **31 fichiers**, tous locaux. Le distant reste au commit `7cca49c`. **Aucun commit, push, publication ni clé release sans nouvel accord explicite de l'auteur.**
11. **État de l'étape** : phase 6 V1 **codée, compilée et documentée**. La prochaine action concrète est de brancher le WP56, d'installer l'APK et de valider l'écran « Analyse locale » ; la phase 8 (accessibilité, optimisation, clé release) reste à planifier.

---

## Session 32 — phase 8 sans appareil : accessibilité, vignettes bornées et tests JVM

1. **Contexte** : l'auteur a indiqué ne pas avoir le téléphone pour l'instant et a demandé d'avancer sur le projet. Aucun nouveau choix fonctionnel n'était nécessaire : la session se limite à la partie réalisable sans matériel de la phase 8. Aucune clé release, aucun commit, push ou publication.
2. **Audit préalable** : revue des écrans Compose, des zones tactiles, des chargements Coil et de la couverture JVM. Constat : menu « ⋮ » et favori « ★/☆ » sans nom lisible, interrupteur/checkbox/curseur non associés à leur libellé, `TextButton`/`FilterChip` compressés sous 48 dp, vignettes décodées en pleine résolution avant `ContentScale.Crop`, et trois familles de fonctions pures non couvertes.
3. **Accessibilité** : nouvel utilitaire `Modifier.minimumTouchTarget()` (`ui/Accessibility.kt`) appliqué aux contrôles concernés. Sémantique ajoutée sur le menu d'actions des vignettes, le favori de la visionneuse (nom + état actif/inactif), l'interrupteur « Analyse automatique », les lignes de catégories Sauvegarde/Migration (rôle `Checkbox`, libellé et état coché/non coché, cible unique) et le curseur de l'éditeur (libellé + valeur). Les puces de filtres et les boutons d'action principaux passent aussi à 48 dp.
4. **Optimisation RAM** : nouveau composable `ThumbnailImage` (`ui/ThumbnailImage.kt`) qui construit un `ImageRequest` Coil avec `.size(...)` converti depuis `Dp` selon la densité. Il remplace les `AsyncImage` des grilles et listes : Galerie, Albums, Analyse locale, Personnes (avec `FaceCropTransformation` à 96 px), Coffre et Corbeille. Le lecteur plein écran reste sans redimensionnement, volontairement ; le prototype hors interface n'est pas modifié.
5. **Robustesse** : `AnalysisViewModel` marque `stopRequested` `@Volatile` et déplace le chargement initial dans `Dispatchers.IO`, pour éviter une lecture de l'état d'arrêt périmée entre threads et un accès disque sur le thread UI.
6. **Tests JVM** : `MigrationIdentityTest` (empreinte SHA-256 complète, format hexadécimal et forme courte), `MigrationTransportTest` (SHA-256 sur 200 000 octets, donc plusieurs blocs de 64 KiB, et fichier vide) et quatre cas ajoutés à `MediaVolumesTest`. Pour rendre ce dernier testable sans Android, `MediaVolumes` expose `collectionUris(isVideo, volumeName, sdkInt)` ; `restoreCollections` conserve exactement son comportement et convertit seulement les chaînes en `Uri`.
7. **Build et chiffres réels** : `.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon` → **BUILD SUCCESSFUL in 7m 10s**, **144 tests, 0 échec, 0 erreur, 0 ignoré** sur 25 suites (contre 135 en session 31). APK `app\build\outputs\apk\debug\app-debug.apk` de **128 959 495 octets**, modifié le 2026-11-30T10:18:58+01:00, archive ZIP de **511 entrées** ; modèles `assets/models/blaze_face_full_range.tflite` (1 083 786), `face_landmarker.task` (3 758 596) et `mobile_facenet.tflite` (3 988 392) présents. Avertissement SDK XML v4 non bloquant.
8. **Limites de validation** : `adb devices` renvoie toujours une liste vide. L'APK n'a **pas été installé** ; les libellés TalkBack, la hauteur réelle des cibles, le bénéfice RAM/CPU et `fatal_count=0` restent à vérifier sur le WP56. Aucune mesure n'est revendiquée sans appareil.
9. **État Git** : `git status --short --untracked-files=all` donne ` M=29` et `??=17`, soit **46 fichiers**, tous locaux ; le distant reste au commit `7cca49c`. **Aucun commit, push, publication ni clé release sans nouvel accord explicite de l'auteur.**
10. **État de l'étape** : phase 8 **avancée mais partielle** : accessibilité et décodage bornés codés et compilés, tests au vert ; validation matérielle, mesures de performance et APK signé toujours en attente.

---

## Session 33 — lecteur vidéo local Media3 sans téléphone

1. **Contexte** : l'auteur a demandé « fait le lecteur de vidéo vu que j'ai pas mon tel ». Le cahier des charges prévoyait Media3 ; la V1 livrée utilisait `Intent.ACTION_VIEW` (lecteur système). Décision : réintroduire AndroidX Media3 1.5.1 pour lire les fichiers **localement dans l'application**, sans nouvelle permission, sans réseau et sans dépendre d'un lecteur externe. Aucun commit, push, publication ni clé release.
2. **Dépendances** : `media3 = "1.5.1"` et aliases `androidx-media3-exoplayer` / `androidx-media3-ui` dans `gradle/libs.versions.toml`, ajoutés dans `app/build.gradle.kts`. Aucun module DASH/HLS/Cast n'a été ajouté : la lecture reste limitée aux URI de médias locaux.
3. **Nouveau composable** : `feature/gallery/VideoPlayerDialog.kt` — `ExoPlayer` + `PlayerView` en dialogue plein écran, contrôleur Material de Media3 (lecture/pause, progression, volume système), boutons « −10 s » / « +10 s », bouton « ← Retour », message d'erreur lisible (`PlaybackException.getErrorCodeName()`), libération du player dans `DisposableEffect`. La position est sauvegardée avec `rememberSaveable(uri.toString())` et restaurée au `seekTo` initial, y compris après rotation. Cibles tactiles 48 dp et descriptions TalkBack reprises de la session 32.
4. **Intégration galerie** : `GalleryScreen.kt` remplace `openVideo` (intent `ACTION_VIEW` + Toast « Aucun lecteur vidéo disponible ») par la fermeture de la visionneuse d'image puis l'ouverture de `VideoPlayerDialog` via un état `videoCandidate`. Dans `MediaViewer.kt`, le tap sur une vidéo et le bouton « Lire » ouvrent le lecteur local ; un repère « ▶ Lire la vidéo » est affiché au centre des pages vidéo pour distinguer ces médias des photos.
5. **Documents** : `THIRD_PARTY_LICENSES.md` retire Media3 de la liste « non retenues » et ajoute la ligne de licence Apache-2.0 ; `DECISIONS_TECHNIQUES.md` réconcilie les choix vidéo (fin de `ACTION_VIEW`, indexation V1 qui ne décode toujours pas les vidéos) ; `FEUILLE_DE_ROUTE.md`, `CHANGELOG.md`, `ETAT_ACTUEL.md`, `PROCHAINES_ETAPES.md` et `CONTEXTE_PROJET.md` enregistrent la session 33.
6. **Build et chiffres réels** : `.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon` → **BUILD SUCCESSFUL in 15m 44s**, 44 tâches exécutées, **144 tests, 0 échec, 0 erreur, 0 ignoré** sur 25 suites (aucun test ajouté : le lecteur est une UI Android non couverte par les tests JVM). APK `app\build\outputs\apk\debug\app-debug.apk` de **131 104 509 octets** (+2 145 014 contre la session 32), modifié le **2026-11-30T11:06:07+01:00**, archive ZIP de **755 entrées** (contre 511) dont 20 fichiers `classes*.dex`. Vérification dans les dex : `androidx/media3/exoplayer/ExoPlayer`, `androidx/media3/ui/PlayerView` et `VideoPlayerDialog` présents dans `classes12.dex`, Media3 également dans `classes18.dex`. Les trois modèles restent intacts (`blaze_face_full_range.tflite` 1 083 786, `face_landmarker.task` 3 758 596, `mobile_facenet.tflite` 3 988 392 octets). Seuls avertissements non bloquants : SDK XML v4, bibliothèques natives non stripées et deux API EXIF dépréciées.
7. **Limites de validation** : `adb devices` reste vide. L'APK n'a **pas été installé** : lecture/pause, barre de progression, sauts ±10 s, reprise après rotation, formats réellement décodés et `fatal_count=0` restent à vérifier sur le WP56. Aucune mesure CPU/RAM/batterie n'est revendiquée.
8. **État Git** : `git status --short --untracked-files=all` donne ` M=31` et `??=18`, soit **49 fichiers**, tous locaux ; le distant reste au commit `7cca49c`. **Aucun commit, push, publication ni clé release sans nouvel accord explicite de l'auteur.**
9. **État de l'étape** : lecteur vidéo local **codé et compilé**, phase 2 complétée sur le plan fonctionnel ; validation matérielle toujours requise avant de considérer la lecture réellement vérifiée.

---

## Session 34 — albums virtuels, lecteur vidéo enrichi et guide utilisateur

1. **Contexte** : sans téléphone, l'auteur a choisi trois chantiers réalisables hors appareil : « Albums + catégories », « Améliorer le lecteur vidéo » et « Guide utilisateur ». Aucun commit, push, publication ni clé release.
2. **Catégories automatiques** : nouveau domaine pur `domain/gallery/VirtualAlbum.kt` (`VirtualAlbumKind` : Vidéos, Images, Captures, Téléchargements, Récents, Favoris) et `VirtualAlbumRules.kt` (`VirtualMediaFacts`, `matchesVirtualAlbum`, `recentSinceSeconds`, `categoryLabel`). Les règles ne manipulent ni `Uri` ni MediaStore et sont couvertes par **5 tests JVM** (`VirtualAlbumRulesTest` : MIME vidéo, accents du chemin, fenêtre glissante de 7 jours, favori privé, libellés).
3. **Données sans migration** : `MediaDao.FILTER_WHERE` reçoit deux paramètres optionnels `category` et `recentSince` ; les clauses couvrent `VIDEOS`, `IMAGES`, `CAPTURES` (`dcim`/`camera`/`capture`), `DOWNLOADS` (`download`/`télécharg`/`telecharg`), `RECENTS` (borne calculée à l'ouverture) et `FAVORITES` (`isLocalFavorite`, jamais `IS_FAVORITE`). Aucune table, aucune colonne ni version Room ajoutée. `MediaRepository` expose `virtualAlbums(nowSeconds)` (un passage sur `allItems()`, couverture = média le plus récent) et propage `category` à `mediaPagingFlow` et `filteredItems`, donc à la visionneuse et à « Tout sélectionner ».
4. **Écran Albums** : section « Catégories » (`LazyRow` de cartes avec couverture réelle, compteur et cible 48 dp) au-dessus de la grille de dossiers ; nouveau callback `onOpenVirtualAlbum` ; l'état vide tient compte des deux listes. `AlbumsViewModel` charge albums et catégories dans le même passage.
5. **Navigation** : route étendue en `album?folder={folder}&volume={volume}&category={category}` (trois arguments nullables, valeurs par défaut `null`, donc compatibles avec les liens existants) ; `galleryViewModelFactory(folder, volume, category)` ; `GalleryViewModel` porte `initialCategory`, filtre la grille et la visionneuse, et `GalleryScreen` affiche la puce « Catégorie : … » avec « Effacer ».
6. **Lecteur vidéo enrichi** : `VideoPlayerDialog.kt` ajoute le cycle de vitesse `1× / 1,25× / 1,5× / 2× / 0,75×`, la sourdine (`Player.setVolume`), le masquage des barres système via `DialogWindowProvider` + `WindowInsetsControllerCompat`, et des messages d'erreur traduits par la fonction pure `describePlaybackError`. **3 tests JVM** (`VideoPlayerErrorTest`). Aucune permission, aucun réseau, aucun nouveau modèle.
7. **Guide utilisateur** : `GUIDE_UTILISATEUR.md` couvre première ouverture, galerie/visionneuse, lecture vidéo, organisation et catégories, coffre/corbeille, Personnes/analyse locale, sauvegarde/migration, réglages, dépannage et limites connues. `FEUILLE_DE_ROUTE.md` ne présente plus le lecteur Media3 comme « reporté ».
8. **Build et chiffres réels** : `.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon` → **BUILD SUCCESSFUL in 6m 31s** (44 tâches, 14 exécutées), **152 tests, 0 échec, 0 erreur, 0 ignoré** sur **27 suites** (contre 144/25 en session 33 ; +5 catégories, +3 lecteur). APK `app\build\outputs\apk\debug\app-debug.apk` de **131 247 757 octets** (+143 248), modifié le **2026-11-30T11:51:40+01:00**, archive ZIP de **755 entrées** et **20** fichiers `classes*.dex`. Les trois modèles restent intacts (`blaze_face_full_range.tflite` 1 083 786, `face_landmarker.task` 3 758 596, `mobile_facenet.tflite` 3 988 392 octets). Avertissement SDK XML v4 non bloquant.
9. **Limites de validation** : `adb devices` reste vide. L'APK n'a **pas été installé** : ouverture des catégories, vitesse/sourdine/plein écran, lecture réelle, TalkBack et `fatal_count=0` restent à vérifier sur le WP56. Aucune mesure CPU/RAM/batterie n'est revendiquée.
10. **Licences** : la configuration `debugRuntimeClasspath` a été résolue et `THIRD_PARTY_LICENSES.md` complété par une section 2.1. Media3 1.5.1 tire huit modules (`media3-common/container/datasource/decoder/extractor/database` en plus d'`exoplayer` et `ui`), tous Apache-2.0. Les autres composants transitifs sont Guava 33.3.1 (+ `failureaccess`, `listenablefuture` vide, `error_prone_annotations`, `j2objc-annotations`) et `jsr305` en Apache-2.0, `protobuf-javalite` 4.26.1 en BSD-3-Clause, Flogger et Datatransport en Apache-2.0, OkHttp/Okio en Apache-2.0. `checker-qual` est MIT et `checker-compat-qual` sous double licence MIT / GPL v2 + Classpath Exception, mais **aucune des deux n'apparaît dans les dex** (annotations de compilation), vérifié dans les `classes*.dex`. Aucun module réseau, DASH, HLS ou Cast.
11. **CI** : nouveau `.github/workflows/ci.yml` (déclencheurs `push` sur `main`, `pull_request`, `workflow_dispatch`), avec `permissions: contents: read`, concurrence annulable, JDK 17 Temurin, `android-actions/setup-android@v4`, cache Gradle **open source** (`cache-provider: basic`), `chmod +x ./gradlew` (l'index Git stocke le wrapper en `100644`), puis `testDebugUnitTest assembleDebug --no-daemon`. Les rapports de tests sont publiés même en cas d'échec et l'APK debug à la réussite, avec une rétention de 7 jours. Aucun secret, aucune signature, aucune publication ; le workflow, publié en session 35, est vert sur ses deux runs `e2c8f41` puis `86c92aa`.
12. **État Git** : `git status --short --untracked-files=all` donne ` M=36` et `??=24`, soit **60 fichiers**, tous locaux ; le distant reste au commit `7cca49c` sur `main`. **Aucun commit, push, publication ni clé release sans nouvel accord explicite de l'auteur.**
13. **État de l'étape** : catégories automatiques, lecteur vidéo enrichi, guide, inventaire des licences et workflow CI **codés, compilés et documentés** ; validation matérielle toujours requise.

---

## Session 35 - validation matérielle des catégories et du lecteur vidéo sur le WP56

1. **Contexte** : l'auteur a signalé que le WP56 était rebranché. Objectif : installer l'APK de la session 34, vérifier les catégories automatiques, le lecteur vidéo enrichi et l'accessibilité, puis consigner les résultats réels. Aucune clé release ; la publication GitHub a été demandée par l'auteur et effectuée en fin de session.
2. **Appareil** : `adb devices -l` → `<appareil-de-test> device product:WP56_EEA model:WP56 device:WP56` ; Android 15 (`ro.build.version.sdk=35`). `adb install -r app\build\outputs\apk\debug\app-debug.apk` (131 247 757 octets) → **Success**, par-dessus l'installation précédente. `am start -W -n com.mosaik.gallery/.MainActivity` → `Status: ok`, `LaunchState: COLD`.
3. **Catégories automatiques** : dans « Albums », la section « Catégories » affiche les cartes **Vidéos 723**, **Images 5112**, **Captures 316**, puis après défilement **Téléchargements 25** et **Récents 37**. **Favoris n'apparaît pas** : aucun favori local n'existe et `MediaRepository.virtualAlbums` omet les catégories vides — comportement attendu, pas une régression.
4. **Ouverture des catégories** : chaque carte ouvre la grille avec la puce « Catégorie : … » et « Effacer ». Vidéos : 16 vignettes vidéo visibles dans le dump, visionneuse « 1 / 723 ». Images : 32 vignettes, 0 vidéo. Téléchargements : 16 images. Récents : 24 images + 6 vidéos visibles. « Effacer » retire la puce et rétablit la grille mixte. **Aucun `FATAL EXCEPTION`, aucune ANR.**
5. **Lecteur vidéo** : ouvert depuis le bouton « Lire » de la visionneuse. Le cycle de vitesse a été vérifié pas à pas : **1.0 → 1.25 → 1.5 → 2.0 → 0.75 → 1.0 fois** ; la sourdine bascule entre « Couper le son » et « Réactiver le son » ; le plein écran bascule entre « Masquer les barres système » et « Afficher les barres système ». Les sauts « −10 s » et « +10 s » fonctionnent sans crash. La lecture réelle est prouvée par `dumpsys audio` : **AudioTrack `u/pid:10444` (uid de Mosaïk) en `state:started`, 48 kHz, stéréo**. À la fermeture, plus aucun AudioTrack Mosaïk n'est déclaré (player libéré) et l'application revient à la grille filtrée avec la puce conservée.
6. **Accessibilité** : TalkBack (`com.google.android.marvin.talkback`) est **installé mais non activé** ; `accessibility_enabled=1` provient d'autres services de l'auteur (`com.chaos.notchtouch`, `io.skedit.app`, `com.nostudio.novolume`, `com.truedevelopersstudio.automatictap`), qui n'ont **pas** été modifiés. Les content-descriptions des contrôles du lecteur sont présentes dans le dump (`Fermer le lecteur vidéo`, `Vitesse de lecture : … fois`, `Couper/Réactiver le son`, `Masquer/Afficher les barres système`, `Reculer/Avancer de 10 secondes`). La synthèse vocale réelle n'est pas auditable à distance.
7. **Limites** : aucune capture d'écran n'a été prise, car elle montrerait des vidéos personnelles ; le rendu visuel du plein écran n'est donc pas confirmé, seulement le basculement d'état et l'absence de crash. La progression de lecture n'est pas lisible via `uiautomator` (les horloges de `PlayerView` ne sont pas exposées) ; elle est attestée par l'AudioTrack actif. **CPU/RAM/batterie non mesurés.**
8. **État Git** : les **60 fichiers** de cette publication (code, tests et documents de suivi) ont été **publiés sur `main` le 2026-11-30**, après le commit initial `7cca49c`. Aucune clé release.
9. **État de l'étape** : catégories automatiques et lecteur vidéo enrichi **validés en conditions réelles sur le WP56** ; `fatal_count=0`, aucune ANR. La publication du 2026-11-30 déclenche la CI ; **ses deux runs sur `e2c8f41` puis `86c92aa` sont verts** (job `Tests JVM et APK debug`, succès, vérifiés via l'API GitHub Actions car `gh` n'est pas installé ; rapports de tests et APK debug de 69,71 Mo compressé en artefacts). Restent non mesurés : performances, rendu visuel du plein écran, synthèse vocale TalkBack ; restent non testés : coffre avec PIN, migration entre deux appareils, USB OTG.

## Session 36 - optimisations RAM/CPU vérifiables en JVM

1. **Contexte** : l'auteur a demandé de corriger les documents puis d'optimiser l'application là où c'était sûr et vérifiable sans appareil. Deux audits (documentation et code) ont d'abord été menés en lecture seule. Ont été retenues uniquement les pistes à faible risque, sans nouvelle permission, dépendance, réseau, modèle, clé release ni changement fonctionnel visible, et couvertes par des tests JVM ou la compilation.
2. **Catégories en un passage** : nouveau `domain/gallery/VirtualAlbumSummaries.kt`, fonction générique pure qui convertit chaque média une seule fois en `VirtualMediaFacts`, teste les six règles et accumule compteur + couverture + date dans la même boucle. L'ancien `MediaRepository.virtualAlbums` faisait six filtrages complets et six conversions ; la couverture reste le média le plus récent, départagé par `mediaStoreId`, donc le résultat est identique. `domain/gallery/VirtualAlbumSummariesTest.kt` ajoute 4 tests (liste vide, compteurs/couvertures, départage à date égale, catégories vides et fenêtre « Récents »).
3. **Échantillonnage partagé** : extraction de `domain/ai/BitmapSampling.kt` (`sampleSizeFor(width, height, targetSize)`), fonction JVM pure remplaçant la boucle locale de `LocalAnalysisIndexer`. `domain/ai/BitmapSamplingTest.kt` ajoute 3 tests (petite image, puissance de deux bornant le plus grand côté, taille cible invalide). La précision de détection faciale n'a pas été modifiée : le réglage de `FaceIndexer`/`FaceDetector` reste volontairement hors périmètre sans appareil de référence.
4. **Favori ciblé** : `GalleryViewModel.withFavorite` utilise `indexOfFirst` et ne remplace qu'une seule entrée, en retournant la liste d'origine si l'identifiant est absent, au lieu de recopier toute la visionneuse et la sélection à chaque tap.
5. **Sauvegarde** : `BackupArchive.restoreInternal` stocke le texte décodé de `data/vault.json` et `data/trash.json` dans une variable locale avant `importJson` et `countItems`, au lieu de lire et décoder deux fois le même fichier. Le format d'archive n'a pas changé.
6. **Écartés** : réécriture des lectures chiffrées des stores (Keystore, format IV/ciphertext), batch `commitAll` corbeille/coffre, suppression du reindex complet, liste complète de la visionneuse, décodage réduit de `FaceIndexer`, migration de schéma Room (FTS/index) et cache de clé Keystore : risques accuracy/crypto/schéma/sécurité jugés trop élevés sans validation matérielle.
7. **Build et tests** : `.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon` → **`BUILD SUCCESSFUL in 11m 41s`**, 44 tâches actionnables (12 exécutées, 32 à jour). **159 tests, 0 échec, 0 erreur, 0 ignoré sur 29 suites** (152 tests / 27 suites avant les 7 nouveaux tests). APK debug `app\build\outputs\apk\debug\app-debug.apk` de **131 249 451 octets**, 755 entrées, 20 dex, SHA-256 `800892C729BCAC0922494B5C64F0E7969E0BAA035CC86151BEA83B84129508CE`. Le daemon Kotlin a d'abord refusé une connexion RMI pendant `kspDebugKotlin` ; Gradle a appliqué son mode de repli « compile without Kotlin daemon » et la compilation a réussi. Aucun secret, token, `.enc`, `local.properties` ni média personnel n'a été ajouté ou affiché.
8. **Appareil** : `adb devices -l` → liste vide. Aucune installation, mesure CPU/RAM/batterie ni validation matérielle n'est revendiquée pour cette session.
9. **État Git** : `HEAD` reste à `86c92aa`. Les 15 fichiers modifiés/ajoutés de la session 36 sont **locaux, non commités ni poussés**. Aucune clé release ; toute publication nécessite un nouvel accord explicite de l'auteur.
