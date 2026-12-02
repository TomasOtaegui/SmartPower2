package com.stt.smartpower;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

/** Retiene una lectura/escritura pendiente cuando gira la pantalla. */
public final class EditarBitacoraViewModel extends ViewModel {
    final MutableLiveData<Boolean> trabajando = new MutableLiveData<>(false);
    final MutableLiveData<RegistroBitacora> registro = new MutableLiveData<>();
    final MutableLiveData<Long> guardado = new MutableLiveData<>();
    final MutableLiveData<String> error = new MutableLiveData<>();
    final MutableLiveData<Boolean> noDisponible = new MutableLiveData<>(false);
    private boolean cargaSolicitada;

    void cargar(BitacoraRepository repo, String uid, long id) {
        if (id == 0 || cargaSolicitada) return;
        cargaSolicitada = true;
        trabajando.setValue(true);
        repo.buscar(uid, id, new BitacoraRepository.Resultado<RegistroBitacora>() {
            @Override public void completo(RegistroBitacora valor) {
                trabajando.setValue(false);
                if (valor == null) noDisponible.setValue(true); else registro.setValue(valor);
            }
            @Override public void error(String mensaje) {
                trabajando.setValue(false);
                error.setValue(mensaje);
                noDisponible.setValue(true);
            }
        });
    }

    void guardar(BitacoraRepository repo, String uid, RegistroBitacora valor) {
        if (Boolean.TRUE.equals(trabajando.getValue())) return;
        trabajando.setValue(true);
        repo.guardar(uid, valor, new BitacoraRepository.Resultado<Long>() {
            @Override public void completo(Long id) { trabajando.setValue(false); guardado.setValue(id); }
            @Override public void error(String mensaje) { trabajando.setValue(false); error.setValue(mensaje); }
        });
    }
}
