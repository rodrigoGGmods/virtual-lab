package br.com.virtuallab;

import android.app.Service;
import android.content.Intent;
import android.os.*;

/** Only executes our diagnostic code; never loads third-party code. */
public final class ProbeService extends Service {
    private final Messenger messenger = new Messenger(new Handler(Looper.getMainLooper(), message -> {
        if (message.replyTo == null) return true;
        Message reply = Message.obtain(null, 1);
        Bundle data = new Bundle();
        data.putInt("uid", android.os.Process.myUid());
        data.putInt("pid", android.os.Process.myPid());
        reply.setData(data);
        try { message.replyTo.send(reply); } catch (RemoteException ignored) { }
        return true;
    }));
    @Override public IBinder onBind(Intent intent) { return messenger.getBinder(); }
}
