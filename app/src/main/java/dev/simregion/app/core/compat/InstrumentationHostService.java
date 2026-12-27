package dev.simregion.app.core.compat;

import android.app.Service;
import android.content.Intent;
import android.os.Binder;
import android.os.IBinder;

/**
 * Non-exported service in the default application process so short-lived instrumentation
 * binds cleanly while MainActivity remains alive in the :ui process.
 */
public final class InstrumentationHostService extends Service {
    private final IBinder binder = new Binder();

    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }
}
