package br.com.virtuallab;

import static org.junit.Assert.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.junit.*;
import org.junit.rules.TemporaryFolder;

public class ScriptsTest {
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private static String pieces(String text) {
        LuaHighlighter.Tokens t = LuaHighlighter.scan(text); StringBuilder out = new StringBuilder(); int last = 0;
        for (int i = 0; i < t.count; i++) {
            assertTrue(t.start[i] >= last && t.end[i] > t.start[i] && t.end[i] <= text.length()); last = t.end[i];
            out.append(" KGSNC".charAt(t.kind[i])).append('(').append(text, t.start[i], t.end[i]).append(')');
        }
        return out.toString();
    }
    @Test public void highlight() {
        assertEquals("K(local)N(0x1F)", pieces("local x = 0x1F"));
        assertEquals("G(gg.searchNumber)S(\"100;200\")G(gg.TYPE_DWORD)", pieces("gg.searchNumber(\"100;200\", gg.TYPE_DWORD)"));
        assertEquals("C(-- gg.alert end)K(end)", pieces("-- gg.alert end\nend"));
        assertEquals("C(--[==[ a ]] \n b ]==])N(1)", pieces("--[==[ a ]] \n b ]==] 1"));
        assertEquals("S([[gg.x\nend]])", pieces("a=[[gg.x\nend]]"));
        assertEquals("S('it\\'s')N(nil)", pieces("'it\\'s' nil"));
        assertEquals("S(\"open)K(end)", pieces("\"open\nend"));
        assertEquals("N(1)N(2)", pieces("1 ..2 "));
        assertEquals("N(1.5e-3)", pieces("1.5e-3"));
        assertEquals("", pieces("t.end_ = t.gg.x a[i] egg.x"));
        assertEquals("S(\"\\)", pieces("\"\\"));
        assertEquals("C(--[[ open)", pieces("--[[ open"));
    }
    @Test(timeout = 5000) public void highlightStaysFastOnHostileText() {
        for (String unit : new String[]{"[", "[=", "--[", "\"", "gg.", "1.", "\\", "'"}) {
            StringBuilder text = new StringBuilder(); while (text.length() < ScriptStore.MAX_EDIT) text.append(unit);
            LuaHighlighter.scan(text.toString());
        }
    }
    @Test public void namesNeverLeaveTheFolder() {
        assertEquals("a.lua", ScriptStore.safeName("../../a.lua"));
        assertEquals("a.lua", ScriptStore.safeName("..\\a.lua"));
        assertEquals("script.lua", ScriptStore.safeName(".lua"));
        assertEquals("x.LUA", ScriptStore.safeName("..x.LUA"));
        assertEquals("a_b.lua", ScriptStore.safeName("a:b.lua"));
        StringBuilder name = new StringBuilder(); for (int i = 0; i < 300; i++) name.append("ç😀");
        assertTrue(ScriptStore.safeName(name + ".lua").getBytes(StandardCharsets.UTF_8).length <= 210);
    }
    @Test public void bytesSurviveOpenAndSave() throws Exception {
        for (String text : new String[]{"", "a", "a\r\nb\r\n", "a\nb", "a\r\nb\n", "\uFEFFação\r\n", "a\rb"}) {
            byte[] data = text.getBytes(StandardCharsets.UTF_8); ScriptStore.Document d = ScriptStore.decode(data);
            assertTrue(d.utf8); assertArrayEquals(text, data, ScriptStore.encode(d.text, d.crlf, d.bom));
        }
        assertFalse(ScriptStore.decode(new byte[]{'a', (byte) 0xE7}).utf8);
        assertTrue(ScriptStore.binary(new byte[]{0x1B, 'L', 'u', 'a'}, 4));
    }
    @Test public void files() throws Exception {
        File root = folder.getRoot();
        ScriptStore.write(new File(root, "b.lua"), "1".getBytes()); ScriptStore.write(new File(root, "A.lua"), "2".getBytes());
        ScriptStore.write(new File(root, "c.txt"), "3".getBytes()); ScriptStore.temp(root);
        List<ScriptStore.Script> list = ScriptStore.list(root);
        assertEquals(3, list.size()); assertEquals("A.lua", list.get(0).name); assertTrue(list.get(0).lua); assertFalse(list.get(2).lua);
        assertEquals("b (2).lua", ScriptStore.freeName(root, "b.lua").getName());
        ScriptStore.removeTemps(root); assertEquals(3, root.listFiles().length);
        try { ScriptStore.copy(new ByteArrayInputStream(new byte[11]), new File(root, "x"), 10); fail(); } catch (ScriptStore.TooBig expected) { }
        ScriptStore.saveDraft(root, "b.lua", "x\ny", "d"); assertEquals("x\ny", ScriptStore.draft(root, "b.lua").text);
        ScriptStore.removeDraft(root, "b.lua"); assertNull(ScriptStore.draft(root, "b.lua"));
    }
    @Test public void otherFilesAndNames() throws Exception {
        File root = folder.newFolder("s"), drafts = folder.newFolder("d");
        for (String name : new String[]{"a.LUA", "b.txt", "c.json", "noext", ".hidden", "fotos_com.ta.strike.ops.txt"}) ScriptStore.write(new File(root, name), name.getBytes());
        assertTrue(new File(root, "folder").mkdir()); ScriptStore.temp(root);
        StringBuilder lua = new StringBuilder(), other = new StringBuilder();
        for (ScriptStore.Script script : ScriptStore.list(root)) (script.lua ? lua : other).append(script.name).append(' ');
        assertEquals("a.LUA ", lua.toString()); assertEquals("b.txt c.json fotos_com.ta.strike.ops.txt noext ", other.toString()); assertEquals(1, ScriptStore.folders(root));
        assertEquals("script.txt", ScriptStore.safeName(".txt"));
        StringBuilder big = new StringBuilder(); for (int i = 0; i < 300; i++) big.append('x');
        assertTrue(ScriptStore.safeName(big + ".txt").endsWith("x.txt"));
        assertEquals("noext (2)", ScriptStore.freeName(root, "noext").getName()); assertEquals("b (2).txt", ScriptStore.freeName(root, "b.txt").getName());

        ScriptStore.saveDraft(drafts, "b.txt", "new", "d");
        try { ScriptStore.rename(drafts, new File(root, "b.txt"), "A.lua"); fail(); } catch (ScriptStore.NameTaken expected) { }
        assertTrue(new File(root, "b.txt").isFile()); assertEquals("new", ScriptStore.draft(drafts, "b.txt").text);
        assertEquals("d.txt", ScriptStore.rename(drafts, new File(root, "b.txt"), " d ")); // extension kept
        assertEquals("new", ScriptStore.draft(drafts, "d.txt").text); assertNull(ScriptStore.draft(drafts, "b.txt"));
        assertEquals("D.txt", ScriptStore.rename(drafts, new File(root, "d.txt"), "D.txt"));
        assertEquals("d.lua", ScriptStore.rename(drafts, new File(root, "D.txt"), "../d.lua")); assertTrue(new File(root, "d.lua").isFile());

        assertEquals("e.lua", ScriptStore.rename(drafts, new File(root, "d.lua"), "e.lua.lua"));

        String guest = "/data/user/0/br.com.virtuallab/sd0/Scripts"; String name = big.substring(0, 73) + ".lua"; // 77, the longest that fits
        assertFalse(ScriptStore.tooLong(guest, name)); assertTrue(ScriptStore.tooLong(guest, "x" + name));
        assertFalse(ScriptStore.isPlain("../a.txt")); assertFalse(ScriptStore.isPlain(".a.txt")); assertFalse(ScriptStore.isPlain(null));
    }
    @Test public void history() {
        StringBuilder text = new StringBuilder("ab"); EditHistory history = new EditHistory();
        history.add(2, "", "c", 1); history.add(2, "c", "cd", 100); text.append("cd"); // one step, keyboard rewrites the word
        EditHistory.Edit edit = history.undo(); text.replace(edit.start, edit.start + edit.after.length(), edit.before);
        assertEquals("ab", text.toString()); assertFalse(history.canUndo());
        edit = history.redo(); text.replace(edit.start, edit.start + edit.before.length(), edit.after); assertEquals("abcd", text.toString());
        history.add(3, "d", "", 5000); history.add(2, "c", "", 5100); edit = history.undo();
        assertEquals(2, edit.start); assertEquals("cd", edit.before);
    }
    @Test public void versions() {
        assertTrue(UpdateChecker.compare("0.21.0", "0.20.0") > 0); assertTrue(UpdateChecker.compare("0.16.0", "0.15.10") > 0);
        assertEquals(0, UpdateChecker.compare("0.21", "0.21.0")); assertEquals(0, UpdateChecker.compare("0.21.0-beta1", "0.21.0"));
        assertTrue(UpdateChecker.compare("0.1", "") > 0);
        assertEquals("0.21.0", UpdateChecker.versionFromPage("https://github.com/rodrigoGGmods/virtual-lab/releases/tag/v0.21.0"));
        assertEquals("", UpdateChecker.versionFromPage("https://github.com/other/x/releases/tag/v9.0")); assertEquals("", UpdateChecker.versionFromPage(null));
    }
}
