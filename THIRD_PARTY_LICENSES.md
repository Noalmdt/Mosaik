# THIRD_PARTY_LICENSES.md — Mosaïk

> Fichier préparé le 2026-11-23 et mis à jour le 2026-11-29 lors de la préparation de la publication GitHub (aucune publication effectuée).
> Statut : versions relevées dans `gradle/libs.versions.toml` ; licences vérifiées pour les modèles, SQLCipher, MediaPipe Tasks Vision et ZXing. Les dépendances AndroidX/Kotlin relèvent des artefacts officiels Apache-2.0. Une génération automatique de rapport de licences reste recommandée avant toute distribution binaire.

## 1. Licence du projet

- Code Mosaïk : **Apache License 2.0** (`LICENSE`, `NOTICE`).

## 2. Dépendances Android / Kotlin utilisées

Versions déclarées dans `gradle/libs.versions.toml` : AGP 8.6.1, Kotlin 2.0.21, KSP 2.0.21-1.0.28, Compose BOM 2025.03.01, SQLCipher 4.9.0, MediaPipe Tasks Vision 1.2.3, TensorFlow Lite 2.16.1, ZXing 3.5.3.

| Composant | Licence attendue | Vérification à faire |
| --- | --- | --- |
| Kotlin (stdlib) et Kotlin Coroutines 1.9.0 | Apache-2.0 | Confirmée à la résolution |
| Android Gradle Plugin 8.6.1, plugin Kotlin 2.0.21, KSP 2.0.21-1.0.28 | Apache-2.0 | Outils de build, non embarqués dans l'APK |
| AndroidX effectivement utilisé : Activity Compose, Fragment KTX, Core KTX, Lifecycle, Navigation Compose, Compose UI/Foundation/Material3, Room (runtime/ktx/paging + compiler), Paging, DataStore Preferences, Biometric, ExifInterface | Apache-2.0 | Confirmée à la résolution ; versions dans `gradle/libs.versions.toml` |
| Coil 2.6.0 | Apache-2.0 | Confirmée à la résolution |
| SQLCipher Community Edition (Zetetic LLC) | **BSD-style avec attribution obligatoire** | **Version 4.9.0 intégrée le 2026-11-25** (`net.zetetic:sqlcipher-android`, AAR 9 121 373 octets, classes `net.zetetic.database.sqlcipher.*`, vérifiées dans l'archive). Notice officielle reproduite ci-dessous |
| LiteRT (ex-TensorFlow Lite) | Apache-2.0 | Confirmée à la résolution |
| MediaPipe Tasks Vision (Face Detector, Face Landmarker) | **Apache-2.0** | **Vérifiée le 2026-11-23** : licence du dépôt officiel `google-ai-edge/mediapipe`, POM Google Maven de `tasks-vision` 1.2.3 (Apache-2.0, dépend de `tasks-core` 1.2.3 lui aussi Apache-2.0), et `minSdk 24` lu dans le manifeste de l'AAR (compatible avec notre `minSdk 26`) |
| Modèle `face_landmarker.task` (bundle MediaPipe Face Landmarker) | **Apache-2.0** | **Vérifiée le 2026-11-23** : fiche modèle `litert-community/MediaPipe-FaceLandmarker` sur Hugging Face (`license: apache-2.0`), fichier `face_landmarker.task` de 3 758 596 octets, SHA-256 `64184e229b263107bc2b804c6625db1341ff2bb731874b0bcc2fe6544e0bc9ff`, binaire identique à l'artifact officiel Google. **Limite importante** : la fiche indique explicitement que ce modèle fait de la géométrie faciale (478 points) et **pas** de la reconnaissance d'identité ; MobileFaceNet reste nécessaire pour les embeddings. |
| Modèle `blaze_face_full_range.tflite` (détecteur de groupe) | **Apache-2.0** | **Vérifiée le 2026-11-23** : fiche officielle `litert-community/MediaPipe-FaceDetector-BlazeFace-Full-Range` sur Hugging Face (`license: apache-2.0`, licence Apache 2.0 également indiquée dans la fiche modèle PDF amont). Fichier téléchargé depuis l'URL officielle Google `storage.googleapis.com/mediapipe-models/face_detector/blaze_face_full_range/float16/1/`, **1 083 786 octets**, SHA-256 `3698b18f063835bc609069ef052228fbe86d9c9a6dc8dcb7c7c2d69aed2b181b` (conforme à la valeur publiée). Entrée 192×192, détection multi-visages jusqu'à 10 visages. Ajouté car le détecteur intégré au Face Landmarker ne trouvait que 1–2 visages sur nos photos de groupe de 8 personnes. |
| MobileFaceNet (poids originaux) | **Apache-2.0** | **Vérifiée le 2026-11-23** : `LICENSE` du dépôt `foamliu/MobileFaceNet` consulté directement, texte intégral Apache License 2.0 |
| MobileFaceNet TFLite (Qualcomm AI Hub) | **Apache-2.0** | **Vérifiée le 2026-11-23** : fiche `qualcomm/MobileFaceNet` sur Hugging Face (`license: apache-2.0`), dérivée de `foamliu/MobileFaceNet`. Archive `mobile_facenet-tflite-float.zip` v0.67.0 ; fichier `mobile_facenet.tflite` de **3 988 392 octets**, SHA-256 `153e303d70dcefa0b5052c0a1719dde417eb6f48020cd13f5bdc6e39c48c59f7`. Entrées `img1` et `img2` (1×3×112×112, RGB, valeurs 0..1), sortie `embeddings` (2×128). Modèle de vérification par **paire** : le prototype fournira la même image deux fois. |
| ZXing Core (génération du QR de migration) | **Apache-2.0** | **Vérifiée le 2026-11-25** : version `3.5.3` confirmée comme dernière version sur Maven Central (`com.google.zxing:core`) et texte intégral Apache License 2.0 lu sur `https://raw.githubusercontent.com/zxing/zxing/master/LICENSE`. Uniquement utilisé pour **générer** un QR code ; aucun scan, aucune caméra, aucune permission supplémentaire |

> **Dépendances envisagées puis non retenues** : Hilt/Dagger, WorkManager, Media3 (ExoPlayer), Kotlinx Serialization et AndroidX Security Crypto ne figurent pas dans `gradle/libs.versions.toml` ni dans `app/build.gradle.kts`. Elles ne sont donc pas des composants du binaire Mosaïk 0.1.0 ; les raisons sont conservées dans `DECISIONS_TECHNIQUES.md`.

## 3. Modèles écartés (historique)

| Modèle | Raison |
| --- | --- |
| InsightFace / ArcFace `buffalo_l`, `antelopev2`, SCRFD | Poids officiellement **non commerciaux** ; licence commerciale payante |
| NNAPI | Déprécié depuis Android 15 |
| ML Kit / Firebase ML | SDK propriétaire, Firebase ML en cours d'arrêt |
| MobileCLIP (recherche sémantique) | Reportée hors V1 ; licences à vérifier si réintroduite |

## 4. Attribution SQLCipher (obligatoire — texte officiel reproduit)

Source : `https://raw.githubusercontent.com/sqlcipher/sqlcipher-android/master/LICENSE` (consulté le 2026-11-23, reconfirmé le 2026-11-25 pour l'artefact 4.9.0). La licence Community Edition impose la reproduction de cette notice **dans un emplacement accessible à l'utilisateur** (écran « À propos / Licences » de l'application et/ou documentation). Le POM Maven de `sqlcipher-android:4.9.0` renvoie également à `https://www.zetetic.net/sqlcipher/license/`.

```
Copyright (c) 2008-2023, ZETETIC LLC
All rights reserved.

Redistribution and use in source and binary forms, with or without
modification, are permitted provided that the following conditions are met:
    * Redistributions of source code must retain the above copyright
      notice, this list of conditions and the following disclaimer.
    * Redistributions in binary form must reproduce the above copyright
      notice, this list of conditions and the following disclaimer in the
      documentation and/or other materials provided with the distribution.
    * Neither the name of the ZETETIC LLC nor the
      names of its contributors may be used to endorse or promote products
      derived from this software without specific prior written permission.

THIS SOFTWARE IS PROVIDED BY ZETETIC LLC ''AS IS'' AND ANY
EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
DISCLAIMED. IN NO EVENT SHALL ZETETIC LLC BE LIABLE FOR ANY
DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
(INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
(INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
```

Composants FOSS dont dépend SQLCipher (avis officiel, `https://www.zetetic.net/sqlcipher/license/`, consulté le 2026-11-23) : SQLite (domaine public), SQLite Android Bindings (domaine public), LibTomCrypt (domaine public), OpenSSL (Apache-2.0 / double licence OpenSSL-SSLeay), curl/libcurl (licence MIT/X), Android AOSP (Apache-2.0), Unicode Data Files (Unicode Terms of Use), etc. Dans Mosaïk, la mention « SQLCipher Community Edition : licence BSD avec attribution (ZETETIC LLC) » est affichée dans **Réglages → Licences** ; le texte intégral de la notice est reproduit ci-dessus.

## 5. Règles de publication

- Aucune clé de signature (`.jks`, `.keystore`), aucun mot de passe, aucun jeton, aucune donnée faciale réelle ni média personnel ne doit être commité.
- Aucune publication n'a eu lieu à ce jour : elle nécessite un accord explicite, l'adresse du dépôt et les accès correspondants.
