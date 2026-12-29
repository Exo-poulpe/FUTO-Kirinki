package org.futo.voiceinput.shared.kirinki;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.EOFException;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Installs the documented official Kirinki-Global portable archive from a user
 * selected stream. No networking; no model parsing by native code before
 * verification. Use a private app-owned directory and run off the UI thread.
 *
 * The production constructor accepts ONLY the pinned official ZIP or raw KBIN.
 * A package-private constructor permits synthetic archive fixtures in tests.
 * Requires Android API 26+ for atomic NIO moves. Caller owns the input stream.
 */
public final class KirinkiModelInstaller {
    public static final String MODEL_FILENAME = "kirinki-global-v1.kbin";
    public static final String MODEL_ARCHIVE = "kirinki-global-v1.zip";
    public static final String OFFICIAL_ARCHIVE_SHA256 =
        "ac0e9efac7337aac28cd6973a9b3bb8741a36a7e578417e9153ed451063d39e9";
    private static final int HEADER_SIZE = 128;
    private static final int HASH_OFFSET = 0x60;
    private static final int BUFFER_SIZE = 64 * 1024;
    private final byte[] expectedArchiveDigest;
    public static final String OFFICIAL_KBIN_SHA256 =
        "d306e155b15787e1377e360eee16c978c4688ed9dd666cf6cd9229a87d32049e";
    public static final long OFFICIAL_ARCHIVE_BYTES = 133_233_274L;
    public static final long OFFICIAL_KBIN_BYTES = 138_551_104L;
    private final byte[] expectedModelDigest;
    private final long expectedArchiveBytes;
    private final long expectedModelBytes;

    public KirinkiModelInstaller() {
        this(OFFICIAL_ARCHIVE_SHA256, OFFICIAL_KBIN_SHA256, OFFICIAL_ARCHIVE_BYTES, OFFICIAL_KBIN_BYTES);
    }

    KirinkiModelInstaller(String archiveHex, String modelHex, long archiveBytes, long modelBytes) {
        if (archiveBytes < 1 || modelBytes < HEADER_SIZE)
            throw new IllegalArgumentException("Invalid size limits");
        this.expectedArchiveDigest = fromHex(archiveHex);
        this.expectedModelDigest = fromHex(modelHex);
        this.expectedArchiveBytes = archiveBytes;
        this.expectedModelBytes = modelBytes;
    }

    public static boolean isModelInstalled(File directory) {
        File model = new File(directory, MODEL_FILENAME);
        return model.isFile() && model.length() == OFFICIAL_KBIN_BYTES;
    }

    /**
     * Verify selected archive or raw model and place it in a staging file. Atomically replace the
     * last valid model only after all verification succeeds. Never use externally
     * provided entry names to choose an output path.
     */
    public synchronized File install(InputStream selected, File privateDirectory) throws IOException {
        if (selected == null || privateDirectory == null) throw new NullPointerException();
        Path directory = privateDirectory.toPath();
        Files.createDirectories(directory);
        Path archive = null;
        Path staged = null;
        try {
            archive = Files.createTempFile(directory, ".kirinki-", ".zip.part");
            staged = Files.createTempFile(directory, ".kirinki-", ".kbin.part");

            MessageDigest digest = sha256();
            long selectedSize;
            try (OutputStream out = new BufferedOutputStream(Files.newOutputStream(archive))) {
                selectedSize = copyBounded(selected, out, Math.max(expectedArchiveBytes, expectedModelBytes), digest);
            }
            byte[] selectedDigest = digest.digest();
            if (selectedSize == expectedArchiveBytes && MessageDigest.isEqual(expectedArchiveDigest, selectedDigest)) {
                extractOneModel(archive, staged);
            } else if (selectedSize == expectedModelBytes && MessageDigest.isEqual(expectedModelDigest, selectedDigest)) {
                Files.move(archive, staged, StandardCopyOption.REPLACE_EXISTING);
            } else {
                throw new IOException("INVALID_MODEL_DIGEST");
            }
            if (Files.size(staged) != expectedModelBytes)
                throw new IOException("INVALID_MODEL_SIZE");
            MessageDigest modelDigest = sha256();
            try (InputStream verified = new BufferedInputStream(Files.newInputStream(staged))) {
                copyBounded(verified, new OutputStream() {
                    @Override public void write(int b) { }
                    @Override public void write(byte[] b, int off, int len) { }
                }, expectedModelBytes, modelDigest);
            }
            if (!MessageDigest.isEqual(expectedModelDigest, modelDigest.digest()))
                throw new IOException("INVALID_MODEL_DIGEST");
            verifyGlobalModel(staged);
            // Sync the staged model before flipping the installed file.
            try (FileOutputStream sync = new FileOutputStream(staged.toFile(), true)) {
                sync.getFD().sync();
            }
            Path destination = directory.resolve(MODEL_FILENAME);
            Files.move(staged, destination, StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING);
            return destination.toFile();
        } finally {
            // Staging cleanup must not obscure the original installation result.
            deleteQuietly(staged);
            deleteQuietly(archive);
        }
    }

    /** Check that the authenticated ZIP contains one and only one model. */
    private void extractOneModel(Path archive, Path staged) throws IOException {
        boolean found = false;
        int entryCount = 0;
        try (ZipInputStream in = new ZipInputStream(
                new BufferedInputStream(Files.newInputStream(archive)))) {
            ZipEntry entry;
            while ((entry = in.getNextEntry()) != null) {
                if (++entryCount > 8) throw new IOException("Archive trop complexe.");
                String name = entry.getName();
                if (!isSafeName(name)) throw new IOException("Chemin ZIP interdit.");
                if (entry.isDirectory()) {
                    if (entry.getSize() > 0 || in.read() != -1)
                        throw new IOException("Entrée de dossier ZIP non vide.");
                    in.closeEntry();
                    continue;
                }
                // Allow a safe folder prefix, but always extract to our fixed path.
                String basename = name.substring(name.lastIndexOf('/') + 1);
                if (found || !MODEL_FILENAME.equals(basename))
                    throw new IOException("Le ZIP doit contenir uniquement Kirinki-Global.");
                long statedSize = entry.getSize();
                if (statedSize > expectedModelBytes)
                    throw new IOException("Modèle trop volumineux.");
                long actual;
                try (OutputStream out = new BufferedOutputStream(Files.newOutputStream(staged))) {
                    actual = copyBounded(in, out, expectedModelBytes, null);
                }
                if (statedSize >= 0 && statedSize != actual)
                    throw new IOException("Taille du modèle incorrecte.");
                in.closeEntry();
                found = true;
            }
        }
        if (!found) throw new IOException("Modèle Kirinki-Global absent du ZIP.");
    }

    private static boolean isSafeName(String name) {
        if (name == null || name.isEmpty() || name.startsWith("/")
                || name.indexOf('\\') >= 0 || name.indexOf(':') >= 0
                || name.indexOf('\0') >= 0) return false;
        String normalized = name.endsWith("/") ? name.substring(0, name.length()-1) : name;
        if (normalized.isEmpty()) return false;
        for (String part : normalized.split("/", -1)) {
            if (part.isEmpty() || part.equals(".") || part.equals("..")) return false;
        }
        return true;
    }

    /**
     * Header and embedded KBIN integrity checksum from portable-kbin-spec.md.
     * This is in addition to the externally pinned ZIP digest, not a substitute.
     */
    private void verifyGlobalModel(Path path) throws IOException {
        long size = Files.size(path);
        if (size < HEADER_SIZE || size > expectedModelBytes || size % 64 != 0)
            throw new IOException("Taille KBIN invalide.");
        try (InputStream in = new BufferedInputStream(Files.newInputStream(path))) {
            byte[] header = new byte[HEADER_SIZE];
            readFully(in, header);
            ByteBuffer h = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN);
            if (h.getInt(0) != 0x4E49424B || h.getShort(4) != 1 || h.getInt(8) != HEADER_SIZE
                    || h.getInt(12) != 1 || h.getLong(24) != size
                    || h.getInt(44) != 64 || h.getInt(60) != 96)
                throw new IOException("En-tête KBIN incorrect : Kirinki-Global v1 requis.");
            byte[] expected = Arrays.copyOfRange(header, HASH_OFFSET, HEADER_SIZE);
            Arrays.fill(header, HASH_OFFSET, HEADER_SIZE, (byte)0);
            MessageDigest digest = sha256();
            digest.update(header);
            long count = HEADER_SIZE;
            byte[] buffer = new byte[BUFFER_SIZE];
            int n;
            while ((n = in.read(buffer)) != -1) {
                count += n;
                if (count > size) throw new IOException("Fichier modifié pendant la vérification.");
                digest.update(buffer, 0, n);
            }
            if (count != size || !MessageDigest.isEqual(expected, digest.digest()))
                throw new IOException("Intégrité interne KBIN incorrecte.");
        }
    }

    private static void readFully(InputStream in, byte[] bytes) throws IOException {
        int offset = 0;
        while (offset < bytes.length) {
            int n = in.read(bytes, offset, bytes.length - offset);
            if (n < 0) throw new EOFException("En-tête KBIN incomplet.");
            if (n == 0) continue;
            offset += n;
        }
    }

    private static long copyBounded(InputStream in, OutputStream out, long limit,
                                    MessageDigest digest) throws IOException {
        long total = 0;
        byte[] buffer = new byte[BUFFER_SIZE];
        int n;
        while ((n = in.read(buffer)) != -1) {
            if (n == 0) continue;
            if (n > limit - total) throw new IOException("MODEL_TOO_LARGE");
            out.write(buffer, 0, n);
            if (digest != null) digest.update(buffer, 0, n);
            total += n;
        }
        return total;
    }

    private static void deleteQuietly(Path path) {
        if (path != null) {
            try { Files.deleteIfExists(path); }
            catch (IOException ignored) { /* app can clean abandoned .part files later */ }
        }
    }

    private static MessageDigest sha256() {
        try { return MessageDigest.getInstance("SHA-256"); }
        catch (NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }

    private static byte[] fromHex(String value) {
        if (value == null || value.length() != 64) throw new IllegalArgumentException("Bad SHA-256");
        byte[] bytes = new byte[32];
        for (int i = 0; i < bytes.length; i++) {
            int hi = Character.digit(value.charAt(2*i), 16);
            int lo = Character.digit(value.charAt(2*i+1), 16);
            if (hi < 0 || lo < 0) throw new IllegalArgumentException("Bad SHA-256");
            bytes[i] = (byte)((hi << 4) | lo);
        }
        return bytes;
    }
}
