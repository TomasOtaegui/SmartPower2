[readme_aplicaci_n_android_smartpower (1).md](https://github.com/user-attachments/files/35719074/readme_aplicaci_n_android_smartpower.1.md)
# ⚡ SmartPower — Aplicación Android de Monitoreo Eléctrico

**SmartPower** es una aplicación móvil nativa para Android (Java) orientada a resolver la falta de visibilidad del consumo eléctrico domiciliario en hogares chilenos. Permite registrar boletas reales, calcular automáticamente la tarifa sectorial (`$/kWh`), visualizar costos estimados en pesos chilenos (`$ CLP`), llevar una bitácora local offline con coordenadas GPS y visualizar la ubicación del medidor en un mapa interactivo.

Proyecto desarrollado en el marco de la asignatura **Programación Android** (en integración con **Proyectos Colaborativos de Innovación Regional** e **Internet de las Cosas**) — *Instituto Profesional Santo Tomás*.

---

## 📋 Resumen de Funcionalidades

### 🆕 Módulos Recientes (Implementados por Jorge Barrientos)
* **🗄️ Bitácora Local Offline con SQLite (`BitacoraActivity`, `BitacoraDbHelper`, `BitacoraRepository`):** CRUD completo (Crear, Consultar, Actualizar y Eliminar) de revisiones y lecturas locales del medidor, con persistencia garantizada sin conexión a Internet y sin alterar los consumos facturados.
* **📍 Geolocalización GPS y Mapa Integrado (`MapaLecturaActivity`, `MapaBitacora`):** Captura de latitud y longitud del dispositivo junto a cada lectura y visualización interactiva mediante el framework **Leaflet** (`leaflet.js`) sobre mosaicos de **OpenStreetMap** dentro de un `WebView` con interceptación local segura (`smartpower.local`).
* **🏗️ Arquitectura Desacoplada:** Incorporación de `EditarBitacoraViewModel`, `BitacoraRepository` y `BitacoraSesion` para separar la lógica de datos y proteger el hilo principal.

### 📱 Módulos Base Consolidados
* **🔐 Autenticación (`LoginActivity`, `PerfilInicialActivity`):** Registro, inicio y cierre de sesión mediante **Firebase Authentication**.
* **📊 Panel Principal (`MainActivity`):** Visualización de costo estimado en `$ CLP`, tarifa del sector (`$/kWh`), última lectura, pestañas por periodo (*Diario*, *Semanal*, *Mensual*, *Anual*), tabla de *Evolución de Transporte de Electricidad* y *Detalle de Boletas* desde **Cloud Firestore**.
* **🧾 Gestión de Boletas (`BoletaActivity`):** Registro de boletas con lecturas anterior/actual, fecha/hora, cargos fijos y dinámicos, cálculo automático de tarifa y captura fotográfica local de respaldo.
* **📜 Historial y Registro Manual (`HistorialMuestrasActivity`):** Consulta cronológica de consumos e ingreso manual de lecturas.
* **👤 Perfil de Usuario (`PerfilActivity`):** Edición de datos personales en Firestore y actualización de contraseña en Firebase Auth.
* **🔌 Configuración IoT / Alertas (`ConfigArduinoActivity`, `AlertaConexionReceiver`):** Registro del dispositivo Arduino/GSM y alertas programadas locales sin permisos SMS restringidos (compatible con Google Play Protect).
* **🎨 Navegación Transversal (`MenuHelper`):** Menú lateral unificado en todas las pantallas principales.

---

## 📸 Capturas de Pantalla

> **Nota:** Guarda tus 4 imágenes dentro de una carpeta llamada `capturas/` en la raíz del repositorio con estos nombres exactos para que GitHub las muestre automáticamente.

| 1. Inicio de Sesión (`LoginActivity`) | 2. Panel Principal (`MainActivity`) |
| :---: | :---: |
| ![Inicio de Sesión](capturas/01_login.jpg) | ![Panel Principal](capturas/02_dashboard.jpg) |

| 3. Bitácora Local y GPS (`EditarBitacoraActivity`) | 4. Mapa de Ubicación (`MapaLecturaActivity`) |
| :---: | :---: |
| ![Bitácora y GPS](capturas/03_bitacora_gps.jpg) | ![Mapa del Medidor](capturas/04_mapa_lectura.jpg) |

---

## 🛠️ Requisitos de Ejecución y Versiones

| Parámetro | Detalle / Versión |
| :--- | :--- |
| **Lenguaje** | Java (Android Nativo) |
| **IDE** | Android Studio (probado en emulador Pixel 7) |
| **Android Gradle Plugin (AGP)** | `[Completar versión en build.gradle, ej. 8.x.x]` |
| **Compile / Target SDK** | API 36 (probado en emulador API 37.0) |
| **Min SDK** | `[Completar minSdk en app/build.gradle, ej. API 24 / Android 7.0]` |
| **JDK** | Java 11 / 17 |
| **Persistencia Remota** | Firebase Authentication + Cloud Firestore |
| **Persistencia Local** | SQLite (`SQLiteOpenHelper`) |
| **Framework de Mapas** | **Leaflet** (`leaflet.js` + OpenStreetMap en `WebView`) |

### Separación de Datos (SQLite vs. Firestore)
* **SQLite (Local):** Almacena la **Bitácora de lecturas y observaciones** (`RegistroBitacora`) junto con sus coordenadas GPS, permitiendo registrar y consultar revisiones en terreno incluso en Modo Avión o sin cobertura.
* **Cloud Firestore (Remoto):** Almacena el **perfil del usuario**, **boletas eléctricas facturadas**, **tarifa sectorial** e **historial sincronizado de consumos**, disponibles en la nube al iniciar sesión.

---

## 🔀 Listado de Intents Implementados

### Intents Explícitos (Navegación interna y paso de datos)
1. **`LoginActivity` → `MainActivity` / `PerfilInicialActivity`:** Redirección tras autenticación exitosa en Firebase.
2. **`MenuHelper` → `MainActivity` / `BoletaActivity` / `HistorialMuestrasActivity` / `PerfilActivity` / `BitacoraActivity` / `ConfigArduinoActivity`:** Navegación transversal desde el menú lateral.
3. **`BitacoraActivity` → `EditarBitacoraActivity`:** Apertura del formulario en modo creación o edición enviando el ID del registro vía `Extras`.
4. **`BitacoraActivity` → `MapaLecturaActivity`:** Transferencia de lectura (`kWh`), fecha/hora y coordenadas (`latitud`, `longitud`) para visualizar el punto en el mapa.

### Intents Implícitos (Interacción con servicios del sistema)
1. **Abrir ubicación en app externa de mapas (`ACTION_VIEW` con URI `geo:`):** Botón *"Abrir en otra aplicación"* en `MapaLecturaActivity`.
2. **Captura fotográfica de boleta (`MediaStore.ACTION_IMAGE_CAPTURE`):** Toma de fotografía de respaldo en `BoletaActivity`.
3. **Selección de imagen desde galería (`ACTION_PICK` / `ACTION_GET_CONTENT`):** Carga de respaldo visual de boleta *(si aplica en `BoletaActivity`)*.
4. **Compartir / otros intents del sistema:** `[Completar o ajustar según los Intents implícitos adicionales configurados en el proyecto]`.

---

## 📂 Estructura del Proyecto

```text
app/src/main/java/com/stt/smartpower/
├── AlertaConexionReceiver.java   # Receptor de alertas programadas (AlarmManager)
├── BitacoraActivity.java         # Listado y gestión CRUD local (SQLite)
├── BitacoraDbHelper.java         # Definición de esquema y tablas SQLite
├── BitacoraRepository.java       # Capa de acceso a datos locales
├── BitacoraSesion.java           # Gestión de contexto de sesión para bitácora
├── BoletaActivity.java           # Registro de boletas, cálculo $/kWh y foto
├── ConfigArduinoActivity.java    # Configuración de dispositivo IoT y alertas
├── EditarBitacoraActivity.java   # Formulario de creación/edición y captura GPS
├── EditarBitacoraViewModel.java  # ViewModel para estado de edición
├── HistorialMuestrasActivity.java# Historial de consumos y muestras
├── LoginActivity.java            # Inicio de sesión y registro (Firebase Auth)
├── MainActivity.java             # Panel principal, pestañas y resúmenes
├── MapaBitacora.java             # Configuración segura de WebView + Leaflet
├── MapaLecturaActivity.java      # Vista de ubicación del medidor en mapa
├── MenuHelper.java               # Menú lateral reutilizable en todas las vistas
├── PerfilActivity.java           # Edición de perfil y cambio de contraseña
├── PerfilInicialActivity.java    # Configuración inicial tras registro
└── RegistroBitacora.java         # Modelo de datos para registros de bitácora
```

---

## ⚙️ Instalación y Compilación

1. **Clonar el repositorio:**
   ```bash
   git clone https://github.com/<tu-usuario>/<nombre-del-repo>.git
   cd <nombre-del-repo>
   ```
2. **Configurar Firebase:**
   * Crear un proyecto de pruebas en Firebase Console con **Authentication** (Correo/Contraseña) y **Cloud Firestore** habilitados.
   * Descargar `google-services.json` y ubicarlo en `app/google-services.json` *(no subir credenciales privadas ni datos personales reales al repositorio)*.
3. **Compilar o instalar APK:**
   * Abrir el proyecto en **Android Studio**, sincronizar Gradle y ejecutar en un dispositivo físico o emulador.
   * Alternativamente, instalar directamente el archivo `.apk` generado en la entrega.

---

## 🧪 Pasos de Prueba Recomendados

1. **Navegación y Autenticación:** Abrir la app, crear o iniciar sesión con una cuenta de prueba en `LoginActivity`, navegar por las vistas desde el menú lateral y verificar el cierre de sesión.
2. **Validaciones:** Intentar guardar un registro en `EditarBitacoraActivity` o `BoletaActivity` con campos obligatorios vacíos o valores inválidos y verificar los mensajes de error.
3. **CRUD Local (SQLite Offline):**
   * Crear un registro en la bitácora (ej. `8000 kWh`), editar su observación y verificar la actualización.
   * Activar **Modo Avión**, cerrar completamente la app y volver a abrirla para comprobar que los datos persisten localmente.
   * Eliminar un registro de prueba y confirmar que desaparece del listado.
4. **GPS y Mapa (Leaflet):** En `EditarBitacoraActivity`, presionar **Registrar ubicación actual**, aceptar el permiso de ubicación, guardar y abrir la vista **Ubicación del medidor** para verificar las coordenadas, el marcador en el mapa y el botón **Abrir en otra aplicación**.
5. **CRUD Remoto (Firestore) y Seguridad:** Registrar una boleta o lectura en el panel principal, comprobar su reflejo en `MainActivity` y verificar que solo usuarios autenticados puedan acceder a sus datos según las reglas de Firestore.

---

## 👥 Equipo de Desarrollo
* **Tomás Otaegui** — Arquitectura base de la aplicación Android, integración de Firebase Authentication y Cloud Firestore, gestión de boletas y cálculo tarifario ($/kWh), panel principal, perfil de usuario, historial y registro manual, unificación UI/UX (MenuHelper), resolución de bloqueo de Google Play Protect, integración IoT (Arduino UNO / SCT-013-050 / SIM800L) y documentación del repositorio.
* **Jorge Barrientos** — Implementación de Bitácora SQLite, CRUD, GPS, Mapa con Leaflet y arquitectura ViewModel/Repository.
