package br.com.virtuallab.motorprobe;

import android.app.Activity;
import android.os.Bundle;

public final class ReturnActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        ProbeActivity.note(this, "returned own=" + getIntent().getStringExtra("own") + " answer=" + getIntent().getStringExtra("answer") + " data=" + getIntent().getDataString());
    }
}
