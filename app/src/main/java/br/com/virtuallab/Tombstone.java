package br.com.virtuallab;

import java.nio.charset.StandardCharsets;

/**
 * Reads only what explains a native crash from Android's own record (tombstone.proto): signal, abort message, and the
 * calls of the thread that failed. Registers, memory, open files and logs in it are never read. Plain Java.
 */
final class Tombstone {
    private static final int MAX_FRAMES = 48;
    private final byte[] data;
    private int at;
    private final int end;
    private long number;
    private Tombstone field;

    private Tombstone(byte[] data, int from, int end) { this.data = data; this.at = from; this.end = end; }

    /** Next field number, or 0 at the end. Leaves the value in {@link #number} or {@link #field}. */
    private int next() {
        if (at >= end) return 0;
        long tag = varint(); field = null; number = 0;
        switch ((int) (tag & 7)) {
            case 0: number = varint(); break;
            case 1: at += 8; break;
            case 5: at += 4; break;
            case 2:
                long length = varint();
                if (length < 0 || length > end - at) throw new IllegalArgumentException("cut");
                field = new Tombstone(data, at, at + (int) length); at += (int) length; break;
            default: throw new IllegalArgumentException("not a tombstone");
        }
        return (int) (tag >>> 3);
    }
    private long varint() {
        long value = 0;
        for (int shift = 0; shift < 64; shift += 7) {
            if (at >= end) throw new IllegalArgumentException("cut");
            byte b = data[at++]; value |= (long) (b & 0x7f) << shift;
            if (b >= 0) return value;
        }
        throw new IllegalArgumentException("number");
    }
    private String text() { return new String(data, at, end - at, StandardCharsets.UTF_8); }

    static String describe(byte[] bytes) {
        StringBuilder head = new StringBuilder(), calls = new StringBuilder();
        try {
            long tid = -1;
            Tombstone first = new Tombstone(bytes, 0, bytes.length);
            for (int id; (id = first.next()) != 0; ) if (id == 6) tid = first.number;
            Tombstone all = new Tombstone(bytes, 0, bytes.length);
            for (int id; (id = all.next()) != 0; ) {
                if (all.field == null) continue;
                if (id == 10) signal(all.field, head);
                else if (id == 14 && all.field.end > all.field.at) head.append("      abort: ").append(all.field.text()).append('\n');
                else if (id == 15) { for (int c; (c = all.field.next()) != 0; ) if (c == 1 && all.field.field != null) head.append("      cause: ").append(all.field.field.text()).append('\n'); }
                else if (id == 16) thread(all.field, tid, calls);
            }
        } catch (RuntimeException e) { calls.append("      (record incomplete: ").append(e.getMessage()).append(")\n"); }
        return head.append(calls).toString();
    }

    private static void signal(Tombstone s, StringBuilder out) {
        String name = "", code = "";
        for (int id; (id = s.next()) != 0; ) if (s.field != null) { if (id == 2) name = s.field.text(); else if (id == 4) code = s.field.text(); }
        out.append("      signal: ").append(name).append(' ').append(code).append('\n');
    }

    /** One entry of map&lt;tid, Thread&gt;. */
    private static void thread(Tombstone entry, long wanted, StringBuilder out) {
        long tid = 0; Tombstone thread = null;
        for (int id; (id = entry.next()) != 0; ) { if (id == 1) tid = entry.number; else if (id == 2) thread = entry.field; }
        if (thread == null || tid != wanted) return;
        int frames = 0;
        for (int id; (id = thread.next()) != 0; ) {
            if (thread.field == null) continue;
            if (id == 2) out.append("      thread: ").append(thread.field.text()).append('\n');
            else if (id == 4 && frames < MAX_FRAMES) frame(thread.field, frames++, out);
        }
    }
    private static void frame(Tombstone f, int index, StringBuilder out) {
        long pc = 0, offset = 0; String function = "", file = "";
        for (int id; (id = f.next()) != 0; ) {
            if (id == 1) pc = f.number; else if (id == 5) offset = f.number;
            else if (id == 4 && f.field != null) function = f.field.text(); else if (id == 6 && f.field != null) file = f.field.text();
        }
        out.append("      #").append(index).append(" pc ").append(Long.toHexString(pc)).append(' ').append(file.substring(file.lastIndexOf('/') + 1));
        if (!function.isEmpty()) out.append(" (").append(function).append('+').append(offset).append(')');
        out.append('\n');
    }
}
