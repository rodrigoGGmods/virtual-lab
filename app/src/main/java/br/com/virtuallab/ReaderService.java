package br.com.virtuallab;

import android.app.Service;
import android.content.Intent;
import android.os.*;

/** Private disposable reader; native failures cannot terminate the UI process. */
public final class ReaderService extends Service {
    private HandlerThread thread;
    private Messenger messenger;
    @Override public void onCreate() {
        super.onCreate();
        thread = new HandlerThread("fixture-reader"); thread.start();
        messenger = new Messenger(new Handler(thread.getLooper(), request -> {
            if (request.replyTo == null) return true;
            Bundle input = request.getData();
            Message reply = Message.obtain(null, request.what);
            Bundle output = new Bundle();
            try {
                long[] result = NativeProbe.readFixture(input.getInt("pid"), input.getLong("address"), input.getInt("method"));
                output.putLong("bytes", result[0]); output.putInt("error", (int)result[1]);
                output.putLong("value", result[2]); output.putInt("uid", (int)result[3]);
                output.putInt("pid", (int)result[4]);
            } catch (Throwable error) {
                output.putString("failure", error.getClass().getSimpleName());
            }
            reply.setData(output);
            try { request.replyTo.send(reply); } catch (RemoteException ignored) { }
            return true;
        }));
    }
    @Override public IBinder onBind(Intent intent) { return messenger.getBinder(); }
    @Override public void onDestroy() { thread.quitSafely(); super.onDestroy(); }
}
