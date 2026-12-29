package br.com.virtuallab;

import android.content.Context;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/**
 * The ".lua" files GameGuardian sees inside the virtual space as /sdcard/Scripts. The engine redirects
 * /sdcard of every guest to this folder of ours, so guests never see the phone's own files.
 */
final class ScriptStore {
    static final String GUEST_PATH = "/sdcard/Scripts";
    static final long MAX_IMPORT = 20L * 1024 * 1024;
    static final int MAX_EDIT = 256 * 1024;
    private static final String TEMP_PREFIX = ".vgg-", TEMP_SUFFIX = ".tmp";

    static final class TooBig extends IOException { TooBig() { super("too big"); } }

    static final class Script {
        final File file; final String name; final long size, modified; final boolean compiled;
        Script(File file) { this.file = file; name = file.getName(); size = file.length(); modified = file.lastModified(); compiled = looksBinary(file); }
    }

    /** Text of a script plus what is needed to write it back without changing anything else. */
    static final class Document {
        String text, digest; boolean crlf, bom, utf8 = true;
    }

    private ScriptStore() { }

    /** Same folder as BEnvironment.getExternalUserDir(0) of the engine, without needing the engine started. */
    static File folder(Context context) throws IOException {
        File root = context.getExternalFilesDir("blackbox");
        if (root == null) throw new IOException("storage unavailable");
        File folder = new File(root, "storage/emulated/0/Scripts");
        if (!folder.isDirectory() && !folder.mkdirs() && !folder.isDirectory()) throw new IOException("folder unavailable");
        return folder;
    }

    static boolean isLua(String name) { return name != null && name.toLowerCase(Locale.ROOT).endsWith(".lua"); }

    static List<Script> list(File folder) throws IOException {
        File[] files = folder.listFiles();
        if (files == null) throw new IOException("folder unavailable");
        List<Script> result = new ArrayList<>();
        for (File file : files) if (isLua(file.getName()) && !file.getName().startsWith(".") && file.isFile()) result.add(new Script(file));
        result.sort((a, b) -> { int order = a.name.compareToIgnoreCase(b.name); return order != 0 ? order : a.name.compareTo(b.name); });
        return result;
    }

    /** Turns a name given by another app into a plain file name: never a path, never hidden. */
    static String safeName(String raw) {
        String name = raw == null ? "" : raw;
        name = name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1).replaceAll("[\\p{Cntrl}:*?\"<>|]", "_").trim();
        String base = isLua(name) ? name.substring(0, name.length() - 4) : name, extension = name.substring(base.length());
        while (base.startsWith(".")) base = base.substring(1);
        if (base.trim().isEmpty()) base = "script";
        // 255 bytes is the file system limit; leave room for " (99)".
        while (base.getBytes(StandardCharsets.UTF_8).length > 200) base = base.substring(0, base.offsetByCodePoints(base.length(), -1));
        return base + extension;
    }

    /** "name (2).lua", next free number. */
    static File freeName(File folder, String name) {
        File file = new File(folder, name);
        String base = name.substring(0, name.length() - 4), extension = name.substring(name.length() - 4);
        for (int n = 2; file.exists(); n++) file = new File(folder, base + " (" + n + ")" + extension);
        return file;
    }

    static File temp(File folder) throws IOException { return File.createTempFile(TEMP_PREFIX, TEMP_SUFFIX, folder); }

    /** Leftovers of an import or save cut short. */
    static void removeTemps(File folder) {
        File[] files = folder.listFiles((dir, name) -> name.startsWith(TEMP_PREFIX) && name.endsWith(TEMP_SUFFIX));
        //noinspection ResultOfMethodCallIgnored
        if (files != null) for (File file : files) file.delete();
    }

    static void copy(InputStream input, File target, long limit) throws IOException {
        try (FileOutputStream output = new FileOutputStream(target)) {
            byte[] buffer = new byte[64 * 1024]; long total = 0; int read;
            while ((read = input.read(buffer)) > 0) {
                total += read;
                if (total > limit) throw new TooBig();
                output.write(buffer, 0, read);
            }
            output.getFD().sync();
        }
    }

    static void move(File from, File to) throws IOException {
        if (!from.renameTo(to)) throw new IOException("rename failed");
    }

    static boolean same(File a, File b) throws IOException {
        if (a.length() != b.length()) return false;
        try (InputStream x = new BufferedInputStream(new FileInputStream(a)); InputStream y = new BufferedInputStream(new FileInputStream(b))) {
            int value;
            do { value = x.read(); if (value != y.read()) return false; } while (value >= 0);
            return true;
        }
    }

    static boolean binary(byte[] data, int length) {
        if (length >= 4 && data[0] == 0x1B && data[1] == 'L' && data[2] == 'u' && data[3] == 'a') return true;
        for (int i = 0; i < length; i++) if (data[i] == 0) return true;
        return false;
    }

    /** Quick look at the beginning, for the list. */
    private static boolean looksBinary(File file) {
        try (InputStream input = new FileInputStream(file)) {
            byte[] head = new byte[4096]; int read = input.read(head);
            return read > 0 && binary(head, read);
        } catch (IOException error) { return false; }
    }

    static byte[] read(File file) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (InputStream input = new FileInputStream(file)) {
            byte[] buffer = new byte[16 * 1024]; int read;
            while ((read = input.read(buffer)) > 0) { output.write(buffer, 0, read); if (output.size() > MAX_EDIT) throw new TooBig(); }
        }
        return output.toByteArray();
    }

    static Document decode(byte[] data) {
        Document document = new Document(); document.digest = digest(data);
        document.bom = data.length >= 3 && (data[0] & 255) == 0xEF && (data[1] & 255) == 0xBB && (data[2] & 255) == 0xBF;
        int skip = document.bom ? 3 : 0; String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(data, skip, data.length - skip)).toString();
        } catch (CharacterCodingException error) {
            document.utf8 = false; text = new String(data, StandardCharsets.ISO_8859_1);
        }
        // Only a file that uses CRLF in every line is converted; mixed endings stay in the text exactly as they are.
        boolean every = text.indexOf('\n') >= 0;
        for (int i = text.indexOf('\n'); i >= 0 && every; i = text.indexOf('\n', i + 1)) every = i > 0 && text.charAt(i - 1) == '\r';
        document.crlf = every; document.text = every ? text.replace("\r\n", "\n") : text;
        return document;
    }

    static byte[] encode(String text, boolean crlf, boolean bom) {
        byte[] body = (crlf ? text.replace("\n", "\r\n") : text).getBytes(StandardCharsets.UTF_8);
        if (!bom) return body;
        byte[] result = new byte[body.length + 3];
        result[0] = (byte) 0xEF; result[1] = (byte) 0xBB; result[2] = (byte) 0xBF;
        System.arraycopy(body, 0, result, 3, body.length); return result;
    }

    /** Writes a sibling first, so a failure never damages the current file. */
    static void write(File file, byte[] data) throws IOException {
        File temp = temp(file.getParentFile());
        try { copy(new ByteArrayInputStream(data), temp, Long.MAX_VALUE); move(temp, file); }
        finally { //noinspection ResultOfMethodCallIgnored
            temp.delete(); }
    }

    static String digest(byte[] data) {
        try {
            StringBuilder text = new StringBuilder();
            for (byte value : MessageDigest.getInstance("SHA-256").digest(data)) text.append(String.format(Locale.ROOT, "%02x", value & 255));
            return text.toString();
        } catch (java.security.NoSuchAlgorithmException error) { throw new IllegalStateException(error); }
    }

    // Unsaved changes, kept apart from the real file until the person taps Save.

    static final class Draft { String text, baseDigest; }

    private static File draftFile(File root, String name) { return new File(new File(root, "script-drafts"), digest(name.getBytes(StandardCharsets.UTF_8))); }

    static void saveDraft(File root, String name, String text, String baseDigest) throws IOException {
        File file = draftFile(root, name), folder = file.getParentFile();
        if (!folder.isDirectory() && !folder.mkdirs()) throw new IOException("drafts unavailable");
        write(file, (baseDigest + "\n" + text).getBytes(StandardCharsets.UTF_8));
    }

    static Draft draft(File root, String name) {
        try (InputStream input = new FileInputStream(draftFile(root, name))) {
            ByteArrayOutputStream output = new ByteArrayOutputStream(); byte[] buffer = new byte[16 * 1024]; int read;
            while ((read = input.read(buffer)) > 0) output.write(buffer, 0, read);
            String all = output.toString("UTF-8"); int line = all.indexOf('\n');
            if (line < 0) return null;
            Draft draft = new Draft(); draft.baseDigest = all.substring(0, line); draft.text = all.substring(line + 1); return draft;
        } catch (IOException error) { return null; }
    }

    static void removeDraft(File root, String name) {
        //noinspection ResultOfMethodCallIgnored
        draftFile(root, name).delete();
    }
}
