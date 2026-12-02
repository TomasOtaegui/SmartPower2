package com.stt.smartpower;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.Map;

public class PerfilInicialActivity extends AppCompatActivity {

    private EditText etNombreCompleto, etDireccion, etTelefono;
    private Button btnGuardarPerfil;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_perfil_inicial);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        etNombreCompleto = findViewById(R.id.etNombreCompleto);
        etDireccion = findViewById(R.id.etDireccion);
        etTelefono = findViewById(R.id.etTelefono);
        btnGuardarPerfil = findViewById(R.id.btnGuardarPerfil);

        btnGuardarPerfil.setOnClickListener(v -> guardarPerfil());
    }

    private void guardarPerfil() {
        String nombre = etNombreCompleto.getText().toString().trim();
        String direccion = etDireccion.getText().toString().trim();
        String telefono = etTelefono.getText().toString().trim();

        if (nombre.isEmpty() || direccion.isEmpty() || telefono.isEmpty()) {
            Toast.makeText(this, "Completa todos los campos obligatorios", Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "Sesión expirada. Inicia sesión nuevamente.", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        btnGuardarPerfil.setEnabled(false);

        Map<String, Object> datos = new HashMap<>();
        datos.put("nombre", nombre);
        datos.put("direccion", direccion);
        datos.put("telefono", telefono);
        datos.put("onboardingCompleto", false);
        datos.put("fechaRegistro", FieldValue.serverTimestamp());

        db.collection("usuarios").document(user.getUid())
                .set(datos, SetOptions.merge())
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(PerfilInicialActivity.this, "Perfil guardado", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(PerfilInicialActivity.this, BoletaActivity.class);
                    startActivity(intent);
                    finish();
                })
                .addOnFailureListener(e -> {
                    btnGuardarPerfil.setEnabled(true);
                    Toast.makeText(PerfilInicialActivity.this, "Error al guardar: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }
}