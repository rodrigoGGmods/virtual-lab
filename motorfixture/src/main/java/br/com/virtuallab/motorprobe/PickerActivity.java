package br.com.virtuallab.motorprobe;

import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import java.io.File;

/** Stands in for the system file picker on test images that have none: chooses every file of files/docs, or creates files/docs-out. */
public final class PickerActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        Intent result = new Intent().addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        if (Intent.ACTION_CREATE_DOCUMENT.equals(getIntent().getAction())) result.setData(uri("docs-out"));
        else {
            String[] names = new File(getFilesDir(), "docs").list(); ClipData clip = null;
            if (names != null) for (String name : names) {
                ClipData.Item item = new ClipData.Item(uri("docs/" + name));
                if (clip == null) clip = new ClipData("docs", new String[]{"*/*"}, item); else clip.addItem(item);
            }
            result.setClipData(clip);
        }
        setResult(RESULT_OK, result); finish();
    }
    private static Uri uri(String path) { return new Uri.Builder().scheme("content").authority("br.com.virtuallab.motorprobe.docs").path(path).build(); }
}
