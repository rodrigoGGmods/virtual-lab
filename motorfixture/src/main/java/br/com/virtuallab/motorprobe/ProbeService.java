package br.com.virtuallab.motorprobe;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;

public final class ProbeService extends Service {
    @Override public int onStartCommand(Intent intent, int flags, int id) {
        ProbeActivity.note(this, "service started " + (intent == null ? null : intent.getAction())); return START_NOT_STICKY;
    }
    @Override public IBinder onBind(Intent intent) { return null; }
}
