package com.stt.smartpower;

import android.content.Context;
import android.webkit.WebView;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class MapaBitacoraTest {
    private WebView web;
    private void crearMapa(boolean bloquearImagenesRemotas) {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        AtomicReference<Exception> error = new AtomicReference<>();
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            try {
                web = new WebView(context);
                web.layout(0, 0, 900, 1000);
                MapaBitacora.configurar(web, () -> {}, uri -> {});
                web.getSettings().setBlockNetworkImage(bloquearImagenesRemotas);
                // También bloquea imágenes en caché para simular un mapa base no disponible.
                web.getSettings().setLoadsImagesAutomatically(!bloquearImagenesRemotas);
                MapaBitacora.cargar(web, new RegistroBitacora(1, 1000, 120.5, "Prueba", -33.45, -70.66));
            } catch (Exception e) { error.set(e); }
        });
        if (error.get() != null) throw new AssertionError(error.get());
    }
    private JSONObject estado() throws Exception {
        CountDownLatch listo = new CountDownLatch(1);
        AtomicReference<String> valor = new AtomicReference<>();
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> web.evaluateJavascript(
                "(function(){if(!window.smartPowerMapa)return null;return {lat:smartPowerMapa.punto[0],lon:smartPowerMapa.punto[1],tiles:smartPowerMapa.tilesCargadas(),marcadores:document.querySelectorAll('.leaflet-interactive').length,atribucion:document.querySelector('.leaflet-control-attribution').textContent};})()",
                result -> { valor.set(result); listo.countDown(); }));
        assertTrue(listo.await(5, TimeUnit.SECONDS));
        return valor.get() == null || valor.get().equals("null") ? null : new JSONObject(valor.get());
    }
    private JSONObject esperarMapa(boolean conTiles) throws Exception {
        long fin = System.currentTimeMillis() + 25000;
        JSONObject result;
        do {
            result = estado();
            if (result != null && (!conTiles || result.getInt("tiles") > 0)) return result;
            Thread.sleep(250);
        } while (System.currentTimeMillis() < fin);
        fail("El mapa no quedó listo: " + result);
        return null;
    }
    @After public void cerrarMapa() {
        if (web != null) InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> web.destroy());
    }
    @Test public void cargaElMapaRealConMarcadorYAtribucion() throws Exception {
        crearMapa(false);
        JSONObject result = esperarMapa(true);
        assertEquals(-33.45, result.getDouble("lat"), 0.000001);
        assertEquals(-70.66, result.getDouble("lon"), 0.000001);
        assertTrue(result.getInt("marcadores") > 0);
        assertTrue(result.getString("atribucion").contains("OpenStreetMap"));
    }
    @Test public void sinImagenesDeRedMantieneElMarcadorLocalYLasCoordenadas() throws Exception {
        crearMapa(true);
        JSONObject result = esperarMapa(false);
        assertEquals(0, result.getInt("tiles"));
        assertEquals(-33.45, result.getDouble("lat"), 0.000001);
        assertTrue(result.getInt("marcadores") > 0);
    }
}
