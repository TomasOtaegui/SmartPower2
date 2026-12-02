package com.stt.smartpower;

import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class HistorialMuestrasActivity extends AppCompatActivity {

    private TextView tvResumenMuestras;
    private TableLayout tablaHistorialCompleto;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private final SimpleDateFormat formatoFechaHora = new SimpleDateFormat("dd/MM/yy HH:mm", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_historial_muestras);

        DrawerLayout drawerLayout = findViewById(R.id.drawerLayout);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        NavigationView navigationView = findViewById(R.id.navigationView);
        MenuHelper.configurar(this, drawerLayout, toolbar, navigationView, "Historial de Muestras");

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        tvResumenMuestras = findViewById(R.id.tvResumenMuestras);
        tablaHistorialCompleto = findViewById(R.id.tablaHistorialCompleto);

        cargarTodasLasMuestras();
    }

    private void cargarTodasLasMuestras() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            finish();
            return;
        }

        db.collection("usuarios").document(user.getUid()).collection("consumos")
                .orderBy("fecha", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    tablaHistorialCompleto.removeAllViews();
                    agregarFila(true, "Fecha y Hora", "kWh", "Costo ($)", "Origen");

                    int totalRegistros = 0;
                    double sumaKwh = 0.0;

                    for (QueryDocumentSnapshot doc : querySnapshot) {
                        Timestamp ts = doc.getTimestamp("fecha");
                        Date fecha = ts != null ? ts.toDate() : new Date();
                        Double kwhObj = doc.getDouble("kwh");
                        Double costoObj = doc.getDouble("costoEstimado");
                        String origen = doc.getString("origen");

                        double kwh = kwhObj != null ? kwhObj : 0.0;
                        double costo = costoObj != null ? costoObj : 0.0;
                        if (origen == null) origen = "MANUAL";

                        agregarFila(false,
                                formatoFechaHora.format(fecha),
                                String.format(Locale.getDefault(), "%.2f", kwh),
                                String.format(Locale.getDefault(), "$%.0f", costo),
                                origen);

                        sumaKwh += kwh;
                        totalRegistros++;
                    }

                    if (totalRegistros == 0) {
                        agregarFila(false, "Sin muestras", "-", "-", "-");
                    }

                    tvResumenMuestras.setText(String.format(Locale.getDefault(),
                            "Total de muestras: %d  |  Acumulado: %.2f kWh",
                            totalRegistros, sumaKwh));
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error al cargar historial: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void agregarFila(boolean esCabecera, String... columnas) {
        TableRow fila = new TableRow(this);
        fila.setPadding(0, 10, 0, 10);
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
        tablaHistorialCompleto.addView(fila);
    }
}