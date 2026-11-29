# Politique de confidentialité — Mosaïk

Mosaïk fonctionne **sans compte, sans cloud, sans publicité, sans télémétrie et sans rapport de plantage automatique**. Aucune photo, vidéo, visage, embedding, nom ni réglage n'est transmis à un service externe. Toutes les analyses d'images sont exécutées localement sur l'appareil.

## Permissions demandées

| Permission | Utilisation exacte |
| --- | --- |
| `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO` | Afficher et indexer les photos et vidéos du téléphone et de la carte microSD. |
| `READ_EXTERNAL_STORAGE` (Android ≤ 12), `WRITE_EXTERNAL_STORAGE` (Android ≤ 9) | Accès compatibilité pour les anciennes versions d'Android. |
| `ACCESS_MEDIA_LOCATION` | Uniquement lorsque l'utilisateur ouvre le panneau « Informations EXIF » ; aucune position en direct, aucune carte, aucun envoi. |
| `INTERNET` | **Uniquement** pour la socket TLS locale du transfert entre deux téléphones. Aucun appel réseau externe, aucun serveur, aucune mise à jour automatique. |

Aucune permission de caméra, de microphone, de contacts, de localisation en direct ni de notification n'est demandée. `MANAGE_EXTERNAL_STORAGE` n'est pas utilisé.

## Données stockées sur l'appareil

| Donnée | Emplacement | Protection |
| --- | --- | --- |
| Index des médias, favoris, albums, corbeille, coffre | Base Room chiffrée avec SQLCipher 4.9.0 (`mosaik_index.db`) | Phrase secrète aléatoire protégée par Android Keystore |
| Fichiers du coffre | Stockage privé de l'application | AES-256-GCM, clé dans Android Keystore |
| Visages et correspondances (`face_data.enc`) | Stockage privé de l'application | Chiffrement AES-GCM avec clé Keystore ; format inchangé lors de l'ajout de l'analyse incrémentale |
| Photos déjà analysées sans visage (`face_scanned.enc`) | Stockage privé de l'application | Chiffrement séparé, pour ne pas re-tester les mêmes photos |
| Paramètres (thème, analyse automatique, etc.) | DataStore privé | Stockage privé de l'application |
| Cache et aperçus du coffre | Stockage privé de l'application | Effacés au verrouillage du coffre |

Le bouton « Tout supprimer » de l'écran « Personnes » efface les données faciales et le suivi des photos analysées. La désinstallation supprime les données privées de l'application. Les sauvegardes exportées sont des fichiers choisis par l'utilisateur : l'application ne les gère pas après export.

## Données biométriques (visages)

Les vecteurs faciaux sont calculés localement par MediaPipe Tasks Vision et MobileFaceNet, puis chiffrés dans `face_data.enc`. Ils ne quittent jamais l'appareil, sauf **si l'utilisateur coche explicitement la catégorie « Personnes » lors d'une sauvegarde locale ou d'une migration**. Dans ce cas, le conteneur est chiffré avec le mot de passe choisi (sauvegarde) ou un mot de passe aléatoire éphémère transmis uniquement dans le canal TLS (migration). L'analyse n'est lancée que sur action de l'utilisateur, ou à l'ouverture de « Personnes » si l'option « Analyse automatique » a été activée (désactivée par défaut).

## Sauvegarde et migration locales

- Le mot de passe de sauvegarde est saisi par l'utilisateur, conservé en mémoire le temps de l'opération puis remis à zéro ; il n'est jamais écrit dans un fichier ni envoyé au réseau.
- Le conteneur `MOSAIKB1` utilise PBKDF2WithHmacSHA256 (120 000 itérations) et AES-256-GCM avec tag 128 bits.
- Le QR code de migration contient uniquement un identifiant de format, l'adresse IP, le port, une empreinte courte et un code à 6 chiffres : **ni SSID, ni mot de passe Wi-Fi, ni nonce**. Le mot de passe aléatoire de l'archive ne circule que dans le canal TLS déjà authentifié des deux côtés.
- Aucun fichier n'est supprimé sur le téléphone d'origine lors d'une migration ; les deux appareils confirment avant la fusion.

## Bibliothèques tierces

Les moteurs d'inférence (MediaPipe Tasks Vision, TensorFlow Lite) et ZXing s'exécutent localement. Aucun SDK analytique ni publicitaire n'est intégré. Les licences sont détaillées dans [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md).

## Signalements

Ne publiez jamais de données personnelles, de photos ou de visages dans une issue publique. Pour un problème de confidentialité, utilisez le signalement privé de vulnérabilité décrit dans [SECURITY.md](SECURITY.md).
