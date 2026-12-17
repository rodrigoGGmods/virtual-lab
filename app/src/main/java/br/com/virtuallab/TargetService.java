package br.com.virtuallab;

import android.app.Service;
import android.content.Intent;
import android.os.*;
import java.security.SecureRandom;

/** Private fixture process. Cooperation is explicit, temporary and reported. */
public final class TargetService extends Service {
    private int originalDumpable;
    private long address, value;
    private Messenger messenger;
    @Override public void onCreate() {
        super.onCreate();
        originalDumpable = NativeProbe.dumpable();
        value = new SecureRandom().nextLong();
        address = NativeProbe.prepare(value);
        messenger = new Messenger(new Handler(Looper.getMainLooper(), message -> {
            if (message.replyTo == null) return true;
            int error = 0;
            if (message.what == 2) error = NativeProbe.setDumpable(1);
            if (message.what == 3) error = NativeProbe.setDumpable(originalDumpable);
            Message reply = Message.obtain(null, message.what);
            Bundle data = new Bundle();
            data.putLong("address", address); data.putLong("expected", value);
            data.putInt("pid", android.os.Process.myPid());
            data.putInt("uid", android.os.Process.myUid());
            data.putInt("dumpable", NativeProbe.dumpable());
            data.putInt("original", originalDumpable); data.putInt("error", error);
            data.putLong("pageSize", NativeProbe.pageSize());
            reply.setData(data);
            try { message.replyTo.send(reply); } catch (RemoteException ignored) { }
            return true;
        }));
    }
    @Override public IBinder onBind(Intent intent) { return messenger.getBinder(); }
    @Override public boolean onUnbind(Intent intent) {
        NativeProbe.setDumpable(originalDumpable);
        return false;
    }
    @Override public void onDestroy() {
        NativeProbe.setDumpable(originalDumpable);
        super.onDestroy();
    }
}
