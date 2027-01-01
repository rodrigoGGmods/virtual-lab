package br.com.virtuallab.motorprobe;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

/** A singleTask screen, like Unity's: asked for again while open it must get the new intent, and once closed it must open again. */
public final class TopActivity extends Activity {
    private static int created;
    private static boolean answered;
    private static final Handler HANDLER = new Handler(Looper.getMainLooper());

    static void open(Context from) { from.startActivity(new Intent(from, TopActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        Context app = getApplicationContext();
        if (++created > 1) { ProbeActivity.note(this, "top reopened"); finish(); return; }
        HANDLER.postDelayed(() -> open(app), 2000);
        HANDLER.postDelayed(() -> { ProbeActivity.note(app, answered ? "top new intent" : "top NO new intent"); finish(); }, 7000);
        HANDLER.postDelayed(() -> open(app), 11000);
        HANDLER.postDelayed(() -> ProbeActivity.note(app, "top done " + created), 18000);
    }

    @Override public void onNewIntent(Intent intent) { super.onNewIntent(intent); answered = true; }
}
