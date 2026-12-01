# FEUILLE_DE_ROUTE.md — Mosaïk

> Version 1 — créée le 2026-11-23.
> Progression globale (2026-11-30) : phases 0, 1, 4, 4bis et 5 **fonctionnelles et validées sur le WP56** (session 30 : corrections faciales codées et compilées, 118 tests verts, mais **non installées ni validées sur le WP56**) ; phase 2 **terminée et validée**, lecteur Media3 intégré et **catégories automatiques** codés en sessions 33-34 et **validés sur le WP56 en session 35** (audio réel, vitesse/sourdine/plein écran/±10 s, catégories ouvertes, `fatal_count=0`) ; phases 3 et 7 **partiellement validées** (session 27 : garde-fou d'espace installé et chemin corbeille validé de bout en bout ; chemin coffre en attente du PIN de l'auteur ; session 28 : messages SAF explicites installés et parcours export/sauvegarde/restauration revérifiés, sans URI réellement expirée déclenchée sur l'appareil) ; phase 6 **V1 codée et compilée (135 tests verts en session 31), non installée ni validée sur le WP56** ; phase 8 **partielle** (logo livré et vérifié dans l'APK ; accessibilité et vignettes bornées en session 32 ; lecteur enrichi, catégories et guide utilisateur en session 34 ; **152 tests verts au build de la session 34**, APK debug de 131 247 757 octets ; licences vérifiées et workflow CI publié en session 35, **deux runs verts sur `e2c8f41` puis `86c92aa`** ; optimisations JVM sans changement fonctionnel faites en session 36 (159 tests verts sur 29 suites, APK debug de 131 249 451 octets), mesures de performance et clé release restantes).
> Statuts utilisés : **Non démarrée** / **En cours** / **Bloqué** / **Terminée non validée** / **Validée**.
> Le passage à la phase suivante exige : compilation OK, tests exécutés, erreurs corrigées, documents mis à jour et validation de l'auteur.

## 0. Phase 0 — Prérequis outillage (ajoutée en raison de l'environnement constaté)

- **Objectif** : disposer d'une chaîne de compilation Android fonctionnelle et vérifiable.
- **Tâches** : installer JDK 17 (Temurin), Android SDK cmdline-tools, platform 35, build-tools 35.x, licence SDK acceptée ; configurer `ANDROID_HOME`/`JAVA_HOME` ; créer le wrapper Gradle ; figer les versions dans `libs.versions.toml` ; vérifier `adb` ; connecter le WP56 ou configurer un émulateur.
- **Critères de validation** : `./gradlew --version` OK ; `sdkmanager --list_installed` montre platform 35 + build-tools ; `adb devices` voit au moins un appareil ou émulateur ; un projet « Hello World » Compose **compile et s'installe** sur l'émulateur/appareil.
- **Tests** : compilation vide, installation APK, lancement de l'activité.
- **Résultat partiel réel (2026-11-23)** : outillage installé, wrapper généré, `assembleDebug` **réussi** (APK 9,01 Mo), `gradlew test` réussi techniquement mais **0 test écrit**. Installation sur appareil pas encore faite.
- **État** : **Validée** le 2026-11-23. APK installé sur `<appareil-de-test>` (WP56), activité lancée et visible, aucun crash dans le logcat.

## 1. Phase 1 — Fondations

- **Objectif** : socle applicatif propre, navigation, design system, indexation MediaStore de base et galerie affichable.
- **Fonctionnalités** : structure multi-modules, Hilt, thèmes Auto/Clair/Sombre, typographie/espacements, navigation Compose, écran d'accueil avec sections, permissions MediaStore/SAF (demande contextuelle), indexation incrémentale via MediaStore + WorkManager, grille Paging 3 avec miniatures Coil, gestion grille vide/erreurs.
- **Tâches techniques** : Room (schéma initial + migrations), DataStore, modèles de domaine, repositories, `ContentObserver`, journal d'indexation, cache de miniatures borné, gestion des supports déconnectés.
- **Critères** : l'app se lance, demande uniquement les permissions nécessaires, affiche les médias indexés par jour/mois/année, reste fluide avec un jeu de données de test important, aucun traitement bloquant l'UI.
- **Tests** : unitaires (indexation, déduplication), navigation, Room, permissions (accord/refus), galerie vide, supports retirés.
- **Résultat réel (2026-11-23)** : grille chronologique et vraies vignettes observées sur le WP56 via `uiautomator dump` ; en-têtes de jour pleine largeur ; `BUILD SUCCESSFUL in 1m 57s` ; 4 tests unitaires réussis. Module unique `:app` avec packages séparés (`core/`, `data/`, `domain/`, `feature/`) pour limiter le temps de build sur 2 cœurs ; Hilt et le multi-modules réels restent à introduire plus tard.
- **État** : **Validée** le 2026-11-23.

## 2. Phase 2 — Galerie complète

- **Objectif** : consultation et organisation courante complète.
- **Fonctionnalités** : albums de dossiers, albums virtuels, collections, catégories automatiques, favoris, sélection multiple, partage, recherche classique (nom/date/dossier), visionneuse plein écran (zoom, déplacement, balayage, commandes masquables), panneau EXIF via bouton dédié, lecteur vidéo Media3 (progression, avance/retour, volume, plein écran, reprise).
- **Critères** : navigation fluide entre milliers de médias ; formats non décodables signalés clairement ; EXIF affiché si disponible ; lecture vidéo testée sur les formats réellement décodés.
- **Tests** : navigation visionneuse ↔ galerie, zoom/balayage, EXIF présent/absent, lecture/pause/reprise,permission de partage, recherche.
- **État (2026-11-26, sessions 20 à 23)** : **terminée et validée sur le WP56**, lecteur Media3 intégré codé et compilé en sessions 33-34. Vignettes propres avec menu « ⋮ » (Coffrer / Corbeille / Modifier), visionneuse plein écran avec balayage, zoom et commandes masquables, sélection multiple par appui long avec quatre actions (coffre, corbeille, partage système, export copie via SAF), favoris privés et recherche nom/date/dossier, albums par dossier, panneau EXIF. Confirmation visuelle reçue pour la galerie, les favoris/recherche, les données EXIF et le bouton « Menu » ; albums et GPS validés techniquement sur le WP56. Les vidéos s'ouvraient dans le **lecteur système** via `ACTION_VIEW`. Le 2026-11-30 (session 33), à la demande de l'auteur qui n'a pas son téléphone, le lecteur **Media3/ExoPlayer intégré** a été codé (`VideoPlayerDialog.kt`) pour remplacer `ACTION_VIEW` : lecture/pause et progression via `PlayerView`, sauts −10 s / +10 s, reprise de position après rotation, aucun lecteur externe requis. La lecture n'a pas encore été testée avec une vraie vidéo faute d'appareil connecté (build à 144 tests verts, APK debug de 131 104 509 octets, classes Media3 vérifiées dans l'archive). Le 2026-11-30 (session 34), les **catégories automatiques** (Vidéos, Images, Captures, Téléchargements, Récents, Favoris) ont été ajoutées à l'écran Albums : règles pures testables en JVM, filtre SQL optionnel `category`/`recentSince` **sans migration Room**, navigation `album?category=…` et puce « Catégorie : … ». Le lecteur vidéo gagne vitesse (1× à 2×, 0,75×), sourdine, masquage des barres système et messages d'erreur traduits. **152 tests verts, APK debug de 131 247 757 octets** ; ouverture des catégories et lecture réelle **validées sur le WP56 en session 35** (AudioTrack `state:started`, cycle de vitesse, sourdine, plein écran, sauts ±10 s, `fatal_count=0`, aucune ANR). Les **collections** (regroupements manuels nommés, distinctes des dossiers et catégories) restent à faire.

## 3. Phase 3 — Gestion des médias

- **Objectif** : opérations fiables sur fichiers, y compris supports externes.
- **Fonctionnalités** : copie, déplacement, tags, classement, corbeille logique (date, restauration, durée configurable, suppression définitive confirmée), SAF pour microSD/USB OTG, gestion des erreurs de stockage (espace, support retiré, permission expirée), journal et reprise.
- **Critères** : aucune perte de données lors d'une interruption simulée ; aucun écrasement silencieux ; suppression définitive toujours confirmée ; opérations sur SD/USB testées avec déconnexion intempestive.
- **Tests** : copie/déplacement (interne ↔ SD ↔ USB), corbeille/restauration, fichiers corrompus, espace insuffisant, fermeture de l'app pendant une copie.
- **État** : **En cours** — corbeille dans l'application implémentée et **validée sur le WP56** le 2026-11-24 : image de test déplacée avec confirmation système, listée, restaurée, puis remise à la corbeille et supprimée définitivement ; contrôle SHA-256 à la restauration, index chiffré, aucune ligne MediaStore résiduelle, aucun crash. Le 2026-11-25, une image de test de **180 octets** poussée sur la microSD mountée (`<volume-microsd>`, 28 Go libres) a été indexée par `EXTERNAL_CONTENT_URI` avec `volume_name=<volume-microsd>`, affichée en première position et **confirmée visuellement** par l'auteur ; fichier et ligne MediaStore supprimés ensuite. Le 2026-11-25 toujours, le déplacement vers la **corbeille** puis vers le **coffre** d'une image de test de 179 octets sur la carte a réussi avec confirmation système ; déverrouillage du coffre vérifié par l'auteur. Les deux restaurations replaçaient d'abord le média sur `external_primary` ; **correction codée puis validée sur le WP56** : elles reviennent désormais sur `volume_name=<volume-microsd>`. Aucune clé USB OTG disponible : **USB non testé**. Le 2026-11-27 (session 27), la gestion des erreurs de stockage a été **partiellement traitée** : réserve de 64 MiO et message « Espace insuffisant dans le stockage privé de Mosaïk » avant la copie corbeille et avant le chiffrement coffre, avec 6 tests JVM et validation matérielle du chemin corbeille (`BUILD SUCCESSFUL in 4m 35s`, 105 tests verts, APK 128 922 588 octets, `fatal_count=0`). Le chemin coffre n'a pas été validé en interface (PIN/biométrie de l'auteur) ; le cas « espace insuffisant » n'a pas été déclenché sur l'appareil. Le 2026-11-27 (session 28), les refus d'accès SAF ont été traduits en messages actionnables pour l'export et la sauvegarde/restauration locale ; build `BUILD SUCCESSFUL in 1m 45s`, 111 tests verts, APK 128 923 044 octets, parcours normaux revérifiés sur le WP56 avec `fatal_count=0`. Aucune URI réellement expirée n'a été déclenchée sur l'appareil : les messages sont couverts par 6 tests JVM. Restent la durée configurable de la corbeille, la copie/déplacement généraux, les tags/classement, le support retiré, le journal/reprise et la validation d'interface du garde-fou coffre.

## 4. Phase 4 — Confidentialité

- **Objectif** : un coffre de médias choisis, protégé et chiffré, distinct de la page Personnes qui reste accessible normalement ; sauvegarde locale sécurisée à prévoir.
- **Fonctionnalités** : coffre avec déplacement (copie chiffrée vérifiée puis suppression MediaStore confirmée par le système), restauration, chiffrement AES-GCM + Keystore, PIN/biométrie, verrou auto, `FLAG_SECURE`, aperçus déchiffrés seulement en cache privé effacé au verrouillage, information sur le lieu de stockage. Sauvegarde/restauration locale implémentée : conteneur chiffré par mot de passe, manifeste avec SHA-256, 7 catégories avec cases à cocher, progression, réencryption des clés privées ; la reprise sur fichier interrompu et l'estimation précise de taille ne sont pas faites, mais un avertissement de volume est affiché pour « Photos et vidéos ».
- **Critères** : tests de chiffrement réels (absence de clair dans fichiers/BDD/caches) ; aucune fuite vers index public ou autres galeries ; restauration fidèle ; chiffrement effectif vérifié avant d'afficher « protégé ».
- **Tests** : chiffrement/déchiffrement, verrou/biométrie, capture d'écran bloquée, restauration sur second appareil/émulateur, sauvegarde interrompue, mot de passe erroné.
- **État** : **Fonctionnel sur le WP56** — déplacement avec confirmation système, chiffrement AES-256-GCM sans clair, restauration, persistance de l'index après redémarrage, prompt PIN/biométrie, capture d'écran noire et auto-verrouillage vérifiés. Trois bugs réels corrigés pendant le test (IV Keystore, index non réécrit, `index.enc` effacé au nettoyage). SQLCipher Community 4.9.0 **intégré et validé sur le WP56 le 2026-11-25** : index `mosaik_index.db` chiffré, ancien index en clair supprimé puis reconstruit depuis MediaStore, phrase secrète aléatoire protégée par Keystore, 47 tests verts et en-tête chiffré persistant après redémarrage. Sauvegarde/restauration locale : **validée sur le WP56 le 2026-11-25** (archive `MOSAIKB1` de 33 255 octets, aucun clair, mauvais mot de passe refusé, thème restauré en `DARK`), puis **revérifiée sans régression le 2026-11-27** (session 28 : fichier de 499 octets, sauvegarde et restauration réussies, messages SAF explicites ajoutés).

## 4.5 Phase 4bis — Reconnaissance faciale (anticipée à la demande de l'auteur)

- **Objectif** : faire des visages une priorité. Valider très tôt les modèles et leur licence sur le matériel réel, puis livrer la page Personnes avant l'éditeur photo et la sauvegarde.
- **Fonctionnalités** : détection et alignement des visages, extraction d'embeddings, comparaison et regroupement avec suggestions, nommer/renommer une personne, fusionner des groupes, corriger les erreurs, valider les suggestions, page Personnes (portrait, nom, nombre de photos, chronologie), analyse progressive avec pause/reprise/désactivation/suppression des données.
- **Tâches techniques** : prototype LiteRT + MediaPipe + MobileFaceNet dès la phase 0/1 (vérification des licences des poids, latence et précision sur le WP56), module `:data-ai` et `:domain-ai`, file d'analyse WorkManager, stockage local des embeddings chiffrés, seuils corrigeables, aucune donnée transmise.
- **Critères** : modèles redistribuables dans un dépôt public GitHub (licences vérifiées une par une) ; détection testée sur le WP56 ; groupement proposé jamais imposé ; consommation CPU/batterie mesurée et acceptable ; suppression complète des données d'analyse possible.
- **Tests** : jeu de photos locales de test, visages de profil/dos/lunettes/éclairage variable, sommeil/réveil de l'app pendant l'analyse, batterie faible, absence de trafic réseau, suppression puis relance.
- **État** : **Fonctionnel sur le WP56** — détection 8/8 visages, embeddings et correspondances validés visuellement ; seuil 0,75 retenu ; stockage chiffré, regroupement et page Personnes en place. Depuis le 2026-11-24, cette page **ne demande aucun déverrouillage** : le PIN/biométrie concerne uniquement le coffre médias. Session 12 : recherche par nom, grille de portraits et confirmation avant suppression ajoutés, 14 tests unitaires verts ; **recherche, grille, boutons et confirmation de suppression vérifiés sur le WP56**, avec un bug d'affichage des boutons corrigé ; l'auteur a confirmé visuellement le rendu le 2026-11-24. Session 29 : analyse progressive livrée (bouton unique, progression/arrêt, réglage auto désactivé par défaut, `face_scanned.enc` séparé). Session 30 : faux positifs corrigés par confirmation des points faciaux et validation géométrique, seuils BlazeFace `0,45` / suppression `0,3` et Landmarker `0,4` retenus après lecture des scores réels du WP56 ; recadrage des portraits livré via une boîte normalisée **optionnelle** dans `face_data.enc` (format version 1 conservé) sans image supplémentaire stockée ; chiffrement AES-GCM par blocs de 64 KiB pour supporter un grand nombre de visages ; compteurs « Personnes enregistrées / visages enregistrés ». **118 tests verts et APK debug produit, mais installation et validation matérielle en attente d'un appareil connecté.** Aucune de ces corrections n'est commitée ni publiée.
- **Arbitrage** : cette phase ne remplace pas la phase 6, qui garde la qualité, les doublons et les tags automatiques ; seule la recherche sémantique reste reportée hors V1.

## 5. Phase 5 — Édition

- **Objectif** : éditeur photo avec prévisualisation temps réel et **originaux protégés**. Le plan a été préparé le 2026-11-25 sans téléphone, puis **validé par l'auteur** (« Plan proposé (recommandé) ») avant la première ligne de code.

### Principe retenu pour la V1 (validé et implémenté)

- L'image d'origine **n'est jamais modifiée** : aucun écrasement, même après confirmation.
- Les réglages sont enregistrés dans le stockage privé de Mosaïk sous forme de **paramètres d'édition** (`files/editor/<id>.txt`), pas sous forme d'une copie de l'image. Le format est un texte `v1` ligne par ligne, pas du JSON.
- L'aperçu est recalculé à partir de l'original + paramètres, dans un bitmap limité à 1 400 pixels.
- L'export crée **un nouveau fichier** dans un dossier choisi via Android (SAF). Il ne remplace jamais l'original. Formats : JPEG (qualité 92) et PNG.
- Aucun réseau, aucun compte, aucune télémétrie ; aucune donnée d'édition envoyée hors appareil.

### Périmètre V1 (validé)

- Inclus : recadrage simple par curseurs de largeur/hauteur, rotation par pas de 90°, retournements horizontal/vertical, luminosité, contraste, saturation, exposition, 4 filtres (Aucun, Clair, Chaud, Noir et blanc), annuler/rétablir (50 pas), export d'une copie JPEG/PNG via SAF.
- Exclus de la V1 : courbes, balance des blancs avancée, texte, dessin, retouche localisée, édition vidéo, IA générative, recherche sémantique, **comparaison avant/après par curseur** (non implémentée).
- Le « modifie directement l'original avec sauvegarde récupérable » initialement envisagé est **écarté** ; le non-écrasement a été confirmé par l'auteur.
- Les médias du coffre ne sont pas éditables en V1 : le bouton « Modifier » n'apparaît que sur les photos de la galerie, pas dans le coffre.

### Approche technique réellement utilisée

- Décodage avec `BitmapFactory` et `inSampleSize` borné pour l'aperçu ; même formule appliquée en pleine résolution pour l'export (pas de `ImageDecoder`, contrairement à l'idée initiale).
- Transformations pures et testables en JVM dans `domain/editor` : `EditMath` (bornage, recadrage, `ColorMatrix` 20 flottants), `EditParamsCodec`, `EditHistory`.
- Orientation EXIF lue via `ExifInterface` et appliquée une seule fois au chargement.
- Paramètres indexés par `mediaStoreId` ; aucun nettoyage automatique des éditions orphelines en V1 (à prévoir).
- Aucune permission réseau ajoutée au manifeste.

### Critères de validation

- Empreinte SHA-256 de l'original **identique avant et après** ouverture de l'éditeur, réglage, aperçu, annulation et export.
- Fichier exporté différent de l'original et lisible dans une autre galerie.
- Undo/redo fiables, annulation sans écriture.
- Aucun crash sur image corrompue, espace insuffisant ou fichier supprimé pendant l'édition.
- Aucune permission réseau ajoutée au manifeste ; aucun test sur photo personnelle sans accord.

### Tests

- Unitaires JVM : **8 tests `EditMathTest`** (bornage, recadrage minimal, matrice identité, filtre noir et blanc, aller-retour du codec, refus d'un format inconnu, undo/redo, `pushFrom`).
- Build complet session 15 : `BUILD SUCCESSFUL in 1m 24s`, **41 tests, 0 échec, 0 erreur, 0 ignoré**, APK **108 820 314 octets**, installation `Success` sur le WP56.
- Réalisés sur WP56 : image de test 360×240, ouverture éditeur, aperçu, rotation, undo/redo, filtre noir et blanc, export JPG et PNG via SAF, vérification SHA-256 de l'original identique, lecture des fichiers exportés, absence de `FATAL`, **confirmation visuelle de l'auteur** (« c bon »). Nettoyage effectué.

- **État** : **Plan validé, V1 implémentée, compilée et validée sur le WP56**. Le décompte Personnes a été clarifié le 2026-11-25 : 26 visages / 16 personnes, format version 1 (export logique chiffré vérifié). La base d'index est chiffrée avec SQLCipher 4.9.0 et validée sur le WP56 (session 17). Prochain sujet : migration Wi-Fi local, supports externes, clé release/GitHub ou finition/release.

## 6. Phase 6 — Intelligence artificielle locale

- **Objectif** : analyses 100 % locales, progressives et contrôlables (hors visages, désormais en phase 4bis).
- **Fonctionnalités** : analyse de qualité (flou/cadrage/exposition), doublons exacts et similaires avec comparaison et choix manuel, tags auto, modes d'analyse (conso limitée / en charge / à la demande), pause/reprise/relance/désactivation/suppression des données IA. Recherche sémantique **reportée hors V1**.
- **Critères** : aucune donnée envoyée hors appareil (vérifié) ; licences des modèles vérifiées une par une ; aucun lancement massif au premier démarrage ; consommation CPU/RAM mesurée et acceptable sur le WP56 ; suggestions jamais imposées.
- **Tests** : accuracy qualitative sur jeu de test local, seuils, regroupements erronés corrigeables, batterie faible, suppression des données IA, absence de trafic réseau.
- **État (2026-11-30, session 31)** : **V1 codée et compilée, non validée sur appareil**. Périmètre retenu par l'auteur : qualité + doublons + tags simples, 100 % local sans nouveau modèle ni réseau ni permission ; analyse à la demande avec limite 25 / 50 / 100 médias par passage et arrêt propre ; écran « Analyse locale » dédié. Heuristiques pures (`ImageQuality`), SHA-256 + dHash 64 bits (`ContentFingerprint`), tags à partir de métadonnées existantes (`AutoTags`), résultats chiffrés dans `analysis_data.enc`. Aucun média supprimé ou modifié automatiquement. **135 tests verts, APK debug de 128 987 852 octets produit, mais aucun appareil connecté pour l'installer.** Restent à faire : validation matérielle, mesure CPU/RAM/batterie sur le WP56 et mode « en charge » ; la recherche sémantique reste reportée hors V1. Publié sur `main` le 2026-11-30 avec les sessions 30-35.

## 7. Phase 7 — Migration locale

- **Objectif** : changement de téléphone sans cloud, sans perte, sans suppression.
- **Fonctionnalités** : même réseau Wi-Fi (choix validé le 2026-11-25), QR généré localement côté récepteur, saisie IP/port/code à 6 chiffres/empreinte courte côté émetteur, TLS 1.3 ou 1.2 avec certificat client, manifeste `MOSAIKM1`, trames signées SHA-256 avec accusés, confirmation explicite du récepteur, fusion sans suppression, bilan détaillé. Une seule permission ajoutée : `INTERNET`.
- **Critères** : aucun trafic hors réseau local ; doublons non recopiés ; réglages et visages du receveur préservés ; coffre et corbeille réencrypés avec le Keystore local ; ancien téléphone non modifié ; absence de caméra, localisation et permissions Wi-Fi.
- **Tests** : logique protocolaire testable en JVM (trames, code de jumelage, manifeste) ; ouverture de l'écran sur le WP56. **Transfert réel entre deux appareils, coupure Wi-Fi, reprise et capture du trafic : non vérifiés**, faute de second appareil et d'émulateur.
- **État** : **Validation matérielle partielle** (session 18 : code écrit, build final `BUILD SUCCESSFUL in 2m 47s`, **74 tests verts**, APK **128 708 542 octets** installé sur le WP56). Ouverture de l'écran, préparation réception, interface émetteur et changement d'onglet vérifiés sans crash ; bug « Socket closed » corrigé et revérifié. Confirmation visuelle du QR reçue (« c bon ») ; le mot de passe aléatoire de l'archive a été confirmé par l'auteur. Non démarrée avant la session 18.

## 8. Phase 8 — Finition

- **Objectif** : quality, performance, accessibilité, livrable installable.
- **Fonctionnalités** : optimisation RAM/CPU, tests complets (unitaires, intégration, navigation, stockage, permissions, restauration, chiffrement, migration, supports externes, performances), accessibilité (talkback, cibles tactiles, contrastes), gestion d'erreurs, tests réels sur Oukitel WP56, génération APK signé, documentation des dépendances/licences/permissions, bilan des fonctionnalités réellement opérationnelles.
- **Critères** : tous les tests obligatoires exécutés et résultats réels documentés ; aucun test inventé ; APK installable fourni ; bilan fidèle.
- **État** : **Partielle** — logo vectoriel Android livré et vérifié dans l'APK (session 29) ; session 30 : APK debug de 128 848 857 octets compilé avec 118 tests verts, modèles et icône présents dans l'archive, mais aucun appareil connecté pour l'installer. L'optimisation RAM/CPU de faible risque a été faite en session 36 ; l'accessibilité approfondie et la clé de signature release restent à faire. Session 31 : APK debug de 128 987 852 octets compilé avec 135 tests verts, non installé (aucun appareil connecté). Session 32 : cibles tactiles 48 dp et sémantique TalkBack ajoutées sur les écrans principaux, décodage des vignettes borné via `ThumbnailImage`, `AnalysisViewModel` rendu thread-safe, 9 tests JVM supplémentaires (144 au total) ; APK debug de 128 959 495 octets compilé, non installé faute d'appareil connecté. Session 33 : lecteur vidéo Media3 local codé, 144 tests verts, APK debug de 131 104 509 octets (755 entrées), non installé. La lecture vidéo réelle a été validée en session 35 ; la synthèse vocale TalkBack réelle, les mesures CPU/RAM et la clé release restent en attente. Session 34 : catégories automatiques, lecteur vidéo enrichi (vitesse/sourdine/plein écran/erreurs) et guide utilisateur ; 152 tests verts, APK debug de 131 247 757 octets ; licences vérifiées (`THIRD_PARTY_LICENSES.md` §2.1) et workflow CI `.github/workflows/ci.yml` publié le 2026-11-30 ; **deux runs verts sur `e2c8f41` puis `86c92aa`** (152 tests et APK debug produits en artefacts). Session 35 : APK installé sur le WP56, catégories Vidéos/Images/Captures/Téléchargements/Récents ouvertes et lecteur vidéo vérifié de bout en bout (audio réel, `fatal_count=0`, aucune ANR) ; TalkBack installé mais non activé ; performances non mesurées. Session 36 : catégories calculées en un passage, échantillonnage partagé, favori ciblé et JSON de sauvegarde lus une seule fois ; **159 tests verts sur 29 suites**, APK debug de **131 249 451 octets**, build réussi sans appareil connecté ; modifications locales non commitées ni poussées. Dépôt public initial publié au commit `7cca49c` ; les travaux des sessions 30 à 35 ont été **publiés sur `main` le 2026-11-30**.

## Règles de franchissement de phase

1. Compiler (`./gradlew assembleDebug` + `./gradlew test`).
2. Exécuter les tests prévus et consigner les **résultats réels**.
3. Corriger les erreurs importantes.
4. Mettre à jour les six documents.
5. Indiquer clairement ce qui fonctionne, ce qui reste à faire.
6. Obtenir la validation de l'auteur avant la phase suivante si un choix fonctionnel est impliqué.

**Ne pas passer automatiquement à la phase suivante** si une fonctionnalité annoncée terminée ne fonctionne pas réellement.
