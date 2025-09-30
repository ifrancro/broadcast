package com.example.broadcast_example;

import android.app.job.JobParameters;
import android.app.job.JobService;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class JobNotification extends JobService {

    @Override
    public boolean onStartJob(final JobParameters params) {
        final String trigger = params.getExtras() != null
                ? params.getExtras().getString("trigger", "N/A")
                : "N/A";

        ExecutorService executorService = Executors.newSingleThreadExecutor();
        executorService.execute(() -> {
            try {
                Thread.sleep(3000);
            } catch (InterruptedException e) {
                Log.e("JobNotificationStatus", "Hilo interrumpido");
                Thread.currentThread().interrupt();
            }
            Handler handler = new Handler(Looper.getMainLooper());
            handler.post(() ->
                    Toast.makeText(JobNotification.this,
                            "JobNotification ejecutado (" + trigger + ")",
                            Toast.LENGTH_SHORT).show()
            );
            jobFinished(params, false);
        });
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        // return true si quisieras reintentar cuando se interrumpe
        return false;
    }
}
