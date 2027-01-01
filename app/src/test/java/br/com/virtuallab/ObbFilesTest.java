package br.com.virtuallab;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public final class ObbFilesTest {
    private static final String GAME = "com.game.one";
    @Rule public final TemporaryFolder folder = new TemporaryFolder();

    @Test public void namesSayTheGame() {
        assertEquals(GAME, ObbFiles.packageOf("main.12.com.game.one.obb"));
        assertEquals(GAME, ObbFiles.packageOf("patch.3.com.game.one.obb"));
        for (String bad : new String[]{null, "", "data.obb", "main.x.com.game.obb", "main.1.com.game.obb.zip", "main.1.../../evil.obb", "main.1.a/b.obb"}) assertNull(bad, ObbFiles.packageOf(bad));
    }

    @Test public void copiesOnceUpdatesAndForgetsOldVersions() throws Exception {
        File phone = folder.newFolder("phone"), space = new File(folder.getRoot(), "space/obb");
        byte[] data = new byte[3_000_000]; Arrays.fill(data, (byte) 7);
        File one = new File(phone, "main.1." + GAME + ".obb"); Files.write(one.toPath(), data);
        Files.write(new File(phone, "notes.txt").toPath(), new byte[5]);
        int[] last = {0};
        assertEquals(1, ObbFiles.sync(phone, space, GAME, percent -> last[0] = percent));
        assertEquals(100, last[0]);
        assertArrayEquals(data, Files.readAllBytes(new File(space, one.getName()).toPath()));
        assertEquals(0, ObbFiles.sync(phone, space, GAME, null));
        // the store updated the game; the game itself had written something in the space
        assertTrue(one.delete()); Files.write(new File(phone, "main.2." + GAME + ".obb").toPath(), new byte[10]);
        Files.write(new File(space, "own.obb").toPath(), new byte[1]); Files.write(new File(space, "main.2." + GAME + ".obb.vggpart").toPath(), new byte[3]);
        assertEquals(1, ObbFiles.sync(phone, space, GAME, null));
        String[] names = space.list(); Arrays.sort(names);
        assertArrayEquals(new String[]{"main.2." + GAME + ".obb", "own.obb"}, names);
    }

    @Test public void gameWithoutFilesIsLeftAlone() throws Exception {
        File space = new File(folder.getRoot(), "none");
        assertEquals(0, ObbFiles.sync(new File(folder.getRoot(), "missing"), space, GAME, null));
        assertFalse(space.exists());
    }
}
