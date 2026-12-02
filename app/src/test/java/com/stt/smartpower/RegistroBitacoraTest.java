package com.stt.smartpower;

import org.junit.Test;
import static org.junit.Assert.*;

public class RegistroBitacoraTest {
    @Test public void aceptaDecimalConPuntoOComa() {
        assertEquals(1234.75, RegistroBitacora.interpretarLectura(" 1234,75 "), 0.00001);
        assertEquals(1234.75, RegistroBitacora.interpretarLectura("1234.75"), 0.00001);
        assertEquals(0, RegistroBitacora.interpretarLectura("0"), 0);
    }
    @Test public void rechazaLecturasVaciasNegativasInfinitasYTexto() {
        for (String valor : new String[]{"", "-1", "NaN", "Infinity", "1e100", "abc", "1,2.3", "1000000000001"}) {
            assertThrows(IllegalArgumentException.class, () -> RegistroBitacora.interpretarLectura(valor));
        }
    }
    @Test public void ubicacionOpcionalPeroSiempreCompletaYValida() {
        assertFalse(new RegistroBitacora(0, 1, 10, " nota ", null, null).tieneUbicacion());
        RegistroBitacora registro = new RegistroBitacora(0, 1, 10, " nota ", -33.45, -70.66);
        assertEquals("nota", registro.observacion);
        assertTrue(registro.tieneUbicacion());
        assertThrows(IllegalArgumentException.class, () -> new RegistroBitacora(0, 1, 10, "", 91d, 0d));
        assertThrows(IllegalArgumentException.class, () -> new RegistroBitacora(0, 1, 10, "", 0d, null));
        assertThrows(IllegalArgumentException.class, () -> new RegistroBitacora(0, 1, Double.NaN, "", null, null));
    }
}
