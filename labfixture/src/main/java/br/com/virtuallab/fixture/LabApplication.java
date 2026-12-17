package br.com.virtuallab.fixture;

import android.app.Application;

public final class LabApplication extends Application {
    private boolean created;
    @Override public void onCreate() { super.onCreate(); created = true; }
    public boolean ready() { return created; }
}
