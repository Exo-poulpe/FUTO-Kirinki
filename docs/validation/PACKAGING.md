# Source archive packaging checks

The original local-build evidence in this directory was supplied together with the tested APK. The source tree was recovered from the exact upstream FUTO commit and the original integration patch was applied; the old French readme is archived separately. The upstream licence and NOTICE are byte-identical to the originals. The historical CTest log's ephemeral local workspace path was replaced with a placeholder for publication; its test outcomes are unchanged.

Checks performed during repackaging:

- APK SHA-256 and byte length matched the original build report; APK ZIP entry CRC verification passed. The APK has not been rebuilt, modified or re-signed.
- Portable official model ZIP and extracted KBIN SHA-256 matched the pinned installer constants; model ZIP entry CRC verification passed. The supplied French dictionary's SHA-256 matched the independently retrieved upstream binary snapshot.
- The original source patch applied cleanly to the commit-pinned upstream archive. A reverse patch check passed for the recovered runtime source, excluding the old French README (now archived in this directory).
- The source snapshot was staged and committed into a temporary local Git repository; all upstream tracked paths were present apart from the intentionally excluded public upstream development keystore. Exactly seven gitlinks matched the pinned commits in the upstream Git tree. `git fsck` reported no error.
- The source ZIP was extracted into a fresh directory, then the documented `git init`, `git add .`, `prepare_checkout.py register`, and local `git commit` sequence was run successfully. A second registration was idempotent. `git submodule status` listed the expected seven uninitialized pinned modules.
- The public upstream development keystore retrieval helper was separately tested against its pinned SHA-256; repeated retrieval was idempotent and the downloaded file was ignored by Git. The original APK signing key is not included or needed to publish the unchanged test APK.
- The source ZIP passed ZIP CRC and structure checks. No private/local signing material, APK, Kirinki weights, or ordinary Git file exceeding 100 MiB is included. No GitHub Actions workflows are included.

Scope: no fresh Android Gradle compilation or full dependency download was performed during this packaging step; the original successful Gradle and native-test logs are provided. No live GitHub repository was created or pushed. The Pixel 10 Pro success is the project user's reported real-device test.
