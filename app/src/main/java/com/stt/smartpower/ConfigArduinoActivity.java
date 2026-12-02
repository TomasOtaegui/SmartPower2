package com.stt.smartpower;

import android.Manifest;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ConfigArduinoActivity extends AppCompatActivity {

    private EditText etNumeroArduino, etHorasAlerta;
    private TextView tvEstadoPermisos;
    private Button btnGuardarConfig, btnPermisos, btnSolicitarLectura, btnSimularFallo;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private SharedPreferences prefs;

    private final ActivityResultLauncher<String[]> launcherPermisos =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), resultados -> {
                actualizarEstadoPermisos();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_config_arduino);

        DrawerLayout drawerLayout = findViewById(R.id.drawerLayout);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        NavigationView navigationView = findViewById(R.id.navigationView);
        MenuHelper.configurar(this, drawerLayout, toolbar, navigationView, "Configurar Arduino");

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        prefs = getSharedPreferences("SmartPowerPrefs", MODE_PRIVATE);

        etNumeroArduino = findViewById(R.id.etNumeroArduino);
        etHorasAlerta = findViewById(R.id.etHorasAlerta);
        tvEstadoPermisos = findViewById(R.id.tvEstadoPermisos);
        btnGuardarConfig = findViewById(R.id.btnGuardarConfig);
        btnPermisos = findViewById(R.id.btnPermisos);
        btnSolicitarLectura = findViewById(R.id.btnSolicitarLectura);
        btnSimularFallo = findViewById(R.id.btnSimularFallo);

        cargarConfiguracion();
        actualizarEstadoPermisos();

        btnGuardarConfig.setOnClickListener(v -> guardarConfiguracion());
        btnPermisos.setOnClickListener(v -> solicitarPermisos());
        btnSolicitarLectura.setOnClickListener(v -> enviarSmsConsulta());
        btnSimularFallo.setOnClickListener(v -> simularAlertaFallo());
    }

    private void cargarConfiguracion() {
        String numeroLocal = prefs.getString("numeroArduino", "");
        int horasLocal = prefs.getInt("horasAlerta", 24);

        if (!numeroLocal.isEmpty()) {
            etNumeroArduino.setText(numeroLocal);
        }
        etHorasAlerta.setText(String.valueOf(horasLocal));

        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        db.collection("usuarios").document(user.getUid()).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        String numeroNube = doc.getString("numeroArduino");
                        if (numeroNube != null && !numeroNube.isEmpty()) {
                            etNumeroArduino.setText(numeroNube);
                            prefs.edit().putString("numeroArduino", numeroNube).apply();
                        }
                        Long horasNube = doc.getLong("horasAlerta");
                        if (horasNube != null && horasNube > 0) {
                            etHorasAlerta.setText(String.valueOf(horasNube));
                            prefs.edit().putInt("horasAlerta", horasNube.intValue()).apply();
                        }
                    }
                });
    }

    private void guardarConfiguracion() {
        String numero = etNumeroArduino.getText().toString().trim().replace(" ", "");
        String sHoras = etHorasAlerta.getText().toString().trim();

        if (numero.length() < 8) {
            Toast.makeText(this, "Ingresa un número válido para el Arduino", Toast.LENGTH_SHORT).show();
            return;
        }

        int horas;
        try {
            horas = Integer.parseInt(sHoras);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Ingresa un número válido de horas", Toast.LENGTH_SHORT).show();
            return;
        }

        if (horas <= 0) {
            Toast.makeText(this, "Las horas deben ser mayores a 0", Toast.LENGTH_SHORT).show();
            return;
        }

        prefs.edit()
                .putString("numeroArduino", numero)
                .putInt("horasAlerta", horas)
                .apply();

        programarAlertaSinRespuesta(this, horas);

        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "Configuración guardada localmente", Toast.LENGTH_SHORT).show();
            return;
        }

        btnGuardarConfig.setEnabled(false);
        Map<String, Object> datos = new HashMap<>();
        datos.put("numeroArduino", numero);
        datos.put("horasAlerta", horas);

        db.collection("usuarios").document(user.getUid())
                .set(datos, SetOptions.merge())
                .addOnSuccessListener(aVoid -> {
                    btnGuardarConfig.setEnabled(true);
                    Toast.makeText(this, "Configuración guardada y alerta programada", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    btnGuardarConfig.setEnabled(true);
                    Toast.makeText(this, "Error al guardar: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    public static void programarAlertaSinRespuesta(Context context, int horas) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Intent intent = new Intent(context, AlertaConexionReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                200,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        long tiempoDisparo = System.currentTimeMillis() + (horas * 60L * 60L * 1000L);
        alarmManager.set(AlarmManager.RTC_WAKEUP, tiempoDisparo, pendingIntent);
    }

    private void solicitarPermisos() {
        List<String> permisos = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permisos.add(Manifest.permission.POST_NOTIFICATIONS);
        }
        if (!permisos.isEmpty()) {
            launcherPermisos.launch(permisos.toArray(new String[0]));
        }
    }

    private void actualizarEstadoPermisos() {
        boolean notif = true;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notif = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
        }

        if (notif) {
            tvEstadoPermisos.setText("Estado: Permisos de Notificaciones activos");
            tvEstadoPermisos.setTextColor(Color.parseColor("#2E7D32"));
            btnPermisos.setEnabled(false);
        } else {
            tvEstadoPermisos.setText("Estado: Falta permiso de Notificaciones");
            tvEstadoPermisos.setTextColor(Color.parseColor("#C62828"));
            btnPermisos.setEnabled(true);
        }
    }

    private void enviarSmsConsulta() {
        Toast.makeText(this, "Envío SMS desactivado temporalmente por seguridad de Android", Toast.LENGTH_LONG).show();
    }

    private void simularAlertaFallo() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Activa el permiso de notificaciones primero", Toast.LENGTH_SHORT).show();
                solicitarPermisos();
                return;
            }
        }
        Intent intent = new Intent(this, AlertaConexionReceiver.class);
        sendBroadcast(intent);
        Toast.makeText(this, "Notificación de prueba enviada", Toast.LENGTH_SHORT).show();
    }
}