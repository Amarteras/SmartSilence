package com.example.smartsilence;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class MuteReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) return;

        Intent svc = new Intent(context, MuteService.class);
        svc.setAction(intent.getAction());

        if (Build.VERSION.SDK_INT >= 26)
            context.startForegroundService(svc);
        else
            context.startService(svc);
    }
}
