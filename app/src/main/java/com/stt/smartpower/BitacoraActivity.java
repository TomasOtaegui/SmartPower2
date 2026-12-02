package com.stt.smartpower;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class BitacoraActivity extends AppCompatActivity {
    public static final String EXTRA_ID = "registroBitacoraId";
    private String uid;
    private BitacoraRepository repository;
    private RegistroAdapter adapter;
    private View progreso;
    private TextView cantidad, vacia;
    private int cargaActual;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        uid = BitacoraSesion.usuario();
        if (!BitacoraSesion.comprobar(this, uid)) return;
        setContentView(R.layout.activity_bitacora);
        MenuHelper.configurar(this, findViewById(R.id.drawerLayout), findViewById(R.id.toolbar),
                findViewById(R.id.navigationView), getString(R.string.bitacora_titulo));
        repository = BitacoraRepository.getInstance(this);
        progreso = findViewById(R.id.progresoBitacora);
        cantidad = findViewById(R.id.tvCantidadBitacora);
        vacia = findViewById(R.id.tvBitacoraVacia);
        RecyclerView lista = findViewById(R.id.rvBitacora);
        lista.setLayoutManager(new LinearLayoutManager(this));
        adapter = new RegistroAdapter(new Acciones() {
            @Override public void editar(RegistroBitacora item) { abrirEditor(item.id); }
            @Override public void mapa(RegistroBitacora item) {
                if (BitacoraSesion.comprobar(BitacoraActivity.this, uid)) {
                    startActivity(new Intent(BitacoraActivity.this, MapaLecturaActivity.class).putExtra(EXTRA_ID, item.id));
                }
            }
            @Override public void eliminar(RegistroBitacora item) { confirmarEliminacion(item); }
        });
        lista.setAdapter(adapter);
        findViewById(R.id.btnNuevaLectura).setOnClickListener(v -> abrirEditor(0));
    }

    @Override protected void onResume() {
        super.onResume();
        if (repository != null && BitacoraSesion.comprobar(this, uid)) cargar();
    }

    private void abrirEditor(long id) {
        if (BitacoraSesion.comprobar(this, uid)) {
            startActivity(new Intent(this, EditarBitacoraActivity.class).putExtra(EXTRA_ID, id));
        }
    }

    private void cargar() {
        int solicitud = ++cargaActual;
        progreso.setVisibility(View.VISIBLE);
        repository.listar(uid, new BitacoraRepository.Resultado<List<RegistroBitacora>>() {
            @Override public void completo(List<RegistroBitacora> registros) {
                if (isDestroyed() || isFinishing() || solicitud != cargaActual) return;
                progreso.setVisibility(View.GONE);
                adapter.actualizar(registros);
                cantidad.setText(getResources().getQuantityString(R.plurals.bitacora_cantidad, registros.size(), registros.size()));
                vacia.setText(R.string.bitacora_vacia);
                vacia.setVisibility(registros.isEmpty() ? View.VISIBLE : View.GONE);
            }
            @Override public void error(String mensaje) {
                if (isDestroyed() || isFinishing() || solicitud != cargaActual) return;
                progreso.setVisibility(View.GONE);
                if (adapter.getItemCount() == 0) {
                    vacia.setText(mensaje);
                    vacia.setVisibility(View.VISIBLE);
                }
                Toast.makeText(BitacoraActivity.this, mensaje, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void confirmarEliminacion(RegistroBitacora item) {
        if (!BitacoraSesion.comprobar(this, uid)) return;
        new AlertDialog.Builder(this).setTitle(R.string.bitacora_eliminar_titulo)
                .setMessage(R.string.bitacora_eliminar_mensaje)
                .setNegativeButton(R.string.bitacora_cancelar, null)
                .setPositiveButton(R.string.bitacora_accion_eliminar, (dialog, which) -> {
                    if (!BitacoraSesion.comprobar(this, uid)) return;
                    repository.eliminar(uid, item.id, new BitacoraRepository.Resultado<Boolean>() {
                        @Override public void completo(Boolean eliminado) {
                            if (isDestroyed() || isFinishing()) return;
                            Toast.makeText(BitacoraActivity.this, eliminado ? R.string.bitacora_eliminada
                                    : R.string.bitacora_no_disponible, Toast.LENGTH_SHORT).show();
                            cargar();
                        }
                        @Override public void error(String mensaje) {
                            if (!isDestroyed() && !isFinishing()) Toast.makeText(BitacoraActivity.this, mensaje, Toast.LENGTH_LONG).show();
                        }
                    });
                }).show();
    }

    private interface Acciones {
        void editar(RegistroBitacora item);
        void mapa(RegistroBitacora item);
        void eliminar(RegistroBitacora item);
    }

    private static final class RegistroAdapter extends ListAdapter<RegistroBitacora, RegistroAdapter.Holder> {
        private static final DiffUtil.ItemCallback<RegistroBitacora> DIFF = new DiffUtil.ItemCallback<RegistroBitacora>() {
            @Override public boolean areItemsTheSame(@NonNull RegistroBitacora a, @NonNull RegistroBitacora b) { return a.id == b.id; }
            @Override public boolean areContentsTheSame(@NonNull RegistroBitacora a, @NonNull RegistroBitacora b) {
                return a.fecha == b.fecha && Double.compare(a.lectura, b.lectura) == 0
                        && a.observacion.equals(b.observacion) && Objects.equals(a.latitud, b.latitud)
                        && Objects.equals(a.longitud, b.longitud);
            }
        };
        private final Acciones acciones;
        private final SimpleDateFormat formato = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
        RegistroAdapter(Acciones acciones) { super(DIFF); this.acciones = acciones; setHasStableIds(true); }
        void actualizar(List<RegistroBitacora> nuevos) { submitList(new ArrayList<>(nuevos)); }
        @Override public long getItemId(int position) { return getItem(position).id; }
        @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
            return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_bitacora, parent, false));
        }
        @Override public void onBindViewHolder(@NonNull Holder holder, int position) {
            RegistroBitacora item = getItem(position);
            holder.lectura.setText(String.format(Locale.getDefault(), "%.3f kWh", item.lectura));
            holder.fecha.setText(formato.format(new Date(item.fecha)));
            holder.observacion.setText(item.observacion);
            holder.observacion.setVisibility(item.observacion.isEmpty() ? View.GONE : View.VISIBLE);
            holder.ubicacion.setText(item.tieneUbicacion() ? R.string.bitacora_con_ubicacion : R.string.bitacora_sin_ubicacion);
            holder.mapa.setEnabled(item.tieneUbicacion());
            holder.editar.setOnClickListener(v -> acciones.editar(item));
            holder.mapa.setOnClickListener(v -> acciones.mapa(item));
            holder.eliminar.setOnClickListener(v -> acciones.eliminar(item));
        }
        static final class Holder extends RecyclerView.ViewHolder {
            final TextView lectura, fecha, observacion, ubicacion;
            final Button editar, mapa, eliminar;
            Holder(View item) {
                super(item);
                lectura = item.findViewById(R.id.tvLecturaLocal);
                fecha = item.findViewById(R.id.tvFechaLocal);
                observacion = item.findViewById(R.id.tvObservacionLocal);
                ubicacion = item.findViewById(R.id.tvUbicacionLocal);
                editar = item.findViewById(R.id.btnEditarLocal);
                mapa = item.findViewById(R.id.btnMapaLocal);
                eliminar = item.findViewById(R.id.btnEliminarLocal);
            }
        }
    }
}
