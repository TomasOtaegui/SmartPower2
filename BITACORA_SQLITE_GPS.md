# Bitácora local del medidor: SQLite, ubicación y mapa

## Uso

1. Iniciar sesión y abrir el menú lateral **Bitácora del medidor**.
2. Pulsar **Nueva lectura**. Indicar fecha, hora y lectura absoluta del medidor en kWh. La observación es opcional.
3. Para asociar la posición, pulsar **Registrar ubicación actual** estando junto al medidor. Se solicita ubicación precisa o aproximada; la lectura se puede guardar aunque se deniegue el permiso o no haya señal.
4. Pulsar **Guardar lectura**. El registro queda disponible en el historial del teléfono.
5. Usar **Editar** para corregirlo, **Ver mapa** para consultar su posición o **Eliminar** para borrarlo después de confirmar.

La bitácora contiene revisiones y observaciones locales. Las boletas, el perfil y los consumos confirmados conservan su almacenamiento y funcionamiento en Firestore. No se requiere sincronización entre las dos bases.

## SQLite

Se utiliza `SQLiteOpenHelper`, mediante `BitacoraDbHelper`. La base privada de la aplicación se llama `smartpower_bitacora.db` y contiene la tabla `bitacora`:

| Columna | Contenido |
|---|---|
| `_id` | Identificador local autoincremental |
| `usuario_uid` | Identificador del usuario de la sesión Firebase |
| `fecha` | Fecha y hora de la toma, en milisegundos |
| `lectura` | Lectura absoluta en kWh |
| `observacion` | Texto opcional, hasta 1000 caracteres |
| `latitud`, `longitud` | Coordenadas opcionales; se guardan ambas o ninguna |

El CRUD usa inserción, consultas, actualización y eliminación SQL con argumentos parametrizados. Cada operación incluye el UID: cambiar de usuario no muestra ni permite modificar los registros de otra cuenta. Se impiden duplicados con la misma fecha, hora y lectura dentro de una cuenta. Las lecturas deben ser números finitos, no negativos y de tamaño razonable. Las coordenadas se validan antes de guardarlas.

`BitacoraRepository` ejecuta las operaciones con un `ExecutorService` y devuelve los resultados al hilo de la interfaz. La edición conserva el formulario al recrear la pantalla y usa un ViewModel para retener las operaciones pendientes. El listado utiliza RecyclerView con diferencias entre registros.

## Ubicación y mapa

La ubicación se obtiene al pulsar el botón, mediante `LocationManagerCompat.getCurrentLocation`, con permisos de ubicación precisa o aproximada. No se solicita ubicación en segundo plano. La búsqueda se cancela al abandonar la pantalla y tiene un límite de 25 segundos. Si no se obtiene una posición, se explica el problema y se permite guardar sin ella.

El mapa está integrado en la aplicación con Leaflet 1.9.4 y mosaicos de OpenStreetMap. Leaflet y su licencia se incluyen en `app/src/main/assets/mapa`. No se necesita una clave adicional de Google Maps. Se muestra el marcador de la lectura y la atribución de OpenStreetMap. Se usa HTTPS, un User-Agent que identifica SmartPower y la caché normal de WebView; no hay descarga masiva de mapas.

Sin conexión se conservan los registros y sus coordenadas. El mapa base necesita Internet o mosaicos ya disponibles en caché; cuando no se puede cargar se muestra un mensaje. También se puede abrir la ubicación en otra aplicación mediante un Intent implícito `geo:`.

## Verificación realizada

Compilación: `assembleDebug` y `assembleDebugAndroidTest` correctos. `lintDebug` finalizó sin errores; el proyecto conserva advertencias de código y recursos anteriores.

Las 12 pruebas automáticas nuevas pasaron:

| Grupo | Pruebas | Resultado |
|---|---:|---|
| Validación de lectura y coordenadas (`RegistroBitacoraTest`) | 3 | Correcto |
| CRUD, persistencia, aislamiento por usuario, duplicados y consultas parametrizadas (`BitacoraDbTest`) | 6 | Correcto en Pixel 7 |
| Mapa real con marcador/atribución y marcador local sin imágenes del mapa base (`MapaBitacoraTest`) | 2 | Correcto en Pixel 7 |
| Obtención de posición del proveedor GPS (`UbicacionMedidorTest`) | 1 | Correcto en Pixel 7 |

La prueba GPS utiliza una posición simulada del emulador: latitud -33.45, longitud -70.66. La recepción de señal en un teléfono físico debe comprobarse en ese dispositivo.

Para repetir compilación, pruebas unitarias, lint y preparación del APK de pruebas, seleccionar la configuración **Verificar bitácora** en Android Studio. Las pruebas instrumentadas se ejecutan en un emulador; la prueba GPS requiere permisos de ubicación y la posición simulada indicada. Las pruebas SQLite utilizan bases temporales separadas y eliminan únicamente sus propios datos de prueba.

Además se comprobó desde la interfaz con una sesión iniciada: creación con ubicación, edición sin Internet, persistencia tras cerrar y reabrir sin Internet, apertura del mapa y confirmación/cancelación de eliminación. El registro creado para esa comprobación se elimina al terminar.
