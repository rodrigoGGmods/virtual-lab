package br.com.virtuallab;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Process;

/**
 * Opens Virtual GG again in a new main process. Android decides what a process sees of Android/obb when it starts, so
 * the one that was open when the person allowed the access never reads it. Runs in its own process; games stay open.
 */
public final class RestartActivity extends Activity {
    static void restart(Activity from) {
        from.startActivity(new Intent(from, RestartActivity.class).putExtra("pid", Process.myPid()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        int main = getIntent().getIntExtra("pid", 0);
        if (main > 0 && main != Process.myPid()) Process.killProcess(main);
        Context context = getApplicationContext();
        getWindow().getDecorView().postDelayed(() -> {
            context.startActivity(new Intent(context, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
            finish();
        }, 300);
    }
    @Override protected void onDestroy() { super.onDestroy(); Process.killProcess(Process.myPid()); }
}
