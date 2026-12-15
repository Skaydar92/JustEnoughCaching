package dev.recipewire;

import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.util.*;

final class Store {
    static final int LIMIT = 128 * 1024 * 1024;
    private final Path file;
    private volatile byte[] memory;
    Store(Path path) { file = path; }

    static byte[] hash(byte[] bytes) {
        try { return MessageDigest.getInstance("SHA-256").digest(bytes); }
        catch (NoSuchAlgorithmException e) { throw new AssertionError(e); }
    }

    static boolean same(List<?> a, List<?> b) {
        if (a.size() != b.size()) return false;
        for (int i=0; i<a.size(); i++) if (a.get(i) != b.get(i)) return false;
        return true;
    }

    byte[] find(byte[] digest) {
        byte[] bytes = memory;
        if (bytes == null && !dev.recipewire.Settings.flag("recipewire.memoryOnly")) {
            try (InputStream in = Files.newInputStream(file)) {
                bytes = in.readNBytes(LIMIT + 1);
            } catch (IOException ignored) { return null; }
        }
        if (bytes == null || bytes.length == 0 || bytes.length > LIMIT ||
                !Arrays.equals(hash(bytes), digest)) return null;
        memory = bytes;
        return bytes;
    }

    void save(byte[] bytes) {
        if (bytes.length == 0 || bytes.length > LIMIT) return;
        memory = bytes;
        if (dev.recipewire.Settings.flag("recipewire.memoryOnly")) return;
        try {
            Path dir = Files.createDirectories(file.toAbsolutePath().getParent());
            Path tmp = Files.createTempFile(dir,"recipewire-", ".tmp");
            try {
                Files.write(tmp, bytes);
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } finally { Files.deleteIfExists(tmp); }
        } catch (IOException e) {
            System.getLogger("recipewire").log(System.Logger.Level.WARNING,"Using RAM cache only",e);
        }
    }
}
