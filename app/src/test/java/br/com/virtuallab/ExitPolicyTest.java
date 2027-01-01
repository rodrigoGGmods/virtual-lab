package br.com.virtuallab;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import br.com.virtuallab.ExitPolicy.Kind;
import java.io.ByteArrayOutputStream;
import org.junit.Test;

public final class ExitPolicyTest {
    @Test public void closesWorthACard() {
        assertEquals(Kind.ERROR, ExitPolicy.kind(4, 0, 400, 1000, false));
        assertEquals(Kind.ERROR, ExitPolicy.kind(5, 11, 100, 900_000, true));
        assertEquals(Kind.ERROR, ExitPolicy.kind(2, 11, 100, 900_000, false));
        assertEquals(Kind.ANR, ExitPolicy.kind(6, 0, 100, 1000, false));
        assertEquals(Kind.MEMORY, ExitPolicy.kind(3, 0, 100, 1000, false));
        assertEquals(Kind.ENGINE, ExitPolicy.kind(12, 0, 100, 1000, false));
        assertEquals(Kind.EARLY_EXIT, ExitPolicy.kind(1, 0, 100, 5000, false));
        assertEquals(Kind.EARLY_EXIT, ExitPolicy.kind(2, 9, 100, 5000, false));
    }

    @Test public void ordinaryClosesAreSilent() {
        for (int reason : new int[]{0, 8, 9, 10, 11, 13, 14, 15, 16}) assertEquals(Kind.NONE, ExitPolicy.kind(reason, 0, 100, 1000, false));
        assertEquals(Kind.NONE, ExitPolicy.kind(3, 0, 400, 1000, false));       // in the background
        assertEquals(Kind.NONE, ExitPolicy.kind(1, 0, 100, 60_000, false));     // played, then left
        assertEquals(Kind.NONE, ExitPolicy.kind(2, 9, 100, 5000, true));        // its screens were closed
        assertEquals(Kind.NONE, ExitPolicy.kind(1, 0, 400, 5000, false));
    }

    @Test public void readsWhatTheGuestLeft() {
        GuestExits.Run run = new GuestExits.Run("a.b|a.b|1000\nopened\nclosed\nopened\nfailed\n");
        assertEquals("a.b", run.packageName); assertEquals(1000, run.start); assertTrue(run.failed); assertFalse(run.closed);
        assertTrue(new GuestExits.Run("a.b|a.b:x|1\nopened\nclosed\n").closed);
    }

    private static byte[] field(int id, byte[] value) {
        ByteArrayOutputStream out = new ByteArrayOutputStream(); varint(out, id << 3 | 2); varint(out, value.length); out.write(value, 0, value.length); return out.toByteArray();
    }
    private static byte[] field(int id, long value) { ByteArrayOutputStream out = new ByteArrayOutputStream(); varint(out, id << 3); varint(out, value); return out.toByteArray(); }
    private static void varint(ByteArrayOutputStream out, long value) { while (value > 127) { out.write((int) (value & 127 | 128)); value >>>= 7; } out.write((int) value); }
    private static byte[] join(byte[]... parts) { ByteArrayOutputStream out = new ByteArrayOutputStream(); for (byte[] part : parts) out.write(part, 0, part.length); return out.toByteArray(); }

    @Test public void nativeCrashNamesTheCallAndNothingPrivate() {
        byte[] frame = join(field(1, 0x1234), field(4, "il2cpp::Boom".getBytes()), field(5, 16), field(6, "/data/app/x/lib/arm64/libil2cpp.so".getBytes()));
        byte[] good = field(16, join(field(1, 300), field(2, join(field(2, "UnityMain".getBytes()), field(3, field(1, "x0 SECRET".getBytes())), field(4, frame)))));
        byte[] other = field(16, join(field(1, 7), field(2, join(field(2, "Idle".getBytes()), field(4, frame)))));
        byte[] all = join(field(6, 300), field(9, "SECRET".getBytes()), field(10, join(field(2, "SIGSEGV".getBytes()), field(4, "SEGV_MAPERR".getBytes()))), field(14, "boom".getBytes()), other, good);
        String text = Tombstone.describe(all);
        assertTrue(text, text.contains("signal: SIGSEGV SEGV_MAPERR") && text.contains("abort: boom") && text.contains("thread: UnityMain"));
        assertTrue(text, text.contains("#0 pc 1234 libil2cpp.so (il2cpp::Boom+16)"));
        assertFalse(text, text.contains("SECRET") || text.contains("Idle") || text.contains("/data/"));
        for (int cut = 0; cut < all.length; cut++) Tombstone.describe(java.util.Arrays.copyOf(all, cut)); // never throws
        assertTrue(Redactor.redact("il2cpp::Token::Get").contains("Token::Get"));
    }
}
