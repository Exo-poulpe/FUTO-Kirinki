# FUTO Keyboard — Kirinki-Global

**An unofficial, modified build of FUTO Keyboard 0.1.30 with native, fully on-device Kirinki-Global voice input.** Initially built for French dictation and typing on a Google Pixel 10 Pro, while retaining the FUTO keyboard experience.

> This is a personal, non-commercial fork of [FUTO Keyboard](https://github.com/futo-org/android-keyboard), not an official product of FUTO or Feanor Labs. The voice recognition backend has been modified. Original FUTO licensing, copyright notices, and payment functionality are retained.

## Quick start

Three downloads, two imports, and no account or cloud transcription service required.

| Download | File to select | Purpose |
| --- | --- | --- |
| **APK** — open this repository's **Releases** page | `FUTO-Kirinki-0.1.30-arm64-debug.apk` | Install the modified keyboard |
| **Voice model** — [Kirinki-Global on Hugging Face](https://huggingface.co/FeanorLabs/Kirinki-Global) · [Download Android ZIP](https://huggingface.co/FeanorLabs/Kirinki-Global/resolve/main/portable/kirinki-global-v1.zip) | `kirinki-global-v1.zip` | Offline speech recognition |
| **French typing dictionary** — [AOSP Dictionary Tools](https://github.com/gildas-le-drogoff/aosp-dictionary-tools) · [Download main_fr.dict](https://raw.githubusercontent.com/gildas-le-drogoff/aosp-dictionary-tools/main/main_fr.dict) | `main_fr.dict` | Improved French typing suggestions and autocorrection |

### 1. Install and enable the keyboard

- Requirements: **Android 8.0 (API 26) or later**, on a **64-bit ARM (`arm64-v8a`)** device. Tested by the project user on a Google Pixel 10 Pro. This build is not intended for 32-bit ARM or x86 devices.
- Download the APK from Releases and open it on your Android device. If Android asks, allow the file manager or browser to install this APK from an external source. You can revoke that permission afterwards.
- Open **FUTO Keyboard – Kirinki (modified)**, follow the keyboard setup instructions, enable it in Android's on-screen keyboard settings, and select it as your input method. Allow microphone access when prompted if you want voice input.
- The application ID is `org.futo.inputmethod.latin.kirinki`. It can coexist with the official FUTO Keyboard (`org.futo.inputmethod.latin`) without replacing its app or settings.

**Experimental build:** the supplied APK is a signed debug build, not a production release. Install only if you trust this project and the release's published checksum. Keep your existing keyboard enabled as a fallback.

### 2. Import Kirinki-Global for voice dictation

Go to the [official model repository](https://huggingface.co/FeanorLabs/Kirinki-Global), open **Files and versions → portable**, and download [**`kirinki-global-v1.zip`**](https://huggingface.co/FeanorLabs/Kirinki-Global/resolve/main/portable/kirinki-global-v1.zip) (133,233,274 bytes, approximately 133 MB).

**Do not download `model.safetensors` or the `coreml/` ZIP for this Android build.** Safetensors is for Transformers and the Core ML package targets Apple devices. This integration needs the portable native KBIN model format.

1. Open the modified keyboard's settings.
2. Go to **Voice Input → Kirinki-Global → Select local model**.
3. Select the downloaded ZIP directly. Alternatively, extract the original ZIP and select its `kirinki-global-v1.kbin` file (138,551,104 bytes). Import **one** of the two formats, not both.
4. Wait until **Verified offline voice model installed** is displayed. The app copies and verifies the model in private app storage. Keep a few hundred MB of free space while importing, especially when replacing an existing model.
5. Open any text field, switch to this keyboard, press the microphone, and speak. The transcription is inserted when the utterance finishes.

The model does **not** ship inside the APK and the app does not download it for you. The APK's local import verifies the ZIP/KBIN size and pinned SHA-256, checks KBIN integrity, and only replaces the previous model after successful verification. A failed or interrupted import preserves the previous valid model.

**Model updates:** this release uses the Kirinki 0.3.0 SDK with the exact Global v1 portable bundle. The Hugging Face repository is the source of truth for newer models, but a new or renamed model is **not automatically compatible**. If the current download changes, obtain the [original verified ZIP from the pinned revision](https://huggingface.co/FeanorLabs/Kirinki-Global/resolve/89ee3f888432076d31830bc5373405cdd62b317a/portable/kirinki-global-v1.zip). A future bundle requires an SDK/installer compatibility update and verification before it will be accepted.

### 3. Import the recommended French dictionary

Voice recognition and keyboard autocorrection are separate. This project was initially optimized for French, including French (Switzerland). For typing, we recommend Gildas Le Drogoff's community-maintained [AOSP Dictionary Tools](https://github.com/gildas-le-drogoff/aosp-dictionary-tools) French binary dictionary, built from contemporary language corpora with word frequencies and bigrams.

1. Download [**`main_fr.dict`**](https://raw.githubusercontent.com/gildas-le-drogoff/aosp-dictionary-tools/main/main_fr.dict) from that project. The [file's GitHub page](https://github.com/gildas-le-drogoff/aosp-dictionary-tools/blob/main/main_fr.dict) also offers a raw download button.
2. Open **Languages & Models** in the modified keyboard settings. Add your preferred French language/layout if it is not already configured.
3. Tap **Dictionary** for the French language, then **Import** or **Replace**. Alternatively, use **Languages & Models → Import resource file**.
4. Select `main_fr.dict` and confirm its association with your French language. Enable autocorrection/suggestions in the keyboard's typing settings if needed.

**Use the compiled `.dict` file**, not the text `.combined` wordlist or a `.combined.gz` archive. Simply renaming a wordlist does not convert it. The recommended file is AOSP binary format v202; the checked snapshot contains 295,839 words and 538,014 bigrams. These counts are not an autocorrection accuracy benchmark. French spelling quality may vary with the chosen dictionary, settings, language mixture, and personal vocabulary.

The dictionary comes from an independent project. It can be replaced without recompiling the APK or changing the voice model. Its upstream link may provide an updated dictionary in the future. Other AOSP-compatible dictionaries can be used as well.

## What changed

- Replaced the active built-in Whisper-based **speech-to-text inference path** with the native [Kirinki SDK (v0.3.0)](https://github.com/Feanor-Labs/kirinki/tree/v0.3.0) and `Kirinki-Global` portable weights; the integrated microphone, VAD (voice activity detection), Bluetooth handling and keyboard UI remain based on FUTO.
- Added a dedicated local model picker, validation and atomic model replacement. The compiled APK does not request Android's `INTERNET` permission. Model downloads are performed manually outside the app.
- A single supported keyboard language is passed to Kirinki explicitly; when multiple supported languages are enabled, the backend uses automatic language detection. Kirinki-Global supports English, Spanish, French, German, Italian, Portuguese, Polish, Chinese, Japanese, Korean, Arabic and Vietnamese.
- Clean dictation is enabled by default (removes some fillers and immediate repetitions). Disable **Clean dictation** in Voice Input settings for more verbatim transcription. Transcription is returned after recording, not streamed token by token. Recording is limited to 30 seconds by default or up to 5 minutes with long dictation enabled.
- The **typing prediction, text LLM and dictionaries remain FUTO's original systems**; this is not a replacement of every inference engine in FUTO. Some legacy Whisper code/assets remain in the source and build, but are not invoked by the modified integrated voice-input path.
- Whisper-specific personal voice vocabulary and symbol suppression are not supported by the Kirinki backend. The ordinary personal typing dictionary is unaffected.

## Build from source

Source baseline: [FUTO Keyboard 0.1.30, commit `0246cbe2fb2f130a5dc475c508215760044dea20`](https://github.com/futo-org/android-keyboard/tree/0246cbe2fb2f130a5dc475c508215760044dea20). Kirinki Android/Kotlin and C++ sources are vendored in [`third_party/kirinki`](third_party/kirinki/). The original integration patch is in [`docs/upstream-integration.patch`](docs/upstream-integration.patch) for maintainers who prefer applying the changes to a real upstream Git fork (see [publishing guide](docs/PUBLISHING.md)).

Install Git, Git LFS, Python 3, curl, JDK 17, Android SDK Platform 35, Build Tools 35.0.0, NDK `28.2.13676358`, and CMake `3.22.1`. The repository uses its Gradle 8.14.3 wrapper; an Android Studio/SDK installation with the paths configured is recommended. No GitHub Actions or authenticated GitHub account is required for the build itself.

### From a Git clone of the published repository

```sh
git clone --recurse-submodules <your-repository-url>
cd <your-repository-directory>
python3 tools/prepare_checkout.py dependencies
```

The script verifies the seven original upstream submodule commits, fetches their Git LFS resources and restores FUTO's already-public development keystore locally (only for building; it is intentionally excluded from the source ZIP and Git). Network access to the original public dependency sites and Gradle/Maven repositories is required at build time.

### From the source ZIP

Extract the project, then run these commands in its root (where `build.gradle` is located). A ZIP does not preserve Git's special submodule index entries, so register the original pinned gitlinks first:

```sh
git init -b main
git add .
python3 tools/prepare_checkout.py register
python3 tools/prepare_checkout.py dependencies
```

`register` does not download files, make a commit or push anything. It stages the same seven submodule references as the upstream revision. Do not `git add` downloaded dependency contents as regular files. If you want to publish the source, commit the staged tree with the registered links; follow [the publishing guide](docs/PUBLISHING.md).

### Compile and test locally

With the Android SDK configured (e.g. using `ANDROID_HOME` or local `local.properties`), run:

```sh
VERSION_CODE=103000 VERSION_NAME=0.1.30-kirinki.1 ./gradlew \
  :voiceinput-shared:testDebugUnitTest \
  :kirinki-android:testDebugUnitTest \
  :assembleStableDebug
```

On Windows, set the two environment variables in your shell and use `gradlew.bat`. The built debug APK will be under `build/outputs/apk/stable/debug/`. New local builds are not byte-identical to the provided signed APK and will use a different signing certificate unless explicitly signed with the original signer.

### Test evidence

The original local compilation completed 105 Gradle tasks, with 38 JVM tests passing (32 SDK and 6 integration tests), including 19 detailed importer checks within the integration test. The original native host run passed both CTest suites. The real model ZIP and KBIN were imported successfully, with corrupted input rejected and the previous valid model retained. Two synthetic French voice-inference samples ran using the actual model. Original build evidence is under [`docs/validation/`](docs/validation/).

The supplied APK was independently matched by SHA-256 to the recorded successful build and was installed and used on a Pixel 10 Pro by the project user, who reported working voice input and dictionary import. This is not a device-wide compatibility, speed or word-error-rate benchmark. The ZIP has been reconstructed by applying the original tested source patch at the pinned commit; the preparation scripts and documentation are new. A fresh full Gradle rebuild of this repackaging was not performed.

## Release integrity & signing

The distributed APK is the **unchanged experimental APK tested on the Pixel 10 Pro**, not a newly built or re-signed file. Version `0.1.30-kirinki.1` (`versionCode 103000`), ARM64 only; min SDK 26, target SDK 35.

| File | SHA-256 |
| --- | --- |
| `FUTO-Kirinki-0.1.30-arm64-debug.apk` | `d5fa1be1568822fd1ca5da4d6638e5fb6731c922ec51ab5585c1a5739182f555` |
| `kirinki-global-v1.zip` | `ac0e9efac7337aac28cd6973a9b3bb8741a36a7e578417e9153ed451063d39e9` |
| `kirinki-global-v1.kbin` (inside the ZIP) | `d306e155b15787e1377e360eee16c978c4688ed9dd666cf6cd9229a87d32049e` |
| `main_fr.dict` (tested upstream snapshot; later versions can differ) | `9698a46e36ccc2b43f3bdc69c1301015b9eba8f31cb6f527622f31f21922b1dc` |

The APK's original verification report records v2/v3 APK signatures and signer certificate SHA-256 `9901237d5342d7c16d78a9f9880393844c4f0ebb1576a5ef23433be07f51ce61`. It uses a separate test signer, **not FUTO's official signer or the public upstream development key**. That private signing key is not included here. If the original private signer is unavailable, a future APK signed with a different key cannot update this app in place; back up your settings if possible, uninstall the experimental package, then install the correctly signed build and reimport resources. Keep your own future production signing key private and backed up.

## License and credits

- **FUTO Keyboard** — [upstream project](https://github.com/futo-org/android-keyboard), [FUTO Source First License 1.1-kb](LICENSE.md) and [NOTICE](NOTICE). Source-available under its terms (including free, non-commercial redistribution and preservation of payment functionality and notices); do not relabel the entire project as Apache/MIT or OSI open-source. This project is unofficial and FUTO does not provide support for this modified build.
- **Kirinki SDK and Kirinki-Global** — [Feanor Labs SDK](https://github.com/Feanor-Labs/kirinki), [Hugging Face model page](https://huggingface.co/FeanorLabs/Kirinki-Global), Apache-2.0; SDK [LICENSE](third_party/kirinki/LICENSE) and [NOTICE](third_party/kirinki/NOTICE). The model weights are intentionally not redistributed here.
- **French dictionary** — [Gildas Le Drogoff / AOSP Dictionary Tools](https://github.com/gildas-le-drogoff/aosp-dictionary-tools); see upstream for the data sources and licensing. The dictionary file is not redistributed in the source archive or APK.

Other upstream submodules and assets retain their own licenses and attribution. The APK is supplied for non-commercial experimental testing only, without warranty. Report issues specific to this fork to this repository's maintainer, not to the upstream FUTO or Feanor Labs issue trackers.
