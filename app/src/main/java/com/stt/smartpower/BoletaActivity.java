package com.stt.smartpower;

import android.Manifest;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class BoletaActivity extends AppCompatActivity {

    private EditText etFechaBoleta, etHoraBoleta;
    private EditText etLecturaAnterior, etLecturaActual;
    private EditText etMontoElectricidad, etTransporte, etArriendo, etAdministracion;
    private LinearLayout contenedorOtrosCargos;
    private Button btnAgregarOtro, btnTomarFoto, btnGuardarBoleta;
    private ImageView ivPreviewBoleta;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private String rutaFotoLocal = "";

    private final Calendar calBoleta = Calendar.getInstance();
    private boolean fechaElegida = false;
    private boolean horaElegida = false;
    private final SimpleDateFormat formatoFecha = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
    private final SimpleDateFormat formatoFechaHora = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());

    private final ActivityResultLauncher<Void> launcherCamara =
            registerForActivityResult(new ActivityResultContracts.TakePicturePreview(), bitmap -> {
                if (bitmap != null) {
                    ivPreviewBoleta.setImageBitmap(bitmap);
                    ivPreviewBoleta.setVisibility(View.VISIBLE);
                    rutaFotoLocal = guardarFotoLocal(bitmap);
                }
            });

    private final ActivityResultLauncher<String> launcherPermisoCamara =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), concedido -> {
                if (concedido) {
                    launcherCamara.launch(null);
                } else {
                    Toast.makeText(this, "Se necesita permiso de cámara para la foto", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_boleta);

        DrawerLayout drawerLayout = findViewById(R.id.drawerLayout);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        NavigationView navigationView = findViewById(R.id.navigationView);
        MenuHelper.configurar(this, drawerLayout, toolbar, navigationView, "Registro de Boleta");

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        etFechaBoleta = findViewById(R.id.etFechaBoleta);
        etHoraBoleta = findViewById(R.id.etHoraBoleta);
        etLecturaAnterior = findViewById(R.id.etLecturaAnterior);
        etLecturaActual = findViewById(R.id.etLecturaActual);
        etMontoElectricidad = findViewById(R.id.etMontoElectricidad);
        etTransporte = findViewById(R.id.etTransporte);
        etArriendo = findViewById(R.id.etArriendo);
        etAdministracion = findViewById(R.id.etAdministracion);
        contenedorOtrosCargos = findViewById(R.id.contenedorOtrosCargos);
        btnAgregarOtro = findViewById(R.id.btnAgregarOtro);
        btnTomarFoto = findViewById(R.id.btnTomarFoto);
        btnGuardarBoleta = findViewById(R.id.btnGuardarBoleta);
        ivPreviewBoleta = findViewById(R.id.ivPreviewBoleta);

        etFechaBoleta.setOnClickListener(v -> mostrarSelectorFecha());
        etHoraBoleta.setOnClickListener(v -> mostrarSelectorHora());
        btnAgregarOtro.setOnClickListener(v -> agregarFilaOtroCargo());
        btnTomarFoto.setOnClickListener(v -> verificarPermisoCamara());
        btnGuardarBoleta.setOnClickListener(v -> validarYConfirmar());
    }

    private void mostrarSelectorFecha() {
        DatePickerDialog picker = new DatePickerDialog(
                this,
                (view, anio, mes, dia) -> {
                    calBoleta.set(Calendar.YEAR, anio);
                    calBoleta.set(Calendar.MONTH, mes);
                    calBoleta.set(Calendar.DAY_OF_MONTH, dia);
                    fechaElegida = true;
                    etFechaBoleta.setText(formatoFecha.format(calBoleta.getTime()));
                },
                calBoleta.get(Calendar.YEAR),
                calBoleta.get(Calendar.MONTH),
                calBoleta.get(Calendar.DAY_OF_MONTH)
        );
        picker.show();
    }

    private void mostrarSelectorHora() {
        TimePickerDialog picker = new TimePickerDialog(
                this,
                (view, hora, minuto) -> {
                    calBoleta.set(Calendar.HOUR_OF_DAY, hora);
                    calBoleta.set(Calendar.MINUTE, minuto);
                    calBoleta.set(Calendar.SECOND, 0);
                    horaElegida = true;
                    etHoraBoleta.setText(String.format(Locale.getDefault(), "%02d:%02d", hora, minuto));
                },
                calBoleta.get(Calendar.HOUR_OF_DAY),
                calBoleta.get(Calendar.MINUTE),
                true
        );
        picker.show();
    }

    private void agregarFilaOtroCargo() {
        LinearLayout fila = new LinearLayout(this);
        fila.setOrientation(LinearLayout.HORIZONTAL);
        fila.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        EditText etConcepto = new EditText(this);
        etConcepto.setHint("Concepto");
        etConcepto.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.5f));

        EditText etMonto = new EditText(this);
        etMonto.setHint("Monto ($)");
        etMonto.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        etMonto.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Button btnQuitar = new Button(this);
        btnQuitar.setText("X");
        btnQuitar.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        btnQuitar.setOnClickListener(v -> contenedorOtrosCargos.removeView(fila));

        fila.addView(etConcepto);
        fila.addView(etMonto);
        fila.addView(btnQuitar);
        contenedorOtrosCargos.addView(fila);
    }

    private void verificarPermisoCamara() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            launcherCamara.launch(null);
        } else {
            launcherPermisoCamara.launch(Manifest.permission.CAMERA);
        }
    }

    private String guardarFotoLocal(Bitmap bitmap) {
        File archivo = new File(getFilesDir(), "boleta_" + System.currentTimeMillis() + ".jpg");
        try (FileOutputStream out = new FileOutputStream(archivo)) {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out);
            Toast.makeText(this, "Foto guardada en el teléfono", Toast.LENGTH_SHORT).show();
            return archivo.getAbsolutePath();
        } catch (IOException e) {
            Toast.makeText(this, "No se pudo guardar la foto", Toast.LENGTH_SHORT).show();
            return "";
        }
    }

    private void validarYConfirmar() {
        if (!fechaElegida) {
            Toast.makeText(this, "Selecciona la fecha de la boleta", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!horaElegida) {
            Calendar ahora = Calendar.getInstance();
            calBoleta.set(Calendar.HOUR_OF_DAY, ahora.get(Calendar.HOUR_OF_DAY));
            calBoleta.set(Calendar.MINUTE, ahora.get(Calendar.MINUTE));
            calBoleta.set(Calendar.SECOND, 0);
        }

        String sAnt = etLecturaAnterior.getText().toString().trim();
        String sAct = etLecturaActual.getText().toString().trim();
        String sElec = etMontoElectricidad.getText().toString().trim();
        String sTrans = etTransporte.getText().toString().trim();
        String sArr = etArriendo.getText().toString().trim();
        String sAdm = etAdministracion.getText().toString().trim();

        if (sAnt.isEmpty() || sAct.isEmpty() || sElec.isEmpty() || sTrans.isEmpty() || sArr.isEmpty() || sAdm.isEmpty()) {
            Toast.makeText(this, "Completa todos los campos obligatorios", Toast.LENGTH_SHORT).show();
            return;
        }

        double lecAnterior, lecActual, montoElec, transporte, arriendo, administracion;
        try {
            lecAnterior = Double.parseDouble(sAnt);
            lecActual = Double.parseDouble(sAct);
            montoElec = Double.parseDouble(sElec);
            transporte = Double.parseDouble(sTrans);
            arriendo = Double.parseDouble(sArr);
            administracion = Double.parseDouble(sAdm);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Ingresa valores numéricos válidos", Toast.LENGTH_SHORT).show();
            return;
        }

        if (lecAnterior < 0 || lecActual < 0 || montoElec < 0 || transporte < 0 || arriendo < 0 || administracion < 0) {
            Toast.makeText(this, "No se permiten números negativos en los campos", Toast.LENGTH_LONG).show();
            return;
        }

        if (lecActual <= lecAnterior) {
            Toast.makeText(this, "La lectura actual debe ser mayor a la anterior", Toast.LENGTH_LONG).show();
            return;
        }

        List<Object> otrosCargos = new ArrayList<>();
        double sumaOtros = 0.0;

        for (int i = 0; i < contenedorOtrosCargos.getChildCount(); i++) {
            LinearLayout fila = (LinearLayout) contenedorOtrosCargos.getChildAt(i);
            EditText etConcepto = (EditText) fila.getChildAt(0);
            EditText etMonto = (EditText) fila.getChildAt(1);

            String concepto = etConcepto.getText().toString().trim();
            String sMonto = etMonto.getText().toString().trim();

            if (concepto.isEmpty() || sMonto.isEmpty()) {
                Toast.makeText(this, "Completa o elimina los campos vacíos en Otros cargos", Toast.LENGTH_SHORT).show();
                return;
            }

            double montoOtro;
            try {
                montoOtro = Double.parseDouble(sMonto);
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Monto inválido en Otros cargos", Toast.LENGTH_SHORT).show();
                return;
            }

            if (montoOtro < 0) {
                Toast.makeText(this, "No se permiten números negativos en Otros cargos", Toast.LENGTH_LONG).show();
                return;
            }

            Map<String, Object> item = new HashMap<>();
            item.put("concepto", concepto);
            item.put("monto", montoOtro);
            otrosCargos.add(item);
            sumaOtros += montoOtro;
        }

        double kwhMes = lecActual - lecAnterior;
        double valorKwh = montoElec / kwhMes;
        double totalBoleta = montoElec + transporte + arriendo + administracion + sumaOtros;

        String resumen = String.format(Locale.getDefault(),
                "Fecha y hora: %s\n" +
                        "Consumo del mes: %.2f kWh\n" +
                        "Costo estimado por kWh: $%.2f\n\n" +
                        "Electricidad: $%.0f\n" +
                        "Transporte: $%.0f\n" +
                        "Arriendo medidor: $%.0f\n" +
                        "Administración: $%.0f\n" +
                        "Otros cargos: $%.0f\n" +
                        "Total Boleta: $%.0f\n\n" +
                        "Foto respaldo: %s",
                formatoFechaHora.format(calBoleta.getTime()),
                kwhMes, valorKwh, montoElec, transporte, arriendo, administracion, sumaOtros, totalBoleta,
                rutaFotoLocal.isEmpty() ? "No adjunta" : "Guardada en el teléfono");

        new AlertDialog.Builder(this)
                .setTitle("Confirmar Datos de Boleta")
                .setMessage(resumen)
                .setPositiveButton("Confirmar y Guardar", (dialog, which) ->
                        guardarEnFirestore(lecAnterior, lecActual, kwhMes, montoElec, valorKwh,
                                transporte, arriendo, administracion, otrosCargos, totalBoleta))
                .setNegativeButton("Revisar", null)
                .show();
    }

    private void guardarEnFirestore(double lecAnterior, double lecActual, double kwhMes,
                                    double montoElec, double valorKwh, double transporte,
                                    double arriendo, double administracion,
                                    List<Object> otrosCargos, double totalBoleta) {

        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        btnGuardarBoleta.setEnabled(false);

        Map<String, Object> datosBoleta = new HashMap<>();
        datosBoleta.put("fecha", calBoleta.getTime());
        datosBoleta.put("lecturaAnterior", lecAnterior);
        datosBoleta.put("lecturaActual", lecActual);
        datosBoleta.put("kwhMes", kwhMes);
        datosBoleta.put("montoElectricidad", montoElec);
        datosBoleta.put("valorKwh", valorKwh);
        datosBoleta.put("transporte", transporte);
        datosBoleta.put("arriendo", arriendo);
        datosBoleta.put("administracion", administracion);
        datosBoleta.put("otrosCargos", otrosCargos);
        datosBoleta.put("totalBoleta", totalBoleta);
        datosBoleta.put("rutaFotoLocal", rutaFotoLocal);

        String uid = user.getUid();

        db.collection("usuarios").document(uid).collection("boletas")
                .add(datosBoleta)
                .addOnSuccessListener(docRef -> {
                    Map<String, Object> actualizarUsuario = new HashMap<>();
                    actualizarUsuario.put("valorKwhActual", valorKwh);
                    actualizarUsuario.put("ultimaLecturaMedidor", lecActual);
                    actualizarUsuario.put("onboardingCompleto", true);

                    db.collection("usuarios").document(uid)
                            .set(actualizarUsuario, SetOptions.merge())
                            .addOnSuccessListener(aVoid -> {
                                Toast.makeText(this, "Boleta registrada correctamente", Toast.LENGTH_SHORT).show();
                                startActivity(new Intent(BoletaActivity.this, MainActivity.class));
                                finish();
                            })
                            .addOnFailureListener(e -> {
                                btnGuardarBoleta.setEnabled(true);
                                Toast.makeText(this, "Error al actualizar perfil: " + e.getMessage(), Toast.LENGTH_LONG).show();
                            });
                })
                .addOnFailureListener(e -> {
                    btnGuardarBoleta.setEnabled(true);
                    Toast.makeText(this, "Error al guardar boleta: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }
}