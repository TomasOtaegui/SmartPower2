package com.stt.smartpower;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.navigation.NavigationView;
import com.google.android.material.tabs.TabLayout;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.SetOptions;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private DrawerLayout drawerLayout;
    private NavigationView navigationView;
    private MaterialToolbar toolbar;
    private TabLayout tabLayoutPeriodo;

    private TextView tvSubtituloPeriodo, tvTotalPesos, tvTarifaKwh, tvTotalKwh, tvUltimaLectura;
    private TableLayout tablaConsumos, tablaTransporte, tablaBoletas;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    private double valorKwhActual = 0.0;
    private double ultimaLecturaMedidor = 0.0;

    private final List<ConsumoItem> listaConsumos = new ArrayList<>();
    private final List<BoletaItem> listaBoletas = new ArrayList<>();
    private boolean abrirManualPendiente = false;
    private int periodoActual = 0;

    private final SimpleDateFormat formatoFecha = new SimpleDateFormat("dd/MM/yy", Locale.getDefault());
    private final SimpleDateFormat formatoFechaLarga = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
    private final SimpleDateFormat formatoFechaHora = new SimpleDateFormat("dd/MM HH:mm", Locale.getDefault());

    private static class ConsumoItem {
        Date fecha;
        double kwh;
        double costo;
        String origen;
    }

    private static class BoletaItem {
        Date fecha;
        double transporte;
        double arriendo;
        double administracion;
        double total;
        double valorKwh;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        if (mAuth.getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        drawerLayout = findViewById(R.id.drawerLayout);
        navigationView = findViewById(R.id.navigationView);
        toolbar = findViewById(R.id.toolbar);
        tabLayoutPeriodo = findViewById(R.id.tabLayoutPeriodo);

        tvSubtituloPeriodo = findViewById(R.id.tvSubtituloPeriodo);
        tvTotalPesos = findViewById(R.id.tvTotalPesos);
        tvTarifaKwh = findViewById(R.id.tvTarifaKwh);
        tvTotalKwh = findViewById(R.id.tvTotalKwh);
        tvUltimaLectura = findViewById(R.id.tvUltimaLectura);

        tablaConsumos = findViewById(R.id.tablaConsumos);
        tablaTransporte = findViewById(R.id.tablaTransporte);
        tablaBoletas = findViewById(R.id.tablaBoletas);

        configurarMenuLateral();
        configurarPestanas();

        abrirManualPendiente = getIntent().getBooleanExtra("abrirRegistroManual", false);
    }

    @Override
    protected void onResume() {
        super.onResume();
        cargarDatosUsuario();
        cargarBoletas();
        cargarConsumos();
    }

    private void configurarMenuLateral() {
        MenuHelper.configurar(this, drawerLayout, toolbar, navigationView, "SmartPower");
    }

    public void abrirRegistroManualDesdeMenu() {
        mostrarDialogoRegistroManual();
    }

    private void configurarPestanas() {
        tabLayoutPeriodo.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                periodoActual = tab.getPosition();
                actualizarEstadisticasConsumo();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void cargarDatosUsuario() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        db.collection("usuarios").document(user.getUid()).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        Double tarifa = doc.getDouble("valorKwhActual");
                        Double lectura = doc.getDouble("ultimaLecturaMedidor");

                        valorKwhActual = tarifa != null ? tarifa : 0.0;
                        ultimaLecturaMedidor = lectura != null ? lectura : 0.0;

                        tvTarifaKwh.setText(String.format(Locale.getDefault(),
                                "Tarifa sector: $%.2f / kWh", valorKwhActual));
                        tvUltimaLectura.setText(String.format(Locale.getDefault(),
                                "%.0f kWh", ultimaLecturaMedidor));

                        if (abrirManualPendiente) {
                            abrirManualPendiente = false;
                            mostrarDialogoRegistroManual();
                        }
                    }
                });
    }

    private void cargarBoletas() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        db.collection("usuarios").document(user.getUid()).collection("boletas")
                .orderBy("fecha", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    listaBoletas.clear();
                    for (QueryDocumentSnapshot doc : querySnapshot) {
                        BoletaItem item = new BoletaItem();
                        Timestamp ts = doc.getTimestamp("fecha");
                        item.fecha = ts != null ? ts.toDate() : new Date();
                        item.transporte = obtenerDouble(doc, "transporte");
                        item.arriendo = obtenerDouble(doc, "arriendo");
                        item.administracion = obtenerDouble(doc, "administracion");
                        item.total = obtenerDouble(doc, "totalBoleta");
                        item.valorKwh = obtenerDouble(doc, "valorKwh");
                        listaBoletas.add(item);
                    }
                    dibujarTablasBoletas();
                });
    }

    private void cargarConsumos() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        db.collection("usuarios").document(user.getUid()).collection("consumos")
                .orderBy("fecha", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    listaConsumos.clear();
                    for (QueryDocumentSnapshot doc : querySnapshot) {
                        ConsumoItem item = new ConsumoItem();
                        Timestamp ts = doc.getTimestamp("fecha");
                        item.fecha = ts != null ? ts.toDate() : new Date();
                        item.kwh = obtenerDouble(doc, "kwh");
                        item.costo = obtenerDouble(doc, "costoEstimado");
                        String origen = doc.getString("origen");
                        item.origen = origen != null ? origen : "MANUAL";
                        listaConsumos.add(item);
                    }
                    actualizarEstadisticasConsumo();
                });
    }

    private void actualizarEstadisticasConsumo() {
        String[] nombresPeriodo = {"Diario", "Semanal", "Mensual", "Anual"};
        tvSubtituloPeriodo.setText("Total Estimado (" + nombresPeriodo[periodoActual] + ")");

        Calendar hoy = Calendar.getInstance();
        double sumaKwh = 0.0;
        double sumaPesos = 0.0;

        tablaConsumos.removeAllViews();
        agregarFilaTabla(tablaConsumos, true, "Fecha/Hora", "kWh", "Costo ($)", "Origen");

        int filasAgregadas = 0;

        for (ConsumoItem item : listaConsumos) {
            if (perteneceAlPeriodo(item.fecha, hoy, periodoActual)) {
                sumaKwh += item.kwh;
                sumaPesos += item.costo;
                agregarFilaTabla(tablaConsumos, false,
                        formatoFechaHora.format(item.fecha),
                        String.format(Locale.getDefault(), "%.2f", item.kwh),
                        String.format(Locale.getDefault(), "$%.0f", item.costo),
                        item.origen);
                filasAgregadas++;
            }
        }

        if (filasAgregadas == 0) {
            agregarFilaTabla(tablaConsumos, false, "Sin registros", "-", "-", "-");
        }

        tvTotalPesos.setText(String.format(Locale.getDefault(), "$%.0f", sumaPesos));
        tvTotalKwh.setText(String.format(Locale.getDefault(), "%.2f kWh", sumaKwh));
    }

    private boolean perteneceAlPeriodo(Date fechaItem, Calendar hoy, int periodo) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(fechaItem);

        if (periodo == 0) {
            return cal.get(Calendar.YEAR) == hoy.get(Calendar.YEAR)
                    && cal.get(Calendar.DAY_OF_YEAR) == hoy.get(Calendar.DAY_OF_YEAR);
        } else if (periodo == 1) {
            long diff = hoy.getTimeInMillis() - cal.getTimeInMillis();
            return diff >= 0 && diff <= 7L * 24 * 60 * 60 * 1000;
        } else if (periodo == 2) {
            return cal.get(Calendar.YEAR) == hoy.get(Calendar.YEAR)
                    && cal.get(Calendar.MONTH) == hoy.get(Calendar.MONTH);
        } else {
            return cal.get(Calendar.YEAR) == hoy.get(Calendar.YEAR);
        }
    }

    private void dibujarTablasBoletas() {
        tablaTransporte.removeAllViews();
        agregarFilaTabla(tablaTransporte, true, "Fecha", "Transporte ($)", "$/kWh");

        tablaBoletas.removeAllViews();
        agregarFilaTabla(tablaBoletas, true, "Fecha", "Arriendo", "Admin", "Total");

        if (listaBoletas.isEmpty()) {
            agregarFilaTabla(tablaTransporte, false, "Sin datos", "-", "-");
            agregarFilaTabla(tablaBoletas, false, "Sin datos", "-", "-", "-");
            return;
        }

        for (BoletaItem b : listaBoletas) {
            String f = formatoFecha.format(b.fecha);
            agregarFilaTabla(tablaTransporte, false,
                    f,
                    String.format(Locale.getDefault(), "$%.0f", b.transporte),
                    String.format(Locale.getDefault(), "$%.1f", b.valorKwh));

            agregarFilaTabla(tablaBoletas, false,
                    f,
                    String.format(Locale.getDefault(), "$%.0f", b.arriendo),
                    String.format(Locale.getDefault(), "$%.0f", b.administracion),
                    String.format(Locale.getDefault(), "$%.0f", b.total));
        }
    }

    private void agregarFilaTabla(TableLayout tabla, boolean esCabecera, String... columnas) {
        TableRow fila = new TableRow(this);
        fila.setPadding(0, 8, 0, 8);
        if (esCabecera) {
            fila.setBackgroundColor(Color.parseColor("#E3F2FD"));
        }

        for (String texto : columnas) {
            TextView tv = new TextView(this);
            tv.setText(texto);
            tv.setPadding(8, 4, 8, 4);
            tv.setTextSize(13f);
            tv.setTextColor(Color.parseColor("#212121"));
            if (esCabecera) {
                tv.setTypeface(null, Typeface.BOLD);
            }
            fila.addView(tv);
        }
        tabla.addView(fila);
    }

    private void mostrarDialogoRegistroManual() {
        LinearLayout contenedor = new LinearLayout(this);
        contenedor.setOrientation(LinearLayout.VERTICAL);
        contenedor.setPadding(48, 16, 48, 0);

        EditText etNuevaLectura = new EditText(this);
        etNuevaLectura.setHint("Nueva lectura del medidor (kWh)");
        etNuevaLectura.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        Calendar calManual = Calendar.getInstance();

        EditText etFechaManual = new EditText(this);
        etFechaManual.setHint("Fecha de toma (dd/MM/yyyy)");
        etFechaManual.setText(formatoFechaLarga.format(calManual.getTime()));
        etFechaManual.setFocusable(false);
        etFechaManual.setClickable(true);
        etFechaManual.setInputType(InputType.TYPE_NULL);

        etFechaManual.setOnClickListener(v -> {
            DatePickerDialog datePicker = new DatePickerDialog(
                    this,
                    (view, anio, mes, dia) -> {
                        calManual.set(Calendar.YEAR, anio);
                        calManual.set(Calendar.MONTH, mes);
                        calManual.set(Calendar.DAY_OF_MONTH, dia);
                        etFechaManual.setText(formatoFechaLarga.format(calManual.getTime()));
                    },
                    calManual.get(Calendar.YEAR),
                    calManual.get(Calendar.MONTH),
                    calManual.get(Calendar.DAY_OF_MONTH)
            );
            datePicker.show();
        });

        EditText etHoraManual = new EditText(this);
        etHoraManual.setHint("Hora de toma (Opcional)");
        etHoraManual.setFocusable(false);
        etHoraManual.setClickable(true);
        etHoraManual.setInputType(InputType.TYPE_NULL);

        etHoraManual.setOnClickListener(v -> {
            TimePickerDialog timePicker = new TimePickerDialog(
                    this,
                    (view, hora, minuto) -> {
                        calManual.set(Calendar.HOUR_OF_DAY, hora);
                        calManual.set(Calendar.MINUTE, minuto);
                        calManual.set(Calendar.SECOND, 0);
                        etHoraManual.setText(String.format(Locale.getDefault(), "%02d:%02d", hora, minuto));
                    },
                    calManual.get(Calendar.HOUR_OF_DAY),
                    calManual.get(Calendar.MINUTE),
                    true
            );
            timePicker.show();
        });

        TextView tvNotaHora = new TextView(this);
        tvNotaHora.setText("La hora es opcional, pero ingresarla hará más precisa la muestra de consumo.");
        tvNotaHora.setTextSize(12f);
        tvNotaHora.setTextColor(Color.parseColor("#666666"));
        tvNotaHora.setPadding(8, 6, 8, 8);

        contenedor.addView(etNuevaLectura);
        contenedor.addView(etFechaManual);
        contenedor.addView(etHoraManual);
        contenedor.addView(tvNotaHora);

        new AlertDialog.Builder(this)
                .setTitle("Registro Manual (Plan B)")
                .setMessage(String.format(Locale.getDefault(),
                        "Última lectura registrada: %.0f kWh\nIngresa los datos de tu medidor:",
                        ultimaLecturaMedidor))
                .setView(contenedor)
                .setPositiveButton("Calcular", (dialog, which) -> {
                    String texto = etNuevaLectura.getText().toString().trim();
                    if (texto.isEmpty()) {
                        Toast.makeText(this, "Ingresa una lectura", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    double nuevaLectura;
                    try {
                        nuevaLectura = Double.parseDouble(texto);
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, "Número inválido", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (nuevaLectura < 0 || nuevaLectura < ultimaLecturaMedidor) {
                        Toast.makeText(this, "La nueva lectura debe ser mayor o igual a la última registrada", Toast.LENGTH_LONG).show();
                        return;
                    }
                    double kwhConsumidos = nuevaLectura - ultimaLecturaMedidor;
                    double costo = kwhConsumidos * valorKwhActual;
                    confirmarRegistroManual(nuevaLectura, kwhConsumidos, costo, calManual.getTime());
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void confirmarRegistroManual(double nuevaLectura, double kwh, double costo, Date fechaToma) {
        String resumen = String.format(Locale.getDefault(),
                "Fecha y hora: %s\nNueva lectura: %.0f kWh\nConsumo detectado: %.2f kWh\nCosto estimado: $%.0f\n\n¿Guardar registro?",
                formatoFechaHora.format(fechaToma), nuevaLectura, kwh, costo);

        new AlertDialog.Builder(this)
                .setTitle("Confirmar Consumo Manual")
                .setMessage(resumen)
                .setPositiveButton("Guardar", (dialog, which) -> guardarConsumoManual(nuevaLectura, kwh, costo, fechaToma))
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void guardarConsumoManual(double nuevaLectura, double kwh, double costo, Date fechaToma) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        Map<String, Object> consumo = new HashMap<>();
        consumo.put("fecha", fechaToma);
        consumo.put("kwh", kwh);
        consumo.put("costoEstimado", costo);
        consumo.put("tarifaAplicada", valorKwhActual);
        consumo.put("origen", "MANUAL");

        String uid = user.getUid();
        db.collection("usuarios").document(uid).collection("consumos")
                .add(consumo)
                .addOnSuccessListener(docRef -> {
                    Map<String, Object> update = new HashMap<>();
                    update.put("ultimaLecturaMedidor", nuevaLectura);
                    db.collection("usuarios").document(uid).set(update, SetOptions.merge())
                            .addOnSuccessListener(aVoid -> {
                                Toast.makeText(this, "Consumo registrado", Toast.LENGTH_SHORT).show();
                                cargarDatosUsuario();
                                cargarConsumos();
                            });
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error al guardar: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private double obtenerDouble(QueryDocumentSnapshot doc, String campo) {
        Double val = doc.getDouble(campo);
        return val != null ? val : 0.0;
    }
}