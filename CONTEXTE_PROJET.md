# CONTEXTE_PROJET.md — Mosaïk

> Document de référence du projet. Version 1 — créé le 2026-11-23.
> Ce document décrit **ce que l'auteur veut**, indépendamment des choix techniques.
> Les choix techniques sont dans `DECISIONS_TECHNIQUES.md`, l'état réel dans `ETAT_ACTUEL.md`.

## 1. Identité du projet

| Élément | Valeur |
| --- | --- |
| Nom | Mosaïk |
| Slogan | « Votre univers, en images. » |
| Nature | Application Android native de galerie photo et vidéo, locale et privée |
| Objectif | Remplacer Google Photos pour la consultation, l'organisation, la gestion et l'édition des médias **stockés localement** |
| Langue principale | Français (architecture prévue pour ajouter d'autres langues sans refonte) |
| Méthode | Développement par phases validées individuellement, jamais tout en une seule étape |

## 2. Vision

Offrir une galerie personnelle moderne qui redonne à l'utilisateur le contrôle total de ses photos, vidéos et données. L'application doit être utilisable quotidiennement, stable, performante, sécurisée, agréable, et fonctionner sur des milliers de médias, y compris sur un appareil aux ressources limitées.

## 3. Contraintes fondamentales (non négociables)

- Gratuite, **sans abonnement**, **sans publicité**, **sans compte utilisateur**, **sans cloud**, **sans télémétrie**, **sans collecte de données**.
- **Utilisable hors connexion** : toutes les fonctions essentielles restent disponibles sans Internet.
- Internet uniquement pour d'éventuelles mises à jour futures ; **aucune donnée personnelle ne doit être transmise**.
- Analyse d'images **100 % locale** : aucune photo, vidéo, visage, embedding ni donnée de reconnaissance ne quitte l'appareil.
- Migration locale entre deux téléphones **uniquement sur le réseau local Wi-Fi**, sans serveur externe, sans cloud.
- Pas de `MANAGE_EXTERNAL_STORAGE` sans nécessité absolue ; respect du Scoped Storage et des permissions modernes.
- Aucune suppression automatique de média, aucune écrasement silencieux d'original, aucune suppression silencieuse de données sur le téléphone de destination lors d'une migration.
- Priorités : **1) fiabilité, 2) confidentialité, 3) fluidité, 4) compatibilité, 5) qualité d'expérience, 6) richesse fonctionnelle**.

## 4. Direction artistique

Premium, minimaliste, moderne, élégante, sobre. Hiérarchie visuelle claire, espaces équilibrés, animations fluides et discrètes, transitions naturelles, navigation intuitive, excellente lisibilité, composants cohérents.

À éviter : interfaces génériques, écrans surchargés, couleurs agressives, animations inutiles, boutons disproportionnés, menus complexes.

Thèmes : Automatique (système) / Clair / Sombre.

Personnalisation prévue : taille des miniatures, grille adaptative (largeur + orientation), choix et réorganisation des sections de l'accueil.

**Non prévus** : widgets Android, personnalisation des gestes.

## 5. Périmètre fonctionnel

### 5.1 Fonctionnalités prévues (toutes phases confondues)

| Domaine | Contenu |
| --- | --- |
| Galerie | Chronologie jour/mois/année, albums de dossiers, albums virtuels, collections, catégories automatiques (captures, téléchargements, vidéos, images, récents, favoris) |
| Organisation | Sélection multiple, copie, déplacement, partage, favoris, tags, classement |
| Visionneuse | Plein écran, haute résolution, zoom pincement, déplacement, balayage, commandes masquables, bouton dédié « Informations » (EXIF complet) |
| Vidéo | Lecteur Media3 : lecture/pause, progression, avance/retour, volume, plein écran, reprise pertinente |
| Souvenirs | « À cette date », années précédentes, sélections automatiques, rétrospectives période/événement, carte GPS locale uniquement si coordonnées déjà présentes, diaporama **manuel uniquement** |
| IA locale | Visages (détection, embedding, regroupement, nommage, fusion, correction), qualité (flou/cadrage/exposition), doublons et similaires, recherche sémantique optionnelle, tags automatiques |
| Confidentialité | Médias masqués (galerie publique) **et** albums privés chiffrés (PIN + biométrie), verrouillage automatique, miniatures/caches protégés, `FLAG_SECURE` |
| Corbeille | Corbeille logique, date de suppression, restauration, durée configurable, suppression définitive après confirmation explicite |
| Édition | Recadrage, rotation, retournements, luminosité, contraste, saturation, exposition, balance des blancs, courbes, filtres, préréglages, avant/après, annuler/rétablir, modification directe confirmée avec original récupérable **ou** création d'une copie |
| Sauvegarde | Export/import local, intégrité, progression, reprise, chiffrement des données sensibles, mot de passe facultatif, estimation de taille, médias inclus **uniquement sur demande explicite** |
| Migration | « Transférer vers un nouveau téléphone » + « Recevoir une migration », Wi-Fi local, QR/code de jumelage, confirmation sur les deux appareils, récapitulatif, vérification, bilan, **fusion sans suppression** |
| Supports | Stockage interne, carte microSD, USB OTG via MediaStore + SAF |

### 5.2 Différé / hors périmètre V1

- Explorateur de fichiers : **application Android séparée**, pas dans Mosaïk V1. Préparer des contrats d'échange stables (URI de contenu sécurisées, intents adaptés, bibliothèques réutilisables, identité visuelle cohérente), sans dépendance entre les deux applications.
- Synchronisation permanente entre appareils : **non**, la migration est un transfert ponctuel de changement de téléphone.
- Page consacrée aux groupes de personnes apparaissant ensemble : **non demandée**.
- Widgets, gestes personnalisés : **non demandés**.

## 6. Appareil de référence et cible matérielle

- **Oukitel WP56** (informations publiques consultées le 2026-11-23 : Android 15, MediaTek Dimensity 7050, 12 Go RAM, 512 Go stockage, écran 6,8" FHD+, batterie 16 000 mAh). Ces informations doivent être confirmées physiquement sur l'appareil avant les tests finaux.
- Concevoir pour cet appareil tout en restant compatible avec un maximum d'autres téléphones Android.
- La version minimale d'Android (**API 26**) et la version cible (**API 35**) sont **validées** par l'auteur ; voir `DECISIONS_TECHNIQUES.md` §3 et `CONTEXTE_PROJET.md` §8.1.
- Fonctionnalités à essayer impérativement sur le vrai WP56 : décodage HEIC/AVIF/RAW, lecture MKV/AVI/MOV, débits vidéo élevés, SAF sur microSD/USB OTG, biométrie, performances avec plusieurs milliers de médias, comportement en batterie faible et Wi-Fi sans Internet.

## 7. Décisions fonctionnelles de l'auteur

1. Aucune décision fonctionnelle importante ne doit être prise sans explication préalable.
2. Les options ayant plusieurs conséquences doivent être présentées à l'auteur.
3. Solutions gratuites et open source privilégiées ; aucun abonnement ni service payant.
4. Ne pas supposer qu'un serveur externe est disponible.
5. Ne pas ajouter de fonctionnalités non demandées qui complexifient le projet.
6. Limitations réelles et difficultés techniques doivent être expliquées.
7. Ne jamais prétendre avoir testé quelque chose qui n'a pas été réellement exécuté.
8. Ne jamais présenter une fonctionnalité simulée comme terminée.
9. Livrer une version installable à chaque étape importante.
10. **Attendre la validation de l'auteur après la présentation initiale avant de commencer l'implémentation.**

## 8. Règles de suivi

Les six documents Markdown à la racine (`CONTEXTE_PROJET.md`, `DECISIONS_TECHNIQUES.md`, `ETAT_ACTUEL.md`, `FEUILLE_DE_ROUTE.md`, `JOURNAL_DEVELOPPEMENT.md`, `PROCHAINES_ETAPES.md`) font partie intégrante du projet. Ils doivent être lus en début de session, mis à jour après chaque étape significative et maintenus sans supprimer l'historique des décisions. Distinction stricte entre « prévu », « en cours », « implémenté », « testé » et « validé ».

### 8.1 Décisions validées par l'auteur (2026-11-23)

Après présentation en langage simple, l'auteur a confirmé les choix recommandés :

1. **Compatibilité** : Android 8 (API 26) et plus ; cible Android 15.
2. **Partie privée** : coffre complet avec SQLCipher (fichiers **et** liste des albums chiffrés), avec la mention de licence requise dans l'application et la documentation.
   - Précision d'implémentation (2026-11-25) : SQLCipher 4.9.0 chiffre la base d'index Room ; les fichiers du coffre sont chiffrés en AES-256-GCM avec clé Android Keystore, sans PIN ajouté. Attribution BSD reproduite dans `THIRD_PARTY_LICENSES.md`.
3. **Recherche en langage naturel** (« photos de plage en été ») : **reportée en option ultérieure**, pas dans la première version. Les autres fonctions IA restent prévues. Précision du 2026-11-30 (session 31) : la phase 6 V1 livre la qualité (flou/exposition/contraste/cadrage approximatif), les doublons exacts et similaires et des tags reposant uniquement sur des métadonnées déjà présentes ; aucun modèle visuel de classification, aucun réseau, aucune permission. Les suggestions ne sont jamais imposées : aucun média n'est supprimé ni modifié automatiquement.
4. **Transfert entre téléphones** : même réseau Wi-Fi entre les deux appareils + QR code généré sur le récepteur, code de jumelage à 6 chiffres, empreinte courte et TLS mutuel, sans serveur externe ni dépendance aux services Google. Décision revue le 2026-11-25 : `INTERNET` seulement, aucune permission Wi-Fi, caméra ou localisation ; le point d'accès éventuel est activé manuellement dans Android, pas par l'application.
5. **APK** : créer une clé de signature locale et la conserver précisément pour les versions futures.
6. **Matériel** : l'auteur dispose physiquement du Oukitel WP56 pour les tests (à brancher le moment venu).
7. **Reconnaissance des visages — priorité haute** : faire un prototype dès que l'outillage est prêt, vérifier les licences des modèles sur le WP56, puis intégrer la page Personnes **avant l'éditeur photo et la sauvegarde**. Seule la recherche en mots reste reportée.
8. **Licence du projet** : **Apache 2.0**, compatible avec les bibliothèques choisies et avec une publication publique sur GitHub.
9. **GitHub** : dépôt préparé puis **publié le 2026-11-29 avec l'accord explicite de l'auteur** (« Oui, public (recommandé) ») : `https://github.com/Noalmdt/Mosaik`, signalement privé de vulnérabilité activé, commit initial `7cca49c`. Aucune clé secrète, aucun média personnel ni donnée de test privée n'a été versionné. Les corrections des sessions 30-35 ont été publiées sur `main` le 2026-11-30 après accord explicite ; toute nouvelle publication reste soumise à un nouvel accord.
10. **Emplacement du projet (2026-11-23)** : suite à un échec de compilation dû au `ï` de `<ancien-chemin-accentue>`, l'auteur a validé le déplacement vers **`<chemin-du-projet>`** (sans accent). L'ancien dossier est conservé tel quel ; toutes les futures modifications se font dans `<chemin-du-projet>`.

Ces décisions remplacent les points correspondants restés ouverts dans §7 ; l'historique des questions est conservé ci-dessus.

**État au 2026-11-23 (session 8) :** décisions validées ; phases 0 et 1 terminées et validées sur le WP56. Voir `ETAT_ACTUEL.md` pour l'état réel du code, des compilations et des tests.

### 8.2 Suivi récent (sessions 30 à 35)

- **Session 30** : dépôt public publié au commit `7cca49c`, puis corrections faciales locales (faux positifs, recadrage, grand nombre de visages) compilées avec 118 tests. Aucune installation faute d'appareil.
- **Session 31** : phase 6 IA locale V1 codée (qualité, doublons, tags), 135 tests verts, APK debug produit mais non installé. Aucun modèle externe, réseau, permission ni suppression automatique.
- **Session 32** : phase 8 avancée sans téléphone : accessibilité TalkBack/cibles 48 dp, vignettes Coil bornées, robustesse de `AnalysisViewModel` et 9 tests JVM supplémentaires. Build final à 144 tests verts, APK debug de 128 959 495 octets non installé. Publié avec les sessions 30-35 sur `main` le 2026-11-30 ; aucune clé release. La validation matérielle reste requise avant de considérer la finition terminée.
- **Session 33** : lecteur vidéo local demandé par l'auteur sans téléphone. Media3 1.5.1 intégré (`VideoPlayerDialog.kt`) en remplacement du lecteur système : lecture/pause, progression, sauts ±10 s, retour et reprise de position après rotation ; `ACTION_VIEW` retiré de la galerie. Build à 144 tests verts, APK debug de 131 104 509 octets (755 entrées, classes Media3 vérifiées) non installé. Publié avec les sessions 30-35 sur `main` le 2026-11-30 ; aucune clé release ; lecture réelle validée ensuite en session 35 sur le WP56.
- **Session 34** : trois chantiers sans téléphone. **Catégories automatiques** (Vidéos, Images, Captures, Téléchargements, Récents, Favoris) calculées depuis l'index local, avec règles pures testables en JVM, filtre SQL optionnel `category`/`recentSince` sans migration Room, écran Albums doté d'une section « Catégories » et navigation `album?category=…`. **Lecteur vidéo enrichi** : vitesse, sourdine, masquage des barres système et messages d'erreur traduits. **Guide utilisateur** `GUIDE_UTILISATEUR.md`. Build `BUILD SUCCESSFUL in 6m 31s`, 152 tests verts sur 27 suites, APK debug de 131 247 757 octets (755 entrées, 20 dex, trois modèles intacts), non installé. Publié sur `main` le 2026-11-30 ; aucune clé release. Catégories et lecture réelle validées en session 35 sur le WP56 ; synthèse vocale TalkBack réelle et performances restent à mesurer. **Licences** : inventaire des dépendances transitives dans `THIRD_PARTY_LICENSES.md` §2.1. **CI** : `.github/workflows/ci.yml` (JDK 17, SDK Android, cache Gradle open source, `testDebugUnitTest assembleDebug`, artefacts de 7 jours, aucun secret), publié le 2026-11-30 ; **deux runs verts sur `e2c8f41` puis `86c92aa`**.

- **Session 35** : WP56 rebranché, APK debug de **131 247 757 octets** installé (`Success`) et lancé sur Android 15 / SDK 35. Catégories **Vidéos 723**, **Images 5112**, **Captures 316**, **Téléchargements 25**, **Récents 37** ouvertes avec puce et vignettes cohérentes ; **Favoris omis** faute de favori local. Lecteur vidéo vérifié de bout en bout : cycle de vitesse, sourdine, plein écran, sauts ±10 s, **AudioTrack en `state:started` à 48 kHz** (lecture réelle), libération propre à la fermeture, **`fatal_count=0`, aucune ANR**. TalkBack installé mais non activé ; performances et synthèse vocale non mesurées. **Publication GitHub sur `main` effectuée le 2026-11-30** ; aucune clé release.

- **Session 36** : optimisations RAM/CPU de faible risque, vérifiables sans appareil : `VirtualAlbumSummaries.kt` (catégories en un passage), `BitmapSampling.kt` (`sampleSizeFor` partagé), favori mis à jour sans recopier la liste et JSON coffre/corbeille lus une seule fois. Aucune permission, dépendance, réseau, modèle, clé release ni migration Room ; 7 nouveaux tests JVM. Build `BUILD SUCCESSFUL in 11m 41s`, **159 tests verts sur 29 suites**, APK debug de **131 249 451 octets** (755 entrées, 20 dex). `adb devices -l` vide : aucune validation matérielle revendiquée. Modifications **locales, non commitées ni poussées** ; publication soumise à un nouvel accord explicite.
