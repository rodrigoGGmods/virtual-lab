package br.com.virtuallab;

import java.util.regex.Pattern;

/**
 * Masks e-mails and credentials in the error report. The log includes what games print, so it errs on the side of hiding
 * too much. Plain Java, no Android classes: RedactorTest runs on the computer.
 */
final class Redactor {
    private static final String HIDDEN = "[redacted]";
    private static final Pattern EMAIL = Pattern.compile("[A-Za-z0-9._%+-]{1,64}(?:@|%40)[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
    /** Whole rest of the line: these headers carry several values. */
    private static final Pattern HEADER = Pattern.compile("(?i)((?:set-)?cookie|(?:proxy-)?authorization)(\"?\\s*[:=]\\s*)[^\\r\\n]+");
    private static final Pattern SCHEME = Pattern.compile("(?i)\\b(bearer|basic)\\s+[A-Za-z0-9._~+/=-]{6,}");
    private static final Pattern JWT = Pattern.compile("\\beyJ[A-Za-z0-9_-]{5,}\\.[A-Za-z0-9_-]+(?:\\.[A-Za-z0-9_-]*)?");
    /** name=value, name: value and "name":"value", also with a prefix or suffix (access_token, sessionId, X-Api-Key). */
    private static final Pattern NAMED = Pattern.compile("(?i)((?:token|passw(?:or)?d|passwd|secret|session|credential|api[_-]?key"
        + "|auth(?:[_-]?(?:code|key))?|signature|ticket)(?:[_-]?(?:id|key|value))?)(\\\\?[\"']?\\s*(?:=|:(?!:)|%3D)\\s*)"
        + "(?:\\\\?\"[^\"\\r\\n]*\"|'[^'\\r\\n]*'|[^\\s,;\"'&)}\\]]+)");
    /** ?code=... that a browser login returns. */
    private static final Pattern URL_CODE = Pattern.compile("(?i)([?&#](?:code|state|key|sig|sid|pwd|pass)=)[^\\s&#\"']+");

    private Redactor() { }

    static String redact(String text) {
        String out = EMAIL.matcher(text).replaceAll("[email]");
        out = HEADER.matcher(out).replaceAll("$1$2" + HIDDEN);
        out = SCHEME.matcher(out).replaceAll("$1 " + HIDDEN);
        out = JWT.matcher(out).replaceAll(HIDDEN);
        out = URL_CODE.matcher(out).replaceAll("$1" + HIDDEN);
        return NAMED.matcher(out).replaceAll("$1$2" + HIDDEN);
    }
}
