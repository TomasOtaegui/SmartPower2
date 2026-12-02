package com.stt.smartpower;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

/** Ejecutar desde un hilo de trabajo. Todas las consultas se limitan al usuario activo. */
public final class BitacoraDbHelper extends SQLiteOpenHelper {
    public static final String DATABASE_NAME = "smartpower_bitacora.db";

    public BitacoraDbHelper(Context context) { this(context, DATABASE_NAME); }

    // Permite probar la persistencia con una base separada de los registros del usuario.
    BitacoraDbHelper(Context context, String databaseName) {
        super(context.getApplicationContext(), databaseName, null, 1);
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE bitacora ("
                + "_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "usuario_uid TEXT NOT NULL, fecha INTEGER NOT NULL CHECK(fecha > 0), "
                + "lectura REAL NOT NULL CHECK(lectura >= 0 AND lectura <= 1000000000000), "
                + "observacion TEXT NOT NULL DEFAULT '', latitud REAL, longitud REAL, "
                + "CHECK((latitud IS NULL AND longitud IS NULL) OR "
                + "(latitud IS NOT NULL AND longitud IS NOT NULL AND latitud BETWEEN -90 AND 90 "
                + "AND longitud BETWEEN -180 AND 180)), "
                + "UNIQUE(usuario_uid, fecha, lectura))");
        db.execSQL("CREATE INDEX bitacora_usuario_fecha ON bitacora(usuario_uid, fecha DESC)");
    }

    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Versión 1. Las futuras versiones deben migrar los datos sin eliminar esta tabla.
        throw new IllegalStateException("Falta una migración de la bitácora");
    }

    private static void validarUsuario(String uid) {
        if (uid == null || uid.trim().isEmpty()) throw new IllegalArgumentException("Inicia sesión para abrir tu bitácora");
    }

    public long guardar(String uid, RegistroBitacora registro) {
        validarUsuario(uid);
        ContentValues values = new ContentValues();
        values.put("fecha", registro.fecha);
        values.put("lectura", registro.lectura);
        values.put("observacion", registro.observacion);
        if (registro.tieneUbicacion()) {
            values.put("latitud", registro.latitud);
            values.put("longitud", registro.longitud);
        } else {
            values.putNull("latitud");
            values.putNull("longitud");
        }
        SQLiteDatabase db = getWritableDatabase();
        if (registro.id == 0) {
            values.put("usuario_uid", uid);
            return db.insertOrThrow("bitacora", null, values);
        }
        int modificados = db.update("bitacora", values, "_id = ? AND usuario_uid = ?",
                new String[]{String.valueOf(registro.id), uid});
        if (modificados != 1) throw new IllegalArgumentException("El registro ya no está disponible");
        return registro.id;
    }

    public List<RegistroBitacora> listar(String uid) {
        validarUsuario(uid);
        List<RegistroBitacora> registros = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query("bitacora", null, "usuario_uid = ?",
                new String[]{uid}, null, null, "fecha DESC, _id DESC")) {
            while (cursor.moveToNext()) registros.add(leer(cursor));
        }
        return registros;
    }

    public RegistroBitacora buscar(String uid, long id) {
        validarUsuario(uid);
        try (Cursor cursor = getReadableDatabase().query("bitacora", null,
                "_id = ? AND usuario_uid = ?", new String[]{String.valueOf(id), uid}, null, null, null)) {
            return cursor.moveToFirst() ? leer(cursor) : null;
        }
    }

    public boolean eliminar(String uid, long id) {
        validarUsuario(uid);
        return getWritableDatabase().delete("bitacora", "_id = ? AND usuario_uid = ?",
                new String[]{String.valueOf(id), uid}) == 1;
    }

    private static RegistroBitacora leer(Cursor cursor) {
        int lat = cursor.getColumnIndexOrThrow("latitud");
        int lon = cursor.getColumnIndexOrThrow("longitud");
        return new RegistroBitacora(cursor.getLong(cursor.getColumnIndexOrThrow("_id")),
                cursor.getLong(cursor.getColumnIndexOrThrow("fecha")),
                cursor.getDouble(cursor.getColumnIndexOrThrow("lectura")),
                cursor.getString(cursor.getColumnIndexOrThrow("observacion")),
                cursor.isNull(lat) ? null : cursor.getDouble(lat),
                cursor.isNull(lon) ? null : cursor.getDouble(lon));
    }
}
