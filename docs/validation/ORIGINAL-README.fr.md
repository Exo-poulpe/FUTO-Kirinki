# FUTO Keyboard 0.1.30 — modification personnelle Kirinki-Global

**Ce dépôt a été modifié.** Il ne s'agit pas d'une version officielle de FUTO
ou Feanor Labs. Les mentions et fonctions de paiement FUTO sont conservées,
de même que sa licence Source First 1.1-kb. Le SDK Kirinki 0.3.0 est intégré
sous sa licence Apache 2.0 (voir `third_party/kirinki/LICENSE` et `NOTICE`).

## Fonctionnement
- Le bouton micro du clavier passe par le backend Kirinki et non le moteur
  Whisper. Le moteur de prédiction de frappe/LLM FUTO est laissé intact.
- Le modèle n'est pas dans l'APK et aucun téléchargement n'est lancé par
  l'application. Ajouter le ZIP officiel ou son KBIN extrait dans
  Paramètres > Saisie vocale > Kirinki-Global > Sélectionner le modèle local.
- Téléchargement officiel :
  https://huggingface.co/FeanorLabs/Kirinki-Global/resolve/main/portable/kirinki-global-v1.zip
- Les deux formats acceptés sont le ZIP exact de 133 233 274 octets et
  le KBIN exact de 138 551 104 octets. L'import vérifie les SHA-256 du SDK
  et l'intégrité interne du KBIN avant le remplacement atomique. Le fichier
  Safetensors n'est pas compatible avec ce runtime.
- Français forcé pour un clavier français seul (y compris fr-CH). Quand
  plusieurs langues prises en charge sont actives, autodétection.
- Mode nettoyé par défaut, mode fidèle disponible. Sortie après la fin de
  la parole; pas de streaming token par token. Le micro/VAD/Bluetooth sont
  issus de FUTO. Maximum 30 secondes sans dictée longue, 5 minutes avec.
- Dictionnaire vocal personnel et filtre de symboles spécifiques à Whisper
  non pris en charge; les fonctions de clavier/dictionnaire non vocal sont
  conservées. Le code Whisper historique reste dans le dépôt mais n'est
  plus invoqué par le chemin de dictée intégré.
- App ID distinct : `org.futo.inputmethod.latin.kirinki`. ARM64 uniquement
  (Pixel 10 Pro), Android 8/API 26+; pas d'écrasement du FUTO officiel.
  Version de test signée debug : ne pas utiliser pour une distribution publique
  de production; conserver une signature propre pour les futures mises à jour.

## Compilation locale (sans GitHub Actions)
Le patch s'applique au commit FUTO 0.1.30 `0246cbe2fb2f130a5dc475c508215760044dea20`.
Un clone public suffit, aucun compte ne doit être connecté. Récupérer les sous-modules
originaux ainsi que leurs fichiers Git LFS. Prévoir JDK 17+, Gradle 8.14.3,
Android SDK 35, Build Tools 35.0.0, NDK 28.2.13676358 et CMake 3.22.1.
Sur une machine Android configurée, utiliser :

```bash
git clone --branch 0.1.30 --recurse-submodules https://github.com/futo-org/android-keyboard.git
cd android-keyboard
git submodule update --init --recursive
git submodule foreach --recursive git lfs pull
git apply /chemin/futo-kirinki-0.1.30-local.patch
VERSION_CODE=103000 VERSION_NAME=0.1.30-kirinki.1 ./gradlew \
  :voiceinput-shared:testDebugUnitTest :kirinki-android:testDebugUnitTest :assembleStableDebug
```

L'APK debug est produit sous `build/outputs/apk/stable/debug/` en cas de succès.
Les tests hôte ne remplacent pas un essai sur le Pixel 10 Pro.
