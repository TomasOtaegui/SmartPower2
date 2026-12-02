package com.stt.smartpower;

import android.content.Context;
import android.database.sqlite.SQLiteConstraintException;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.UUID;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class BitacoraDbTest {
    private Context context;
    private String name;
    private BitacoraDbHelper db;
    @Before public void crearBaseAislada() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        name = "bitacora_prueba_" + UUID.randomUUID() + ".db";
        db = new BitacoraDbHelper(context, name);
    }
    @After public void limpiarSoloBaseDePrueba() { db.close(); context.deleteDatabase(name); }
    private RegistroBitacora registro(long id, long fecha, double lectura, String nota) {
        return new RegistroBitacora(id, fecha, lectura, nota, -33.45, -70.66);
    }

    @Test public void crearConsultarActualizarYEliminar() {
        long id = db.guardar("alice", registro(0, 1000, 123.5, "Primera revisión"));
        assertTrue(id > 0);
        assertEquals(1, db.listar("alice").size());
        assertEquals(123.5, db.buscar("alice", id).lectura, 0.001);
        db.guardar("alice", registro(id, 1000, 125.75, "Lectura corregida"));
        assertEquals("Lectura corregida", db.buscar("alice", id).observacion);
        assertEquals(125.75, db.buscar("alice", id).lectura, 0.001);
        assertTrue(db.eliminar("alice", id));
        assertNull(db.buscar("alice", id));
        assertTrue(db.listar("alice").isEmpty());
    }
    @Test public void persisteAlCerrarYReabrirSinConexion() {
        long id = db.guardar("alice", registro(0, 1000, 400, "Guardado local"));
        db.close();
        db = new BitacoraDbHelper(context, name);
        RegistroBitacora guardado = db.buscar("alice", id);
        assertEquals(400, guardado.lectura, 0);
        assertEquals(-33.45, guardado.latitud, 0.000001);
        assertEquals(-70.66, guardado.longitud, 0.000001);
    }
    @Test public void cadaUsuarioSoloPuedeLeerYModificarSusRegistros() {
        long id = db.guardar("alice", registro(0, 1000, 10, "Privado"));
        assertTrue(db.listar("bob").isEmpty());
        assertNull(db.buscar("bob", id));
        assertFalse(db.eliminar("bob", id));
        assertThrows(IllegalArgumentException.class, () -> db.guardar("bob", registro(id, 1000, 50, "Otro")));
        assertEquals("Privado", db.buscar("alice", id).observacion);
        assertThrows(IllegalArgumentException.class, () -> db.listar(""));
    }
    @Test public void evitaDuplicadosYConservaLosDatosAnteUnaEdicionDuplicada() {
        db.guardar("alice", registro(0, 1000, 10, "Original"));
        assertThrows(SQLiteConstraintException.class, () -> db.guardar("alice", registro(0, 1000, 10, "Duplicado")));
        long segundo = db.guardar("alice", registro(0, 2000, 20, "Segundo"));
        assertThrows(SQLiteConstraintException.class, () -> db.guardar("alice", registro(segundo, 1000, 10, "Duplicado")));
        assertEquals(20, db.buscar("alice", segundo).lectura, 0);
        assertEquals(2, db.listar("alice").size());
    }
    @Test public void admiteLecturasSinUbicacionYOrdenaPorFecha() {
        db.guardar("alice", new RegistroBitacora(0, 1000, 10, "", null, null));
        long ultimo = db.guardar("alice", registro(0, 3000, 12, "Nuevo"));
        assertEquals(ultimo, db.listar("alice").get(0).id);
        assertFalse(db.listar("alice").get(1).tieneUbicacion());
        db.guardar("alice", new RegistroBitacora(ultimo, 3000, 12, "Sin ubicación", null, null));
        assertNull(db.buscar("alice", ultimo).latitud);
        assertNull(db.buscar("alice", ultimo).longitud);
    }
    @Test public void unUidConComillasNoAmpliaLaConsulta() {
        db.guardar("alice", registro(0, 1000, 10, "Privado"));
        assertTrue(db.listar("alice' OR 1=1 --").isEmpty());
        assertFalse(db.eliminar("alice' OR 1=1 --", 1));
        assertEquals(1, db.listar("alice").size());
    }
}
