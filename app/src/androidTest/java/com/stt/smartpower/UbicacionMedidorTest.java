package com.stt.smartpower;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.CancellationSignal;
import androidx.core.content.ContextCompat;
import androidx.core.location.LocationManagerCompat;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.Assert.*;

/** Ejecutar en Pixel 7 tras conceder ubicación e inyectar una posición con adb emu geo fix. */
@RunWith(AndroidJUnit4.class)
public class UbicacionMedidorTest {
    @Test public void obtieneCoordenadasActualesDelProveedorGps() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertEquals(PackageManager.PERMISSION_GRANTED, context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION));
        LocationManager manager = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        assertNotNull(manager);
        assertTrue(LocationManagerCompat.isLocationEnabled(manager));
        CountDownLatch listo = new CountDownLatch(1);
        AtomicReference<Location> posicion = new AtomicReference<>();
        CancellationSignal signal = new CancellationSignal();
        Activity pantalla = InstrumentationRegistry.getInstrumentation().startActivitySync(
                new Intent(context, LoginActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        try {
            LocationManagerCompat.getCurrentLocation(manager, LocationManager.GPS_PROVIDER, signal,
                    ContextCompat.getMainExecutor(context), location -> { posicion.set(location); listo.countDown(); });
            assertTrue("No llegó una ubicación del emulador", listo.await(30, TimeUnit.SECONDS));
            assertNotNull("El proveedor GPS no devolvió una posición", posicion.get());
            assertEquals(-33.45, posicion.get().getLatitude(), 0.001);
            assertEquals(-70.66, posicion.get().getLongitude(), 0.001);
        } finally {
            signal.cancel();
            InstrumentationRegistry.getInstrumentation().runOnMainSync(pantalla::finish);
        }
    }
}
