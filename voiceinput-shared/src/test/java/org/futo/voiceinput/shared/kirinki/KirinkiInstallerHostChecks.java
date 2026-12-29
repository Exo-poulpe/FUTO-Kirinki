package org.futo.voiceinput.shared.kirinki;

import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.zip.*;

/** Runnable with an ordinary JDK; also called from the Gradle JUnit suite. */
public final class KirinkiInstallerHostChecks {
    private static int passed;
    private interface Check { void run() throws Exception; }

    private static byte[] digest(byte[] data) throws Exception {
        return MessageDigest.getInstance("SHA-256").digest(data);
    }
    private static String hex(byte[] data) {
        StringBuilder s = new StringBuilder();
        for (byte b : data) s.append(String.format(Locale.ROOT, "%02x", b & 255));
        return s.toString();
    }
    private static byte[] fixture(int kind) throws Exception {
        byte[] data = new byte[256];
        ByteBuffer h = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        h.putInt(0, 0x4E49424B); h.putShort(4, (short)1);
        h.putInt(8, 128); h.putInt(12, kind); h.putLong(24, data.length);
        h.putInt(44, 64); h.putInt(60, 96);
        System.arraycopy(digest(data), 0, data, 96, 32);
        return data;
    }
    private static byte[] zip(String[] names, byte[][] contents) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream z = new ZipOutputStream(out)) {
            for (int i = 0; i < names.length; i++) {
                z.putNextEntry(new ZipEntry(names[i]));
                z.write(contents[i]); z.closeEntry();
            }
        }
        return out.toByteArray();
    }
    private static byte[] zip(byte[] model) throws Exception {
        return zip(new String[]{KirinkiModelInstaller.MODEL_FILENAME}, new byte[][]{model});
    }
    private static KirinkiModelInstaller installer(byte[] archive, byte[] raw) throws Exception {
        return new KirinkiModelInstaller(hex(digest(archive)), hex(digest(raw)), archive.length, raw.length);
    }
    private static void require(boolean b, String msg) {
        if (!b) throw new AssertionError(msg);
    }
    private static void fails(Check body) throws Exception {
        try { body.run(); } catch (IOException expected) { return; }
        throw new AssertionError("Expected IOException");
    }
    private static void test(String name, Check check) throws Exception {
        check.run(); passed++;
        System.out.println("PASS " + name);
    }
    private static void checkClean(Path dir, boolean installed) throws Exception {
        try (java.util.stream.Stream<Path> paths = Files.list(dir)) {
            long count = paths.count();
            require(count == (installed ? 1 : 0), "unexpected staging files: " + count);
        }
    }
    private static void cleanup(Path dir) throws Exception {
        try (java.util.stream.Stream<Path> paths = Files.walk(dir)) {
            for (Path p : (Iterable<Path>)paths.sorted(Comparator.reverseOrder())::iterator)
                Files.deleteIfExists(p);
        }
    }
    public static void main(String[] args) throws Exception {
        passed = 0;
        // Use the current writable directory, not the restricted sandbox /tmp.
        Path dir = Files.createTempDirectory(Paths.get(".").toAbsolutePath(), "kirinki-import-test-");
        try {
            byte[] raw = fixture(1), validZip = zip(raw);
            KirinkiModelInstaller ok = installer(validZip, raw);
            Path installed = dir.resolve(KirinkiModelInstaller.MODEL_FILENAME);
            test("verified ZIP import", () -> {
                require(ok.install(new ByteArrayInputStream(validZip), dir.toFile()).toPath().equals(installed), "destination");
                require(Arrays.equals(raw, Files.readAllBytes(installed)), "content"); checkClean(dir, true);
            });
            test("verified raw KBIN import / replacement", () -> {
                ok.install(new ByteArrayInputStream(raw), dir.toFile());
                require(Arrays.equals(raw, Files.readAllBytes(installed)), "raw content"); checkClean(dir, true);
            });
            test("invalid archive/hash preserves earlier model", () -> {
                byte[] bad = validZip.clone(); bad[bad.length - 1] ^= 1;
                fails(() -> ok.install(new ByteArrayInputStream(bad), dir.toFile()));
                require(Arrays.equals(raw, Files.readAllBytes(installed)), "previous model preserved"); checkClean(dir, true);
            });
            test("raw checksum mismatch", () -> {
                byte[] bad = raw.clone(); bad[200] ^= 1;
                fails(() -> ok.install(new ByteArrayInputStream(bad), dir.toFile())); checkClean(dir, true);
            });
            test("unsupported Safetensors/Whisper or arbitrary bytes", () -> {
                fails(() -> ok.install(new ByteArrayInputStream(new byte[64]), dir.toFile())); checkClean(dir, true);
            });
            test("empty input", () -> {
                fails(() -> ok.install(new ByteArrayInputStream(new byte[0]), dir.toFile())); checkClean(dir, true);
            });
            test("truncated ZIP", () -> {
                fails(() -> ok.install(new ByteArrayInputStream(Arrays.copyOf(validZip, validZip.length-5)), dir.toFile())); checkClean(dir, true);
            });
            test("oversize input bounded", () -> {
                fails(() -> ok.install(new ByteArrayInputStream(new byte[Math.max(validZip.length, raw.length)+1]), dir.toFile())); checkClean(dir, true);
            });
            test("wrong ZIP entry rejected", () -> {
                byte[] malicious = zip(new String[]{"other.kbin"}, new byte[][]{raw});
                fails(() -> installer(malicious, raw).install(new ByteArrayInputStream(malicious), dir.toFile())); checkClean(dir, true);
            });
            test("ZIP traversal rejected", () -> {
                byte[] malicious = zip(new String[]{"../"+KirinkiModelInstaller.MODEL_FILENAME}, new byte[][]{raw});
                fails(() -> installer(malicious, raw).install(new ByteArrayInputStream(malicious), dir.toFile())); checkClean(dir, true);
            });
            test("extra ZIP file rejected", () -> {
                byte[] malicious = zip(new String[]{KirinkiModelInstaller.MODEL_FILENAME,"extra"}, new byte[][]{raw,new byte[1]});
                fails(() -> installer(malicious, raw).install(new ByteArrayInputStream(malicious), dir.toFile())); checkClean(dir, true);
            });
            test("missing ZIP model", () -> {
                byte[] missing = zip(new String[]{},new byte[][]{});
                fails(() -> installer(missing, raw).install(new ByteArrayInputStream(missing), dir.toFile())); checkClean(dir, true);
            });
            test("wrong model family rejected", () -> {
                byte[] different = fixture(2), archive = zip(different);
                fails(() -> installer(archive,different).install(new ByteArrayInputStream(archive), dir.toFile())); checkClean(dir, true);
            });
            test("inner checksum rejected even with matching outer hash", () -> {
                byte[] corrupt = raw.clone(); corrupt[220] ^= 1; byte[] archive = zip(corrupt);
                fails(() -> installer(archive,corrupt).install(new ByteArrayInputStream(archive), dir.toFile())); checkClean(dir, true);
            });
            test("extracted model digest must match independently pinned digest", () -> {
                byte[] other = raw.clone(); other[221] ^= 1; byte[] archive = zip(other);
                fails(() -> installer(archive,raw).install(new ByteArrayInputStream(archive), dir.toFile())); checkClean(dir,true);
            });
            test("expanded ZIP capped", () -> {
                byte[] bigger = Arrays.copyOf(raw, raw.length * 100); byte[] archive = zip(bigger);
                fails(() -> installer(archive,raw).install(new ByteArrayInputStream(archive), dir.toFile())); checkClean(dir, true);
            });
            test("I/O interruption preserves last valid model", () -> {
                InputStream broken = new InputStream() {
                    int left = 20;
                    @Override public int read() throws IOException {
                        if (left-- > 0) return 0;
                        throw new IOException("simulated source failure");
                    }
                };
                fails(() -> ok.install(broken,dir.toFile()));
                require(Arrays.equals(raw, Files.readAllBytes(installed)), "model changed"); checkClean(dir,true);
            });
            test("production pin rejects all synthetic fixtures", () -> {
                fails(() -> new KirinkiModelInstaller().install(new ByteArrayInputStream(validZip),dir.toFile()));
                checkClean(dir,true);
            });
            test("first failed import leaves no installed file", () -> {
                Files.delete(installed);
                fails(() -> ok.install(new ByteArrayInputStream(new byte[1]),dir.toFile())); checkClean(dir,false);
            });
            System.out.println("PASS: "+passed+" installer tests (synthetic fixtures)");
        } finally { cleanup(dir); }
    }
}
