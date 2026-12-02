package com.stt.smartpower;

import android.content.Context;
import android.database.sqlite.SQLiteConstraintException;
import android.os.Handler;
import android.os.Looper;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Serializa el CRUD de SQLite fuera del hilo de la interfaz. */
public final class BitacoraRepository {
    public interface Resultado<T> {
        void completo(T valor);
        void error(String mensaje);
    }

    private static BitacoraRepository instance;
    private final BitacoraDbHelper db;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    private BitacoraRepository(Context context) { db = new BitacoraDbHelper(context); }

    public static synchronized BitacoraRepository getInstance(Context context) {
        if (instance == null) instance = new BitacoraRepository(context.getApplicationContext());
        return instance;
    }

    public void listar(String uid, Resultado<List<RegistroBitacora>> resultado) {
        ejecutar(() -> db.listar(uid), resultado);
    }
    public void buscar(String uid, long id, Resultado<RegistroBitacora> resultado) {
        ejecutar(() -> db.buscar(uid, id), resultado);
    }
    public void guardar(String uid, RegistroBitacora registro, Resultado<Long> resultado) {
        ejecutar(() -> db.guardar(uid, registro), resultado);
    }
    public void eliminar(String uid, long id, Resultado<Boolean> resultado) {
        ejecutar(() -> db.eliminar(uid, id), resultado);
    }

    private <T> void ejecutar(Callable<T> trabajo, Resultado<T> resultado) {
        executor.execute(() -> {
            try {
                T valor = trabajo.call();
                main.post(() -> resultado.completo(valor));
            } catch (Exception e) {
                String mensaje = e instanceof SQLiteConstraintException
                        ? "Ya existe una lectura con el mismo valor, fecha y hora. Edita el registro existente."
                        : e instanceof IllegalArgumentException ? e.getMessage()
                        : "No se pudo acceder a la bitácora. Inténtalo nuevamente.";
                main.post(() -> resultado.error(mensaje));
            }
        });
    }
}
