# Rapport final — FUTO Keyboard 0.1.30 + Kirinki 0.3.0

- Clone public FUTO au commit `0246cbe2fb2f130a5dc475c508215760044dea20`, sept sous-modules à leurs commits exacts, Git LFS récupéré. Aucun compte GitHub, aucun push, aucune GitHub Action.
- Le patch local sans workflow passe `git apply --check` sur un checkout Git propre.
- JDK Temurin 17, Gradle 8.14.3 (SHA-256 officiel vérifié), SDK 35, Build Tools 35.0.0, NDK 28.2.13676358, CMake 3.22.1. Installation SDK vérifiée d'après les empreintes des archives officielles.
- Kirinki JNI ARM64 (C++/NDK) et moteur natif FUTO ARM64 compilés avec succès, séparément.
- 2/2 suites CTest du SDK C++ : réussite. Le test de chemin temporaire a été rendu portable (`TMPDIR`). Les fixtures WAV de parité et le modèle Kirinki-110M facultatifs ne sont pas disponibles ; tests correspondants ignorés.
- 38 tests JUnit JVM (SDK et intégration), dont une suite de 19 vérifications de l'importateur : réussite. Exécutés avec le véritable compilateur Kotlin 2.1.0 et les sources Android, sur la JVM hôte, pas sur un téléphone.
- Import réel du ZIP et du KBIN officiels : réussite, fichier corrompu rejeté, installation précédente conservée. SHA-256 exact vérifié pour les deux formats.
- 2 dictées françaises de synthèse sur les véritables poids : réussite de l'inférence. La première comporte une faute « dictée » → « dicter » ; la seconde est exacte et détecte automatiquement le français sur deux fenêtres. Les temps CPU hôte ne sont pas des mesures de performances du Pixel.
- Compilation intégrale locale Gradle réussie : `BUILD SUCCESSFUL in 30m 6s`, 105 tâches exécutées, y compris la compilation CMake des deux runtimes et l'assemblage `assembleStableDebug`. Aucun GitHub Actions.
- Tests Gradle Android JVM : 32 tests SDK + 6 tests intégration, 38 au total, 0 échec, 0 erreur, 0 ignoré. La suite d'intégration inclut les 19 vérifications détaillées de l'importateur.
- APK `FUTO-Kirinki-0.1.30-arm64-debug.apk` : 139 779 514 octets, package `org.futo.inputmethod.latin.kirinki`, versionCode 103000, versionName 0.1.30-kirinki.1, minSDK 26, targetSDK 35. Signature de test personnelle (v2/v3) vérifiée et ZIP aligné. ARM64 uniquement, toutes les bibliothèques ELF ont un alignement PT_LOAD de 16 Kio, permission Internet absente, classes et bibliothèque Kirinki présentes, poids du modèle absents.
- SHA-256 : `d5fa1be1568822fd1ca5da4d6638e5fb6731c922ec51ab5585c1a5739182f555`.
- Le paquet a été signé séparément avec une clé de test unique et non avec la clé de debug partagée de FUTO. Une compilation avec une autre clé ne pourra pas être installée comme mise à jour sans désinstallation.
- Aucun test d'installation, de microphone ou de clavier sur un Pixel réel n'a été effectué. Ce sont des tests hôte et des vérifications statiques du paquet, pas une garantie d'absence de défauts sur l'appareil.
