package com.stt.smartpower;

import android.Manifest;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.location.LocationManagerCompat;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.appbar.MaterialToolbar;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class EditarBitacoraActivity extends AppCompatActivity {
    private String uid;
    private long registroId;
    private BitacoraRepository repository;
    private EditarBitacoraViewModel model;
    private EditText lectura, observacion;
    private TextView coordenadas;
    private Button fecha, hora, guardar, capturar, quitar;
    private View progresoUbicacion;
    private final Calendar fechaLectura = Calendar.getInstance();
    private Double latitud, longitud;
    private boolean formularioListo, buscando;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private CancellationSignal ubicacionPendiente;
    private int solicitudUbicacion;
    private final Runnable tiempoAgotado = () -> {
        cancelarUbicacion();
        coordenadas.setText(R.string.bitacora_sin_senal);
    };

    private final ActivityResultLauncher<String[]> permisos = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                if (tienePermiso()) obtenerUbicacion();
                else coordenadas.setText(R.string.bitacora_permiso_denegado);
            });

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        uid = BitacoraSesion.usuario();
        if (!BitacoraSesion.comprobar(this, uid)) return;
        setContentView(R.layout.activity_editar_bitacora);
        registroId = getIntent().getLongExtra(BitacoraActivity.EXTRA_ID, 0);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(registroId == 0 ? R.string.bitacora_nueva : R.string.bitacora_editar);
        toolbar.setNavigationIcon(R.drawable.ic_bitacora_volver);
        toolbar.setNavigationIconTint(Color.WHITE);
        toolbar.setNavigationContentDescription(R.string.bitacora_volver);
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        repository = BitacoraRepository.getInstance(this);
        model = new ViewModelProvider(this).get(EditarBitacoraViewModel.class);
        lectura = findViewById(R.id.etLecturaLocal);
        observacion = findViewById(R.id.etObservacionLocal);
        coordenadas = findViewById(R.id.tvCoordenadasLocal);
        fecha = findViewById(R.id.btnFechaLocal);
        hora = findViewById(R.id.btnHoraLocal);
        guardar = findViewById(R.id.btnGuardarLectura);
        capturar = findViewById(R.id.btnCapturarUbicacion);
        quitar = findViewById(R.id.btnQuitarUbicacion);
        progresoUbicacion = findViewById(R.id.progresoUbicacion);
        fechaLectura.set(Calendar.SECOND, 0);
        fechaLectura.set(Calendar.MILLISECOND, 0);
        formularioListo = registroId == 0;
        if (state != null && state.getBoolean("formularioListo")) {
            formularioListo = true;
            fechaLectura.setTimeInMillis(state.getLong("fecha"));
            lectura.setText(state.getString("lectura", ""));
            observacion.setText(state.getString("observacion", ""));
            if (state.getBoolean("tieneUbicacion")) {
                latitud = state.getDouble("latitud"); longitud = state.getDouble("longitud");
            }
        }
        actualizarFecha();
        mostrarCoordenadas();
        fecha.setOnClickListener(v -> elegirFecha());
        hora.setOnClickListener(v -> new TimePickerDialog(this, (view, h, m) -> {
            fechaLectura.set(Calendar.HOUR_OF_DAY, h); fechaLectura.set(Calendar.MINUTE, m); actualizarFecha();
        }, fechaLectura.get(Calendar.HOUR_OF_DAY), fechaLectura.get(Calendar.MINUTE), true).show());
        guardar.setOnClickListener(v -> guardar());
        capturar.setOnClickListener(v -> {
            if (!BitacoraSesion.comprobar(this, uid)) return;
            if (tienePermiso()) obtenerUbicacion();
            else permisos.launch(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION});
        });
        quitar.setOnClickListener(v -> { cancelarUbicacion(); latitud = null; longitud = null; mostrarCoordenadas(); });
        findViewById(R.id.btnCancelarLectura).setOnClickListener(v -> finish());
        model.registro.observe(this, registro -> {
            if (registro == null || formularioListo) return;
            fechaLectura.setTimeInMillis(registro.fecha);
            lectura.setText(BigDecimal.valueOf(registro.lectura).stripTrailingZeros().toPlainString());
            observacion.setText(registro.observacion);
            latitud = registro.latitud; longitud = registro.longitud;
            formularioListo = true;
            actualizarFecha(); mostrarCoordenadas(); actualizarControles();
        });
        model.trabajando.observe(this, valor -> actualizarControles());
        model.error.observe(this, mensaje -> {
            if (mensaje == null) return;
            Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show(); model.error.setValue(null);
        });
        model.noDisponible.observe(this, valor -> {
            if (Boolean.TRUE.equals(valor)) { Toast.makeText(this, R.string.bitacora_no_disponible, Toast.LENGTH_LONG).show(); finish(); }
        });
        model.guardado.observe(this, id -> {
            if (id != null) { Toast.makeText(this, R.string.bitacora_guardada, Toast.LENGTH_SHORT).show(); setResult(RESULT_OK); finish(); }
        });
        model.cargar(repository, uid, registroId);
        actualizarControles();
    }

    @Override protected void onResume() {
        super.onResume();
        if (model != null) BitacoraSesion.comprobar(this, uid);
    }

    private void elegirFecha() {
        DatePickerDialog picker = new DatePickerDialog(this, (view, y, m, d) -> {
            fechaLectura.set(Calendar.YEAR, y); fechaLectura.set(Calendar.MONTH, m);
            fechaLectura.set(Calendar.DAY_OF_MONTH, d); actualizarFecha();
        }, fechaLectura.get(Calendar.YEAR), fechaLectura.get(Calendar.MONTH), fechaLectura.get(Calendar.DAY_OF_MONTH));
        picker.getDatePicker().setMinDate(1);
        picker.getDatePicker().setMaxDate(System.currentTimeMillis());
        picker.show();
    }

    private void actualizarFecha() {
        fecha.setText(getString(R.string.bitacora_fecha, new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(fechaLectura.getTime())));
        hora.setText(getString(R.string.bitacora_hora, new SimpleDateFormat("HH:mm", Locale.getDefault()).format(fechaLectura.getTime())));
    }

    private void actualizarControles() {
        boolean disponible = formularioListo && !Boolean.TRUE.equals(model.trabajando.getValue());
        guardar.setEnabled(disponible);
        fecha.setEnabled(disponible); hora.setEnabled(disponible);
        lectura.setEnabled(disponible); observacion.setEnabled(disponible);
        capturar.setEnabled(disponible && !buscando);
        quitar.setEnabled(disponible);
    }

    private void mostrarCoordenadas() {
        coordenadas.setText(latitud == null ? getString(R.string.bitacora_sin_ubicacion)
                : getString(R.string.bitacora_coordenadas, latitud, longitud));
        quitar.setVisibility(latitud == null ? View.GONE : View.VISIBLE);
    }

    private boolean tienePermiso() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private void obtenerUbicacion() {
        if (!tienePermiso() || !BitacoraSesion.comprobar(this, uid)) return;
        LocationManager manager = (LocationManager) getSystemService(LOCATION_SERVICE);
        if (manager == null || !LocationManagerCompat.isLocationEnabled(manager)) {
            coordenadas.setText(R.string.bitacora_gps_apagado); return;
        }
        boolean precisa = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        String provider = null;
        if (precisa && manager.getAllProviders().contains(LocationManager.GPS_PROVIDER)
                && manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) provider = LocationManager.GPS_PROVIDER;
        else if (manager.getAllProviders().contains(LocationManager.NETWORK_PROVIDER)
                && manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) provider = LocationManager.NETWORK_PROVIDER;
        else if (manager.getAllProviders().contains(LocationManager.GPS_PROVIDER)
                && manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) provider = LocationManager.GPS_PROVIDER;
        if (provider == null) { coordenadas.setText(R.string.bitacora_gps_apagado); return; }
        cancelarUbicacion();
        buscando = true;
        int solicitud = ++solicitudUbicacion;
        ubicacionPendiente = new CancellationSignal();
        progresoUbicacion.setVisibility(View.VISIBLE);
        coordenadas.setText(R.string.bitacora_buscando);
        actualizarControles();
        handler.postDelayed(tiempoAgotado, 25000);
        try {
            LocationManagerCompat.getCurrentLocation(manager, provider, ubicacionPendiente,
                    ContextCompat.getMainExecutor(this), location -> {
                        if (solicitud != solicitudUbicacion || isDestroyed() || isFinishing()) return;
                        cancelarUbicacion();
                        if (location == null) { coordenadas.setText(R.string.bitacora_sin_senal); return; }
                        latitud = location.getLatitude(); longitud = location.getLongitude();
                        mostrarCoordenadas();
                    });
        } catch (SecurityException | IllegalArgumentException e) {
            cancelarUbicacion(); coordenadas.setText(R.string.bitacora_permiso_denegado);
        }
    }

    private void cancelarUbicacion() {
        ++solicitudUbicacion;
        handler.removeCallbacks(tiempoAgotado);
        if (ubicacionPendiente != null) { ubicacionPendiente.cancel(); ubicacionPendiente = null; }
        buscando = false;
        if (progresoUbicacion != null) { progresoUbicacion.setVisibility(View.GONE); actualizarControles(); }
    }

    private void guardar() {
        if (!BitacoraSesion.comprobar(this, uid) || !formularioListo) return;
        try {
            RegistroBitacora registro = new RegistroBitacora(registroId, fechaLectura.getTimeInMillis(),
                    RegistroBitacora.interpretarLectura(lectura.getText().toString()),
                    observacion.getText().toString(), latitud, longitud);
            cancelarUbicacion();
            model.guardar(repository, uid, registro);
        } catch (IllegalArgumentException e) {
            lectura.setError(e.getMessage()); lectura.requestFocus();
        }
    }

    @Override protected void onSaveInstanceState(@NonNull Bundle state) {
        if (lectura != null) {
            state.putBoolean("formularioListo", formularioListo);
            state.putLong("fecha", fechaLectura.getTimeInMillis());
            state.putString("lectura", lectura.getText().toString());
            state.putString("observacion", observacion.getText().toString());
            state.putBoolean("tieneUbicacion", latitud != null);
            if (latitud != null) { state.putDouble("latitud", latitud); state.putDouble("longitud", longitud); }
        }
        super.onSaveInstanceState(state);
    }

    @Override protected void onStop() {
        if (buscando) { cancelarUbicacion(); coordenadas.setText(R.string.bitacora_busqueda_cancelada); }
        super.onStop();
    }
}
