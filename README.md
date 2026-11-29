# Mosaïk

**Votre univers, en images.**

Mosaïk est une galerie photo et vidéo Android **100 % locale**, gratuite, sans compte, sans publicité et sans télémétrie. Les visages, les fichiers du coffre et les sauvegardes sont traités et chiffrés sur l'appareil. Aucune photo, aucun visage et aucune donnée personnelle ne sont envoyés à un serveur.

> **Statut (29 novembre 2026)** : projet en développement actif, version **0.1.0**. Seuls des APK **debug** sont produits pour l'instant ; aucune clé de signature release n'a été générée et aucune version publique n'a été diffusée.

- **Origine :** application **conçue et développée avec l'assistance d'une intelligence artificielle** (agent OpenCode), parce qu'il en avait besoin, puis relue, testée et partiellement validée sur appareil par l'auteur avant publication. Voir la section [Origine](#origine).

## Origine

Mosaïk est né d'un besoin concret : une galerie Android gratuite, hors ligne et sans compte, qui redonne à l'utilisateur le contrôle total de ses photos, de ses visages et de ses données, sans cloud ni télémétrie. Le projet a été **conçu et développé avec l'assistance d'une intelligence artificielle** (agent OpenCode). Le code a ensuite été relu, compilé et testé (**111 tests JVM verts**), puis partiellement validé sur matériel réel (Oukitel WP56) par l'auteur avant publication. Aucune fonctionnalité n'est présentée comme terminée sans avoir été réellement exécutée et vérifiée ; les limites restantes sont indiquées ci-dessous et dans `ETAT_ACTUEL.md`.

Contrairement à OpenCode Boost, Mosaïk **embarque des modèles d'IA locaux** (MediaPipe Tasks Vision et MobileFaceNet) : ils servent uniquement à détecter et regrouper les visages sur l'appareil. Aucun modèle n'est téléchargé à l'exécution, aucun appel à un service externe n'est effectué et aucune donnée biométrique ne quitte le téléphone. Détails dans [PRIVACY.md](PRIVACY.md).

## Fonctionnalités disponibles

- **Galerie** : chronologie jour/mois/année, vignettes, sélection multiple, partage, export via Android (SAF), favoris, recherche par nom/date/dossier, albums par dossier.
- **Visionneuse** : plein écran et panneau d'informations EXIF, avec position GPS uniquement si elle est déjà présente dans le fichier.
- **Éditeur V1** : rotation, symétrie, recadrage, filtres, annuler/rétablir ; l'original n'est jamais écrasé, l'export est une copie JPEG ou PNG.
- **Corbeille applicative** : déplacement, restauration avec contrôle d'intégrité, suppression définitive après confirmation explicite.
- **Coffre médias** : fichiers chiffrés en AES-256-GCM avec clé Android Keystore, index chiffré avec SQLCipher, ouverture par PIN/biométrie, `FLAG_SECURE` et verrouillage automatique.
- **Personnes** : détection et regroupement des visages **sur l'appareil**, nommage/fusion/correction, analyse des photos non encore testées via un bouton unique. L'option « Analyse automatique » est **désactivée par défaut** et ne s'exécute qu'à l'ouverture de « Personnes ». Les données faciales restent chiffrées dans le stockage privé.
- **Sauvegarde/restauration locale** : conteneur chiffré par un mot de passe choisi par l'utilisateur, catégories sélectionnables, manifeste et contrôle SHA-256. Le mot de passe n'est jamais stocké par l'application.
- **Migration locale** : transfert entre deux téléphones sur le même Wi-Fi, avec QR code, code de jumelage à 6 chiffres et TLS mutuel. Le QR ne contient ni SSID ni mot de passe Wi-Fi ; l'ancien téléphone ne supprime rien.
- **Apparence** : thèmes Système, Clair et Sombre. Icône vectorielle adaptive.

## Limites connues

- Lecteur vidéo intégré prévu mais non livré dans cette version.
- Migration réelle entre deux appareils pas encore validée (un seul appareil de test disponible).
- USB OTG non testé (aucune clé disponible).
- Recherche sémantique, souvenirs automatiques et explorateur de fichiers reportés.
- Aucune version release signée : ne pas considérer l'APK debug comme une distribution publique.

## Prérequis et compilation

- JDK 17
- Android SDK avec les API 35 (compileSdk/targetSdk) et les outils de build installés
- Gradle wrapper fourni dans le dépôt (`gradlew` / `gradlew.bat`)

```powershell
$env:JAVA_HOME = 'C:\chemin\vers\jdk-17'
.\gradlew.bat assembleDebug testDebugUnitTest --no-daemon
```

L'APK se trouve dans `app\build\outputs\apk\debug\app-debug.apk` et peut être installé avec :

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

La suite JVM compte **111 tests, 0 échec** au 29 novembre 2026. Android minSdk est 26 (Android 8).

## Confidentialité et sécurité

Aucun compte, aucun cloud, aucune publicité, aucune télémétrie, aucun rapport de plantage automatique. La reconnaissance faciale et le chiffrement sont entièrement locaux. Voir [PRIVACY.md](PRIVACY.md) pour le détail des données et des permissions, et [SECURITY.md](SECURITY.md) pour signaler une vulnérabilité.

## Licence

Mosaïk est distribué sous **Apache License 2.0** (`LICENSE`, `NOTICE`). Les bibliothèques et modèles tiers sont listés dans [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md), avec la notice attribuée à SQLCipher Community Edition (Zetetic LLC).

## Documentation de suivi

Les fichiers `CONTEXTE_PROJET.md`, `DECISIONS_TECHNIQUES.md`, `ETAT_ACTUEL.md`, `FEUILLE_DE_ROUTE.md`, `JOURNAL_DEVELOPPEMENT.md` et `PROCHAINES_ETAPES.md` sont des **journaux de développement internes** : ils conservent l'historique des décisions, des sessions de test et de l'état d'avancement. Ils ne décrivent pas nécessairement une fonctionnalité terminée : se référer à la section « Statut » ci-dessus et à `ETAT_ACTUEL.md` pour distinguer « prévu », « codé », « testé » et « validé ». Les valeurs `<mot-de-passe-fictif>` et `<mot-de-passe-fictif-incorrect>` qui y figurent sont des exemples, jamais des secrets réels. La procédure de clé release est dans `release\README.md`.

## Contribution

Voir [CONTRIBUTING.md](CONTRIBUTING.md) et [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md).
