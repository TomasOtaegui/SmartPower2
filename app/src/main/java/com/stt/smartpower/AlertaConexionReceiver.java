package com.stt.smartpower;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

public class AlertaConexionReceiver extends BroadcastReceiver {

    private static final String CHANNEL_ID = "smartpower_alertas";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                return;
            }
        }

        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel canal = new NotificationChannel(
                    CHANNEL_ID,
                    "Alertas SmartPower",
                    NotificationManager.IMPORTANCE_HIGH
            );
            canal.setDescription("Avisos de falta de comunicación con Arduino");
            manager.createNotificationChannel(canal);
        }

        Intent abrirApp = new Intent(context, MainActivity.class);
        abrirApp.putExtra("abrirRegistroManual", true);
        abrirApp.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                100,
                abrirApp,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle("Sin respuesta del Arduino")
                .setContentText("No ha llegado el SMS de consumo. Toca para hacer un registro manual.")
                .setStyle(new NotificationCompat.BigTextStyle()
                        .bigText("No ha llegado el reporte SMS de consumo desde tu dispositivo Arduino. Toca esta notificación para ingresar la lectura manualmente (Plan B)."))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        manager.notify(1001, builder.build());
    }
}