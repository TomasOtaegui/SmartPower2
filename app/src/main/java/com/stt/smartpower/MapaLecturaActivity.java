package com.stt.smartpower;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.webkit.WebView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.appbar.MaterialToolbar;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MapaLecturaActivity extends AppCompatActivity {
    private String uid;
    private WebView mapa;
    private RegistroBitacora registro;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        uid = BitacoraSesion.usuario();
        if (!BitacoraSesion.comprobar(this, uid)) return;
        setContentView(R.layout.activity_mapa_lectura);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationIcon(R.drawable.ic_bitacora_volver);
        toolbar.setNavigationIconTint(Color.WHITE);
        toolbar.setNavigationContentDescription(R.string.bitacora_volver);
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        mapa = findViewById(R.id.webMapa);
        MapaBitacora.configurar(mapa, () -> {
            if (!isDestroyed()) findViewById(R.id.progresoMapa).setVisibility(View.GONE);
        }, this::abrirExterno);
        findViewById(R.id.btnAbrirMapaExterno).setOnClickListener(v -> {
            if (registro == null || !BitacoraSesion.comprobar(this, uid)) return;
            String punto = String.format(Locale.US, "%.6f,%.6f", registro.latitud, registro.longitud);
            abrirExterno(Uri.parse("geo:" + punto + "?q=" + punto + "(" + Uri.encode("Lectura del medidor") + ")"));
        });
        long id = getIntent().getLongExtra(BitacoraActivity.EXTRA_ID, 0);
        BitacoraRepository.getInstance(this).buscar(uid, id, new BitacoraRepository.Resultado<RegistroBitacora>() {
            @Override public void completo(RegistroBitacora valor) {
                if (isDestroyed() || isFinishing()) return;
                if (valor == null || !valor.tieneUbicacion()) {
                    Toast.makeText(MapaLecturaActivity.this, R.string.bitacora_no_disponible, Toast.LENGTH_LONG).show(); finish(); return;
                }
                registro = valor;
                mostrarMapa();
            }
            @Override public void error(String mensaje) {
                if (isDestroyed() || isFinishing()) return;
                Toast.makeText(MapaLecturaActivity.this, mensaje, Toast.LENGTH_LONG).show(); finish();
            }
        });
    }

    private void mostrarMapa() {
        ((TextView) findViewById(R.id.tvDetalleMapa)).setText(String.format(Locale.getDefault(),
                "%.3f kWh · %s", registro.lectura,
                new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(new Date(registro.fecha))));
        ((TextView) findViewById(R.id.tvCoordenadasMapa)).setText(getString(R.string.bitacora_coordenadas, registro.latitud, registro.longitud));
        findViewById(R.id.btnAbrirMapaExterno).setEnabled(true);
        try {
            MapaBitacora.cargar(mapa, registro);
        } catch (IOException e) {
            findViewById(R.id.progresoMapa).setVisibility(View.GONE);
            ((TextView) findViewById(R.id.tvAyudaMapa)).setText(R.string.bitacora_mapa_error);
        }
    }

    private void abrirExterno(Uri uri) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, uri)); }
        catch (ActivityNotFoundException e) { Toast.makeText(this, R.string.bitacora_sin_app_mapa, Toast.LENGTH_LONG).show(); }
    }
    @Override protected void onResume() {
        super.onResume();
        if (mapa != null && BitacoraSesion.comprobar(this, uid)) mapa.onResume();
    }
    @Override protected void onPause() { if (mapa != null) mapa.onPause(); super.onPause(); }
    @Override protected void onDestroy() { if (mapa != null) { mapa.stopLoading(); mapa.destroy(); } super.onDestroy(); }
}
