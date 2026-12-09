package com.vezir.namazvakti.ui.alarm;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import com.vezir.namazvakti.platform.compat.AlarmCompat;
import com.vezir.namazvakti.platform.receiver.AlarmReceiver;
import com.vezir.namazvakti.ui.common.UiInsetsHelper;

/**
 * Calar saat turundeki kurallar icin tam ekran / kilit ekrani ustu alarm ekrani.
 * APK'ya ses dosyasi eklemeden sistemin varsayilan alarm zilini calar.
 */
public class AlarmRingActivity extends Activity {

    public static final String EXTRA_TITLE = "alarm_title";
    public static final String EXTRA_MESSAGE = "alarm_message";
    public static final String EXTRA_NOTIFICATION_ID = "notification_id";

    private MediaPlayer mediaPlayer;
    private Vibrator vibrator;
    private TextView titleView;
    private TextView msgView;

    @SuppressWarnings("deprecation")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        } else {
            getWindow().addFlags(
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                            | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                            | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            );
        }

        final String title = getIntent().getStringExtra(EXTRA_TITLE);
        final String message = getIntent().getStringExtra(EXTRA_MESSAGE);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(Color.parseColor("#0F3D3E"));
        root.setPadding(48, 48, 48, 48);
        UiInsetsHelper.applySystemBarInsets(root);

        TextView appLabel = new TextView(this);
        appLabel.setText("Vezir Namaz Vakti");
        appLabel.setTextColor(Color.parseColor("#F4D06F"));
        appLabel.setTextSize(16);
        appLabel.setTypeface(null, Typeface.BOLD);
        appLabel.setGravity(Gravity.CENTER);
        root.addView(appLabel);

        titleView = new TextView(this);
        titleView.setText(title != null && !title.isEmpty() ? title : "Namaz Vakti Alarmı");
        titleView.setTextColor(Color.WHITE);
        titleView.setTextSize(26);
        titleView.setTypeface(null, Typeface.BOLD);
        titleView.setGravity(Gravity.CENTER);
        titleView.setPadding(0, 24, 0, 12);
        root.addView(titleView);

        msgView = new TextView(this);
        msgView.setText(message != null ? message : "");
        msgView.setTextColor(Color.parseColor("#E2E8F0"));
        msgView.setTextSize(17);
        msgView.setGravity(Gravity.CENTER);
        msgView.setPadding(0, 0, 0, 48);
        root.addView(msgView);

        int minTouchPx = Math.round(48 * getResources().getDisplayMetrics().density);
        Button dismissBtn = new Button(this);
        dismissBtn.setText("Kapat");
        dismissBtn.setTextSize(18);
        dismissBtn.setMinimumHeight(minTouchPx);
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        dLp.setMargins(0, 0, 0, 20);
        dismissBtn.setLayoutParams(dLp);
        dismissBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cancelNotification();
                stopAlarmMedia();
                finish();
            }
        });
        root.addView(dismissBtn);

        Button snoozeBtn = new Button(this);
        snoozeBtn.setText("5 dk Ertele");
        snoozeBtn.setTextSize(16);
        snoozeBtn.setMinimumHeight(minTouchPx);
        snoozeBtn.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));
        snoozeBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String currentTitle = getIntent().getStringExtra(EXTRA_TITLE);
                String currentMessage = getIntent().getStringExtra(EXTRA_MESSAGE);
                cancelNotification();
                scheduleSnooze(currentTitle, currentMessage);
                stopAlarmMedia();
                Toast.makeText(AlarmRingActivity.this, "5 dakika ertelendi.", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
        root.addView(snoozeBtn);

        setContentView(root);
        startAlarmMedia();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        cancelNotification();
        setIntent(intent);
        String newTitle = intent.getStringExtra(EXTRA_TITLE);
        String newMessage = intent.getStringExtra(EXTRA_MESSAGE);
        if (titleView != null) {
            titleView.setText(newTitle != null && !newTitle.isEmpty() ? newTitle : "Namaz Vakti Alarmı");
        }
        if (msgView != null) {
            msgView.setText(newMessage != null ? newMessage : "");
        }
    }

    private void cancelNotification() {
        int id = getIntent().getIntExtra(EXTRA_NOTIFICATION_ID, -1);
        if (id != -1) {
            android.app.NotificationManager nm = (android.app.NotificationManager)
                    getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                nm.cancel(id);
            }
        }
    }

    private void startAlarmMedia() {
        try {
            Uri uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            if (uri == null) {
                uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
            }
            if (uri == null) {
                uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            }
            if (uri != null) {
                mediaPlayer = new MediaPlayer();
                if (Build.VERSION.SDK_INT >= 21) {
                    mediaPlayer.setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build());
                } else {
                    mediaPlayer.setAudioStreamType(AudioManager.STREAM_ALARM);
                }
                mediaPlayer.setDataSource(this, uri);
                mediaPlayer.setLooping(true);
                mediaPlayer.prepare();
                mediaPlayer.start();
            }
        } catch (Exception ignored) {
        }

        try {
            vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (vibrator != null && vibrator.hasVibrator()) {
                long[] pattern = {0, 600, 400};
                if (Build.VERSION.SDK_INT >= 26) {
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0));
                } else {
                    vibrator.vibrate(pattern, 0);
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void stopAlarmMedia() {
        if (mediaPlayer != null) {
            try {
                if (mediaPlayer.isPlaying()) {
                    mediaPlayer.stop();
                }
                mediaPlayer.release();
            } catch (Exception ignored) {
            }
            mediaPlayer = null;
        }
        if (vibrator != null) {
            try {
                vibrator.cancel();
            } catch (Exception ignored) {
            }
        }
    }

    private void scheduleSnooze(String title, String message) {
        Intent intent = new Intent(this, AlarmReceiver.class);
        intent.putExtra(AlarmReceiver.EXTRA_PRAYER_NAME, title != null ? title : "Namaz Vakti");
        intent.putExtra(AlarmReceiver.EXTRA_PRAYER_TIME, message != null ? message : "Ertelenen alarm");
        intent.putExtra(AlarmReceiver.EXTRA_ALERT_TYPE, "ALARM_CLOCK");
        intent.putExtra(AlarmReceiver.EXTRA_IS_SNOOZE, true);

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent pi = PendingIntent.getBroadcast(this, 9999, intent, flags);
        AlarmCompat.scheduleAlarmClock(this, System.currentTimeMillis() + 5 * 60 * 1000L, pi);
    }

    @Override
    protected void onDestroy() {
        if (isFinishing()) {
            cancelNotification();
        }
        stopAlarmMedia();
        super.onDestroy();
    }
}
