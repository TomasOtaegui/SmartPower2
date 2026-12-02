package com.stt.smartpower;

/** Una revisión local del medidor, independiente de los consumos facturados. */
public final class RegistroBitacora {
    public final long id;
    public final long fecha;
    public final double lectura;
    public final String observacion;
    public final Double latitud;
    public final Double longitud;

    public RegistroBitacora(long id, long fecha, double lectura, String observacion,
                           Double latitud, Double longitud) {
        if (id < 0 || fecha <= 0) throw new IllegalArgumentException("Fecha de lectura inválida");
        if (!Double.isFinite(lectura) || lectura < 0 || lectura > 1_000_000_000_000d) {
            throw new IllegalArgumentException("Ingresa una lectura válida, mayor o igual a cero");
        }
        String nota = observacion == null ? "" : observacion.trim();
        if (nota.length() > 1000) throw new IllegalArgumentException("La observación admite hasta 1000 caracteres");
        if ((latitud == null) != (longitud == null)
                || (latitud != null && (!Double.isFinite(latitud) || !Double.isFinite(longitud)
                || latitud < -90 || latitud > 90 || longitud < -180 || longitud > 180))) {
            throw new IllegalArgumentException("La ubicación no es válida");
        }
        this.id = id;
        this.fecha = fecha;
        this.lectura = lectura;
        this.observacion = nota;
        this.latitud = latitud;
        this.longitud = longitud;
    }

    public boolean tieneUbicacion() { return latitud != null && longitud != null; }

    public static double interpretarLectura(String texto) {
        String valor = texto == null ? "" : texto.trim();
        if (!valor.matches("[0-9]+([.,][0-9]+)?")) {
            throw new IllegalArgumentException("Ingresa la lectura en kWh; puedes usar punto o coma decimal");
        }
        double lectura = Double.parseDouble(valor.replace(',', '.'));
        if (!Double.isFinite(lectura) || lectura > 1_000_000_000_000d) {
            throw new IllegalArgumentException("La lectura es demasiado grande");
        }
        return lectura;
    }
}
