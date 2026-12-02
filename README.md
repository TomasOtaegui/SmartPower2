[readme_aplicaci_n_android_smartpower.md](https://github.com/user-attachments/files/35717492/readme_aplicaci_n_android_smartpower.md)
# ⚡ SmartPower — App Android de Monitoreo Eléctrico IoT

**SmartPower** es una aplicación móvil desarrollada para Android que permite a los hogares monitorear su consumo eléctrico en **pesos chilenos ($ CLP)**, gestionar sus boletas de luz, llevar un historial detallado de lecturas y recibir alertas ante cortes de suministro o desconexión del dispositivo IoT.

Proyecto desarrollado en el marco de las asignaturas **Proyectos Colaborativos de Innovación Regional (PCIR)** e **Internet de las Cosas (IoT)** — *Instituto Profesional Santo Tomás*.

---

## 🚀 Funcionalidades Principales

### 🆕 Últimas Mejoras Implementadas *(por Jorge Barrientos)*
* **📍 Ubicación GPS y Vista GPS/Mapa:** Captura de coordenadas geográficas del dispositivo/vivienda y visualización interactiva en una vista dedicada de mapa.
* **🗄️ Persistencia Local con SQLite:** Base de datos local integrada en el teléfono para almacenamiento rápido, consulta offline y respaldo de registros.
* **🔄 Implementación de CRUD Completo:** Operaciones completas de **C**reación, **L**ectura, **A**ctualización y **E**liminación de registros directamente desde la aplicación.
* **🧩 Integración de Nuevo Framework:** Incorporación de `[Nombre del Framework]` para potenciar la arquitectura y los componentes de la app.

### 📱 Módulos Base Consolidados
* **🔐 Autenticación y Nube (Firebase):** Inicio de sesión y gestión de cuentas con **Firebase Authentication**, más sincronización en tiempo real de perfiles, boletas y consumos en **Cloud Firestore**.
* **📊 Panel Principal (`MainActivity`):**
  * Visualización del costo estimado en **$ CLP** y consumo en **kWh**.
  * Pestañas de consulta por periodo: **Diario**, **Semanal**, **Mensual** y **Anual**.
  * Tarifa sectorial automática (`$/kWh`) y registro de la última lectura del medidor.
  * Tablas de *Evolución de Transporte de Electricidad* y *Detalle de Boletas* (Arriendo, Administración y Total).
* **🧾 Registro de Boletas (`BoletaActivity`):** Ingreso de lecturas anterior/actual, fecha y hora, cargos base y otros cargos dinámicos, cálculo automático de tarifa `$/kWh` y captura de foto de respaldo almacenada localmente.
* **📜 Historial de Muestras y Registro Manual (`HistorialMuestrasActivity`):** Listado cronológico de consumos con distinción de origen (`ARDUINO` / `MANUAL`) e ingreso manual directo desde el medidor domiciliario.
* **👤 Perfil de Usuario (`PerfilActivity`):** Edición de datos personales (nombre, dirección, teléfono) en Firestore y cambio seguro de contraseña en Firebase Auth.
* **🔌 Configuración IoT / Arduino (`ConfigArduinoActivity` y `AlertaConexionReceiver`):** Registro del dispositivo, alertas programadas ante falta de respuesta (`AlarmManager`) y compilación limpia sin permisos SMS restringidos para evitar bloqueos de **Google Play Protect**.
* **🎨 Interfaz Unificada (`MenuHelper`):** Menú lateral desplegable transversal en todas las pantallas principales y diseño con tarjetas Material y márgenes consistentes (`20dp`).

---

## 🛠️ Stack Tecnológico

| Capa | Tecnología / Herramienta |
| :--- | :--- |
| **Plataforma Móvil** | Android Nativo (Java / Android Studio) |
| **Framework Adicional** | `[Nombre del Framework]` |
| **Base de Datos Remota** | Firebase Authentication & Cloud Firestore |
| **Base de Datos Local** | SQLite |
| **Geolocalización** | Servicios GPS de Android + Vista de Mapa |
| **Hardware IoT Compatible** | Arduino UNO, Sensor no invasivo SCT-013-050 (50A/1V), Módulo GSM SIM800L, Mini UPS (LM2596) |

---

## 📂 Estructura General de Módulos

```text
app/src/main/java/com/stt/smartpower/
├── MainActivity.java               # Panel principal, pestañas y resumen de costos
├── BoletaActivity.java             # Registro de boletas, cálculo $/kWh y foto local
├── HistorialMuestrasActivity.java  # Historial completo de lecturas y consumos
├── PerfilActivity.java             # Gestión de datos del usuario y contraseña
├── ConfigArduinoActivity.java      # Configuración del dispositivo IoT y alertas
├── AlertaConexionReceiver.java     # Receptor de alertas programadas (AlarmManager)
├── MenuHelper.java                 # Navegación lateral unificada entre vistas
└── [Módulos GPS / Mapa / SQLite / CRUD]
```

---

## ⚙️ Instalación y Configuración Local

### Requisitos Previos
* **Android Studio** (versión reciente recomendada).
* **JDK 11** o superior.
* Cuenta de **Firebase** con un proyecto configurado (Authentication + Cloud Firestore).

### Pasos para Ejecutar
1. **Clonar el repositorio:**
   ```bash
   git clone https://github.com/<tu-usuario>/<nombre-del-repo>.git
   cd <nombre-del-repo>
   ```
2. **Configurar Firebase:**
   * Descarga tu archivo `google-services.json` desde la consola de Firebase.
   * Colócalo dentro de la carpeta `app/` del proyecto.
3. **Configurar permisos / API Key de Mapa (si aplica):**
   * Verifica los permisos de ubicación (`ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION`) en `AndroidManifest.xml` y, en caso de usar Google Maps SDK, agrega tu API Key en `local.properties` o en el manifiesto.
4. **Compilar y ejecutar:**
   * Abre el proyecto en Android Studio, sincroniza Gradle y ejecuta la aplicación en un emulador o teléfono Android físico.

---

## 🔒 Nota sobre Seguridad y Google Play Protect

Para garantizar la instalación fluida del archivo `.apk` en dispositivos Android reales sin bloqueos de seguridad, se retiraron los permisos restringidos de telefonía (`READ_SMS`, `RECEIVE_SMS`, `SEND_SMS`). La aplicación opera mediante sincronización en la nube (**Firebase**), almacenamiento local (**SQLite**) y **Registro Manual** integrado.

---

## 👥 Equipo de Desarrollo

Proyecto colaborativo desarrollado por el equipo **SmartPower** (IP Santo Tomás):
* **Jorge Barrientos** — Implementación de GPS/Mapa, SQLite, CRUD y nuevo framework.
* `[Nombre Integrante 2]`
* `[Nombre Integrante 3]`
* `[Nombre Integrante 4]`
* `[Nombre Integrante 5]`
* `[Nombre Integrante 6]`
