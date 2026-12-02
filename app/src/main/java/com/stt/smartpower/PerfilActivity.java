package com.stt.smartpower;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class PerfilActivity extends AppCompatActivity {

    private TextView tvCorreoPerfil, tvTarifaPerfil, tvLecturaPerfil;
    private EditText etNombrePerfil, etDireccionPerfil, etTelefonoPerfil;
    private EditText etNuevaPass, etConfirmarPass;
    private Button btnGuardarPerfil, btnCambiarPass;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_perfil);

        DrawerLayout drawerLayout = findViewById(R.id.drawerLayout);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        NavigationView navigationView = findViewById(R.id.navigationView);
        MenuHelper.configurar(this, drawerLayout, toolbar, navigationView, "Mi Perfil");

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        tvCorreoPerfil = findViewById(R.id.tvCorreoPerfil);
        tvTarifaPerfil = findViewById(R.id.tvTarifaPerfil);
        tvLecturaPerfil = findViewById(R.id.tvLecturaPerfil);
        etNombrePerfil = findViewById(R.id.etNombrePerfil);
        etDireccionPerfil = findViewById(R.id.etDireccionPerfil);
        etTelefonoPerfil = findViewById(R.id.etTelefonoPerfil);
        etNuevaPass = findViewById(R.id.etNuevaPass);
        etConfirmarPass = findViewById(R.id.etConfirmarPass);
        btnGuardarPerfil = findViewById(R.id.btnGuardarPerfil);
        btnCambiarPass = findViewById(R.id.btnCambiarPass);

        cargarDatosPerfil();

        btnGuardarPerfil.setOnClickListener(v -> guardarCambiosPerfil());
        btnCambiarPass.setOnClickListener(v -> actualizarContrasena());
    }

    private void cargarDatosPerfil() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            finish();
            return;
        }

        tvCorreoPerfil.setText("Correo: " + (user.getEmail() != null ? user.getEmail() : "-"));

        db.collection("usuarios").document(user.getUid()).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        etNombrePerfil.setText(doc.getString("nombre") != null ? doc.getString("nombre") : "");
                        etDireccionPerfil.setText(doc.getString("direccion") != null ? doc.getString("direccion") : "");
                        etTelefonoPerfil.setText(doc.getString("telefono") != null ? doc.getString("telefono") : "");

                        Double tarifa = doc.getDouble("valorKwhActual");
                        Double lectura = doc.getDouble("ultimaLecturaMedidor");

                        tvTarifaPerfil.setText(String.format(Locale.getDefault(),
                                "Tarifa actual: $%.2f / kWh", tarifa != null ? tarifa : 0.0));
                        tvLecturaPerfil.setText(String.format(Locale.getDefault(),
                                "Última lectura: %.0f kWh", lectura != null ? lectura : 0.0));
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error al cargar perfil: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void guardarCambiosPerfil() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        String nombre = etNombrePerfil.getText().toString().trim();
        String direccion = etDireccionPerfil.getText().toString().trim();
        String telefono = etTelefonoPerfil.getText().toString().trim();

        if (nombre.isEmpty() || direccion.isEmpty() || telefono.isEmpty()) {
            Toast.makeText(this, "Completa nombre, dirección y teléfono", Toast.LENGTH_SHORT).show();
            return;
        }

        btnGuardarPerfil.setEnabled(false);
        Map<String, Object> datos = new HashMap<>();
        datos.put("nombre", nombre);
        datos.put("direccion", direccion);
        datos.put("telefono", telefono);

        db.collection("usuarios").document(user.getUid())
                .set(datos, SetOptions.merge())
                .addOnSuccessListener(aVoid -> {
                    btnGuardarPerfil.setEnabled(true);
                    Toast.makeText(this, "Perfil actualizado correctamente", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    btnGuardarPerfil.setEnabled(true);
                    Toast.makeText(this, "Error al guardar: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void actualizarContrasena() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        String pass1 = etNuevaPass.getText().toString().trim();
        String pass2 = etConfirmarPass.getText().toString().trim();

        if (pass1.length() < 6) {
            Toast.makeText(this, "La contraseña debe tener al menos 6 caracteres", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!pass1.equals(pass2)) {
            Toast.makeText(this, "Las contraseñas no coinciden", Toast.LENGTH_SHORT).show();
            return;
        }

        btnCambiarPass.setEnabled(false);
        user.updatePassword(pass1)
                .addOnSuccessListener(aVoid -> {
                    btnCambiarPass.setEnabled(true);
                    etNuevaPass.setText("");
                    etConfirmarPass.setText("");
                    Toast.makeText(this, "Contraseña actualizada correctamente", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    btnCambiarPass.setEnabled(true);
                    if (e instanceof FirebaseAuthRecentLoginRequiredException) {
                        Toast.makeText(this, "Por seguridad, cierra sesión y vuelve a entrar para cambiar tu contraseña", Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(this, "Error al cambiar contraseña: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }
}