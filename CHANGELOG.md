# Changelog — Mosaïk

Format : [Keep a Changelog](https://keepachangelog.com/fr/1.1.0/). Les versions suivent un numéro simple `0.x.y` tant que le projet n'est pas publié.

## [Non publié]

- Préparation de la publication GitHub : documentation publique, finalisation de la notice Apache 2.0 et vérification de l'absence de secrets.
- Aucune version release signée n'est encore produite.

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
- Lecteur vidéo intégré, recherche sémantique et souvenirs automatiques reportés.
- Aucune clé de signature release : uniquement des APK debug.
