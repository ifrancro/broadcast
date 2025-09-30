package com.example.broadcast_example;

import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.PersistableBundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    TextView textView2, textView3;
    TextView textWifi, textPower, textHeadset;   // NUEVOS estados

    private static final int JOB_ID = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Inicializa los TextView correctamente
        textView2 = findViewById(R.id.textView2);
        textView3 = findViewById(R.id.textView3);
        textWifi   = findViewById(R.id.textWifi);      // NUEVO
        textPower  = findViewById(R.id.textPower);     // NUEVO
        textHeadset= findViewById(R.id.textHeadset);   // NUEVO
    }

    // --------- RECEIVER: Modo avión (tu base, intacto) ----------
    private final BroadcastReceiver airplaneReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            boolean isAirplaneModeOn = intent.getBooleanExtra("state", false);
            String mensaje = isAirplaneModeOn ? "Modo avión activado" : "Modo avión desactivado";

            JobInfo jobInfo = getJobInfo(context); // tu método base

            runOnUiThread(() -> textView2.setText(mensaje));

            JobScheduler scheduler = (JobScheduler) context.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            if (scheduler != null) {
                scheduler.cancel(JOB_ID);
                int result = scheduler.schedule(jobInfo);
                runOnUiThread(() ->
                        textView3.setText(result == JobScheduler.RESULT_SUCCESS
                                ? "Job programado al cambiar modo avión"
                                : "Fallo al programar el job en el servicio"));
            }
        }
    };

    // --------- RECEIVER: Cargador conectado/desconectado ----------
    private final BroadcastReceiver powerReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context ctx, Intent intent) {
            String a = intent.getAction();
            if (Intent.ACTION_POWER_CONNECTED.equals(a)) {
                runOnUiThread(() -> textPower.setText("Cargador: conectado"));
                JobInfo jobInfo = getJobInfoCustom(ctx,
                        true, // requiresCharging
                        JobInfo.NETWORK_TYPE_ANY,
                        2000, 5000,
                        "POWER_CONNECTED");
                scheduleOrCancel(ctx, jobInfo, true, "Job programado (POWER_CONNECTED)");
            } else if (Intent.ACTION_POWER_DISCONNECTED.equals(a)) {
                runOnUiThread(() -> textPower.setText("Cargador: desconectado"));
                scheduleOrCancel(ctx, null, false, "Job cancelado (POWER_DISCONNECTED)");
            }
        }
    };

    // --------- RECEIVER: Wi-Fi ON/OFF (o cambio de estado) ----------
    private final BroadcastReceiver wifiReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context ctx, Intent intent) {
            boolean wifi = isOnWifi(ctx);
            if (!wifi) {
                runOnUiThread(() -> textWifi.setText("Wi-Fi: conectado"));
                JobInfo jobInfo = getJobInfoCustom(ctx,
                        false,
                        JobInfo.NETWORK_TYPE_UNMETERED, // solo Wi-Fi/no medida
                        1500, 4000,
                        "WIFI_ON");
                scheduleOrCancel(ctx, jobInfo, true, "Job programado (WIFI_ON)");
            } else {
                runOnUiThread(() -> textWifi.setText("Wi-Fi: no disponible"));
                scheduleOrCancel(ctx, null, false, "Job cancelado (WIFI_OFF)");
            }
        }
    };

    // --------- RECEIVER: Headset enchufado/desenchufado ----------
    private final BroadcastReceiver headsetReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context ctx, Intent intent) {
            if (Intent.ACTION_HEADSET_PLUG.equals(intent.getAction())) {
                int state = intent.getIntExtra("state", -1); // 0=out, 1=in
                if (state == 1) {
                    runOnUiThread(() -> textHeadset.setText("Headset: conectado"));
                    JobInfo jobInfo = getJobInfoCustom(ctx,
                            false,
                            JobInfo.NETWORK_TYPE_ANY,
                            1000, 3000,
                            "HEADSET_IN");
                    scheduleOrCancel(ctx, jobInfo, true, "Job programado (HEADSET_IN)");
                } else if (state == 0) {
                    runOnUiThread(() -> textHeadset.setText("Headset: desconectado"));
                    scheduleOrCancel(ctx, null, false, "Job cancelado (HEADSET_OUT)");
                }
            }
        }
    };

    // --------- Helpers en tu mismo estilo ----------
    private void scheduleOrCancel(Context context, JobInfo jobInfo, boolean schedule, String uiMsg) {
        JobScheduler s = (JobScheduler) context.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        if (s != null) {
            s.cancel(JOB_ID);
            if (schedule && jobInfo != null) {
                int r = s.schedule(jobInfo);
                runOnUiThread(() ->
                        textView3.setText(r == JobScheduler.RESULT_SUCCESS ? uiMsg : "Fallo al programar"));
            } else {
                runOnUiThread(() -> textView3.setText(uiMsg));
            }
        }
    }

    private static JobInfo getJobInfo(Context context) {
        ComponentName componentName = new ComponentName(context, JobNotification.class);
        return new JobInfo.Builder(MainActivity.JOB_ID, componentName)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setMinimumLatency(2000)
                .setOverrideDeadline(5000)
                .setPersisted(false)
                .build();
    }

    // Versión parametrizable (para Wi-Fi/Power/Headset)
    private static JobInfo getJobInfoCustom(Context context,
                                            boolean requiresCharging,
                                            int networkType,
                                            long minLatencyMs,
                                            long deadlineMs,
                                            String triggerLabel) {
        ComponentName componentName = new ComponentName(context, JobNotification.class);
        PersistableBundle extras = new PersistableBundle();
        extras.putString("trigger", triggerLabel);
        return new JobInfo.Builder(MainActivity.JOB_ID, componentName)
                .setRequiredNetworkType(networkType)
                .setRequiresCharging(requiresCharging)
                .setMinimumLatency(minLatencyMs)
                .setOverrideDeadline(deadlineMs)
                .setPersisted(false)
                .setExtras(extras)
                .build();
    }

    private boolean isOnWifi(Context context) {
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return false;
        Network active = cm.getActiveNetwork();
        if (active == null) return false;
        NetworkCapabilities caps = cm.getNetworkCapabilities(active);
        return caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
    }

    @Override
    protected void onStart() {
        super.onStart();
        // Ya existente
        registerReceiver(airplaneReceiver, new IntentFilter(Intent.ACTION_AIRPLANE_MODE_CHANGED));

        // Power
        IntentFilter pf = new IntentFilter();
        pf.addAction(Intent.ACTION_POWER_CONNECTED);
        pf.addAction(Intent.ACTION_POWER_DISCONNECTED);
        registerReceiver(powerReceiver, pf);

        // Wi-Fi
        IntentFilter wf = new IntentFilter();
        wf.addAction(WifiManager.WIFI_STATE_CHANGED_ACTION);
        wf.addAction(WifiManager.NETWORK_STATE_CHANGED_ACTION);
        registerReceiver(wifiReceiver, wf);

        // Headset (dinámico)
        IntentFilter hf = new IntentFilter(Intent.ACTION_HEADSET_PLUG);
        registerReceiver(headsetReceiver, hf);
    }

    @Override
    protected void onStop() {
        super.onStop();
        unregisterReceiver(airplaneReceiver);
        unregisterReceiver(powerReceiver);
        unregisterReceiver(wifiReceiver);
        unregisterReceiver(headsetReceiver);
    }
}
