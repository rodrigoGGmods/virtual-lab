package br.com.virtuallab;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class RedactorTest {
    private static final String S = "S3cr3tValue99";

    @Test public void hidesCredentials() {
        String[] lines = {
            "token=" + S, "access_token=" + S, "\"refresh_token\":\"" + S + "\"", "\\\"id_token\\\":\\\"" + S + "\\\"",
            "session_id=" + S, "sessionId: " + S, "JSESSIONID=" + S + "; token=x", "Authorization: Bearer " + S,
            "\"Authorization\":\"Basic " + S + "\"", "Cookie: a=1; sid=" + S + "; b=2", "Set-Cookie: x=" + S,
            "password = " + S, "\"password\": \"" + S + " two words\"", "X-Api-Key: " + S, "client_secret=" + S,
            "https://a.b/cb?code=" + S + "&x=1", "https://a.b/?x=1&auth_code=" + S, "bearer " + S,
            "eyJhbGciOiJI." + S + ".sig", "token%3D" + S, "{token=" + S + "}", "authToken='" + S + "'"};
        for (String line : lines) assertFalse(line + " -> " + Redactor.redact(line), Redactor.redact(line).contains(S));
        assertFalse(Redactor.redact("\"password\": \"" + S + " two words\"").contains("two words"));
    }

    @Test public void hidesEmail() {
        assertEquals("user [email] ok", Redactor.redact("user a.b+c@mail.com ok"));
        assertEquals("u=[email]", Redactor.redact("u=joao%40mail.com"));
    }

    @Test public void keepsWhatExplainsTheError() {
        String[] kept = {
            "java.lang.NullPointerException: Attempt to invoke virtual method on a null object reference",
            "  at com.unity3d.player.UnityPlayer.start(UnityPlayer.java:120)",
            "12-28 16:34:01.120  5005  5005 E AndroidRuntime: FATAL EXCEPTION: main",
            "Abort message: 'Check failed: ptr != nullptr'", "code=11 (SEGV_MAPERR), fault addr 0x0",
            "br.com.virtuallab:p0 reason=ANR status=0 importance=100 pss=120MB"};
        for (String line : kept) assertEquals(line, Redactor.redact(line));
        assertTrue(Redactor.redact("a\ntoken=" + S + "\nb").endsWith("\nb"));
    }

    @Test(timeout = 5000) public void longLogIsFast() {
        StringBuilder log = new StringBuilder();
        for (int i = 0; i < 4000; i++) log.append("12-28 16:34:01.120  5005  5005 D a_b.c-d.e_f: aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa\n");
        Redactor.redact(log.toString());
        Redactor.redact(new String(new char[200_000]).replace('\0', 'a'));
    }
}
