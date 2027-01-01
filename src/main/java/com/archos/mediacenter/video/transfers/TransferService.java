package com.archos.mediacenter.video.transfers;

import android.annotation.SuppressLint;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;
import android.os.SystemClock;
import androidx.core.app.NotificationCompat;
import androidx.core.app.ServiceCompat;
import androidx.core.content.ContextCompat;
import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.data.BackgroundWork;
import com.archos.mediacenter.video.diagnostics.Diagnostics;

/**
 * Keeps the app and the device going while something is being copied, also with the TV in standby (TRANSFERS.md, the
 * technical check): a foreground job, so Android leaves the app alone, and a wake lock, so the processor stays on
 * with the screen off. Both end with the queue. A copy waiting for a connection sets an alarm instead, so a server
 * that is away all night doesn't keep the device up.
 */
public final class TransferService extends Service
{
    private static final String CHANNEL = "supernova_transfers";
    private static final int NOTIFICATION = 21;
    /** Renewed while copies run; if the queue ever dies, the device may sleep again after this. */
    private static final long AWAKE_MS = 15 * 60_000;
    private static final long RENEW_MS = 5 * 60_000;

    private static TransferService current;
    private static boolean wanted;
    /** Android said no last time: said once, however often it is asked again. */
    private static boolean refused;
    private static long alarm;
    private static boolean channelMade;

    private PowerManager.WakeLock processor;
    private WifiManager.WifiLock wifi;
    private long renewed;
    /** The last start Android has told this service of; 0 until the first. */
    private int lastStart;

    /** Called by the queue whenever it looks round. */
    static synchronized void keep(Context context, boolean running, long nextTry)
    {
        if (running && !wanted)
        {
            wanted = start(context);
        }
        if (running && current != null)
        {
            current.stayAwake();
        }
        if (!running && wanted)
        {
            wanted = false;
            if (current != null)
            {
                current.finish();
            }
        }
        if (!running && nextTry != alarm)
        {
            alarm = nextTry;
            wake(context, nextTry);
        }
    }

    private static boolean start(Context context)
    {
        try
        {
            channel(context);
            ContextCompat.startForegroundService(context, new Intent(context, TransferService.class));
            refused = false;
            return true;
        }
        catch (IllegalStateException inTheBackground)
        {
            // Android 12 and later refuse it from the background: the copy still runs while the app does.
            if (!refused)
            {
                Diagnostics.event("transfer_service_refused", "reason", inTheBackground.getClass().getSimpleName());
            }
            refused = true;
            return false;
        }
    }

    private static void wake(Context context, long at)
    {
        AlarmManager alarms = (AlarmManager) context.getSystemService(ALARM_SERVICE);
        if (alarms == null)
        {
            return;
        }
        Intent intent = new Intent(context, TransferService.class);
        PendingIntent call = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
            ? PendingIntent.getForegroundService(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
            : PendingIntent.getService(context, 0, intent, PendingIntent.FLAG_IMMUTABLE);
        if (at == 0)
        {
            alarms.cancel(call);
            return;
        }
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, call);
    }

    @Override public IBinder onBind(Intent intent)
    {
        return null;
    }

    @Override public void onCreate()
    {
        super.onCreate();
        synchronized (TransferService.class)
        {
            current = this;
        }
        PowerManager power = (PowerManager) getSystemService(POWER_SERVICE);
        processor = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Supernova:transfers");
        processor.setReferenceCounted(false);
        wifi = wifi();
        // #314: asked of Android off the screen's own thread; Home stood still for a second as copies began.
        BackgroundWork.run(() -> {
            synchronized (TransferService.class)
            {
                if (current == this)
                {
                    stayAwake();
                }
            }
        });
    }

    @SuppressWarnings("deprecation") // The low-latency kind only works with the screen on: this is for standby.
    private WifiManager.WifiLock wifi()
    {
        WifiManager manager = (WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE);
        if (manager == null)
        {
            return null;
        }
        WifiManager.WifiLock lock =
            manager.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "Supernova:transfers");
        lock.setReferenceCounted(false);
        return lock;
    }

    private void stayAwake()
    {
        long now = SystemClock.elapsedRealtime();
        if (renewed != 0 && now - renewed < RENEW_MS)
        {
            return;
        }
        renewed = now;
        processor.acquire(AWAKE_MS);
        if (wifi != null)
        {
            wifi.acquire();
        }
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId)
    {
        ServiceCompat.startForeground(this, NOTIFICATION, notification(),
            Build.VERSION.SDK_INT >= 29 ? ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC : 0);
        boolean needed;
        synchronized (TransferService.class)
        {
            // An alarm starts the service without the queue asking: it may be nothing after all.
            alarm = 0;
            needed = wanted;
            wanted = true;
            lastStart = startId;
        }
        Diagnostics.event("transfer_service", "started_by", needed ? "queue" : "alarm", "screen_on", screenOn());
        Transfers.of(this).lookRoundSoon();
        return START_NOT_STICKY;
    }

    private boolean screenOn()
    {
        PowerManager power = (PowerManager) getSystemService(POWER_SERVICE);
        return power != null && power.isInteractive();
    }

    /** Low importance and silent: Android wants one for a foreground job; nothing about copies is ever announced. */
    private Notification notification()
    {
        channel(this);
        return new NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.nova_notification)
            .setContentTitle("Copying to this device")
            .setContentText("Follow it in Files › Transfers")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setSilent(true)
            .build();
    }

    /** Made once, by the queue before it starts the service, so the screen's own thread rarely asks for it. */
    private static synchronized void channel(Context context)
    {
        if (channelMade || Build.VERSION.SDK_INT < Build.VERSION_CODES.O)
        {
            return;
        }
        NotificationChannel channel =
            new NotificationChannel(CHANNEL, "Copies to this device", NotificationManager.IMPORTANCE_LOW);
        channel.setSound(null, null);
        channel.enableVibration(false);
        channel.setShowBadge(false);
        NotificationManager notifications =
            (NotificationManager) context.getSystemService(NOTIFICATION_SERVICE);
        if (notifications != null)
        {
            notifications.createNotificationChannel(channel);
            channelMade = true;
        }
    }

    /**
     * Android ends the whole app when a service it was asked for stops before it has shown its notification (#390): a
     * copy that stops as it begins did just that. A start that is still on its way is left to {@link #onStartCommand},
     * which looks round again and ends here if there is nothing to do.
     */
    private void finish()
    {
        if (lastStart == 0)
        {
            return;
        }
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE);
        stopSelf(lastStart);
    }

    /** Android 15 and later allow a job like this six hours a day; the copy goes on while the app is open. */
    @SuppressLint("NewApi")
    @Override public void onTimeout(int startId, int type)
    {
        Diagnostics.event("transfer_service_timeout");
        synchronized (TransferService.class)
        {
            wanted = false;
        }
        finish();
    }

    @Override public void onDestroy()
    {
        synchronized (TransferService.class)
        {
            current = null;
        }
        if (processor.isHeld())
        {
            processor.release();
        }
        if (wifi != null && wifi.isHeld())
        {
            wifi.release();
        }
        super.onDestroy();
    }
}
