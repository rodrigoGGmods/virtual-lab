package br.com.virtuallab.motorprobe;

import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import java.io.File;
import java.io.FileNotFoundException;

/** Files offered by PickerActivity. */
public class DocsProvider extends ContentProvider {
    /** Order in which Android (or the engine) started this app's providers. */
    static final StringBuilder order = new StringBuilder();
    @Override public boolean onCreate() { order.append(getClass().getSimpleName()).append(' '); return true; }
    @Override public Cursor query(Uri uri, String[] columns, String where, String[] args, String order) {
        MatrixCursor cursor = new MatrixCursor(new String[]{"_display_name"}); cursor.addRow(new Object[]{uri.getLastPathSegment()}); return cursor;
    }
    @Override public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        return ParcelFileDescriptor.open(new File(getContext().getFilesDir(), uri.getPath()), ParcelFileDescriptor.parseMode(mode));
    }
    @Override public String getType(Uri uri) { return "application/octet-stream"; }
    @Override public Uri insert(Uri uri, ContentValues values) { return null; }
    @Override public int delete(Uri uri, String where, String[] args) { return 0; }
    @Override public int update(Uri uri, ContentValues values, String where, String[] args) { return 0; }
}
