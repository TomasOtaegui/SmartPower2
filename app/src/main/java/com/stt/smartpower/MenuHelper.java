package com.stt.smartpower;

import android.content.Intent;
import android.graphics.Color;

import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;

public class MenuHelper {

    public static void configurar(AppCompatActivity activity,
                                  DrawerLayout drawerLayout,
                                  MaterialToolbar toolbar,
                                  NavigationView navigationView,
                                  String titulo) {

        toolbar.setTitle(titulo);

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                activity, drawerLayout, toolbar, R.string.app_name, R.string.app_name);
        toggle.getDrawerArrowDrawable().setColor(Color.WHITE);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        navigationView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();

            if (id == R.id.nav_inicio) {
                if (!(activity instanceof MainActivity)) {
                    Intent intent = new Intent(activity, MainActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    activity.startActivity(intent);
                }
            } else if (id == R.id.nav_perfil) {
                if (!(activity instanceof PerfilActivity)) {
                    activity.startActivity(new Intent(activity, PerfilActivity.class));
                }
            } else if (id == R.id.nav_historial_muestras) {
                if (!(activity instanceof HistorialMuestrasActivity)) {
                    activity.startActivity(new Intent(activity, HistorialMuestrasActivity.class));
                }
            } else if (id == R.id.nav_registro_manual) {
                if (activity instanceof MainActivity) {
                    ((MainActivity) activity).abrirRegistroManualDesdeMenu();
                } else {
                    Intent intent = new Intent(activity, MainActivity.class);
                    intent.putExtra("abrirRegistroManual", true);
                    intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                    activity.startActivity(intent);
                }
            } else if (id == R.id.nav_bitacora) {
                if (!(activity instanceof BitacoraActivity)) {
                    activity.startActivity(new Intent(activity, BitacoraActivity.class));
                }
            } else if (id == R.id.nav_agregar_boleta) {
                if (!(activity instanceof BoletaActivity)) {
                    activity.startActivity(new Intent(activity, BoletaActivity.class));
                }
            } else if (id == R.id.nav_config_arduino) {
                if (!(activity instanceof ConfigArduinoActivity)) {
                    activity.startActivity(new Intent(activity, ConfigArduinoActivity.class));
                }
            } else if (id == R.id.nav_cerrar_sesion) {
                FirebaseAuth.getInstance().signOut();
                Intent intent = new Intent(activity, LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                activity.startActivity(intent);
                activity.finish();
            }

            drawerLayout.closeDrawer(GravityCompat.START);
            return true;
        });
    }
}
