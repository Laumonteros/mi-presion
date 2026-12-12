# Mi Presión

Aplicación nativa para Android diseñada para **registrar y seguir la presión arterial todos los días** de forma simple, rápida y clara, pensada para personas que necesitan tomarse la presión dos veces al día y llevar un historial ordenado a su médico.

---

## ¿Qué hace esta app? (Ficha de uso simple)

- **100% privada y sin internet:** No pide cuenta, contraseña ni conexión a internet. Todos los datos se guardan únicamente en el celular.
- **Carga rápida:** Un botón grande (**"Nueva medición"**) abre el teclado numérico para anotar la presión **Sistólica (alta)** y **Diastólica (baja)** en segundos.
- **Ayuda inteligente para evitar errores:** Si alguien escribe los valores abreviados como se dicen habitualmente (por ejemplo `13` y `8`), la app pregunta si quiso decir `130 / 80 mmHg` y los corrige con un solo toque.
- **Semáforo de colores:** Cada medición se clasifica al instante con color e ícono para entender rápido el resultado:
  - **Verde (Normal):** Sistólica hasta **139 mmHg** y Diastólica hasta **90 mmHg**.
  - **Naranja (Alta / Precaución):** Sistólica entre **140 y 189 mmHg**, o Diastólica **mayor a 90 mmHg**.
  - **Rojo (Peligrosa / Alerta):** Sistólica de **190 mmHg o más**.
  *(Si tu médico te indicó otros valores de referencia, podés ajustarlos desde la pestaña **Exportar**).*
- **Recordatorios diarios:** Permite configurar **2 avisos automáticos por día** (por defecto a las **09:00** y a las **21:00**) para no olvidarse ninguna toma.
- **Historial y promedios:** Muestra la última medición, los promedios de los **últimos 7 y 30 días**, y la lista ordenada por día (con opción de editar o borrar cada toma).
- **Gráfico de evolución:** Permite ver en líneas cómo evoluciona la presión en los últimos 7, 30, 90 días o en todo el historial.
- **Reporte listo para el médico (PDF o WhatsApp):** Genera un **archivo PDF** prolijo con tabla de fechas, horarios, valores, estado y promedios, listo para imprimir o enviar por WhatsApp o correo electrónico.

---

## Cómo usarla paso a paso

### 1. Registrar una medición
1. Abrí **Mi Presión** y tocá el botón verde **"Nueva medición"**.
2. Ingresá la **Sistólica (alta)** y la **Diastólica (baja)** tal como aparecen en el tensiómetro (ej. `120` y `80`).
3. La fecha, la hora y el momento del día (*Mañana*, *Tarde* o *Noche*) se completan solos, pero podés tocarlos si estás cargando una toma anterior.
4. *(Opcional)* Agregá una nota breve tocando un atajo como *"En reposo"* o *"Antes de la pastilla"*.
5. Tocá **Guardar**. Vas a ver al instante el resultado con su color del semáforo.

### 2. Ver tu evolución
- En la pestaña **Inicio** ves la última toma, el promedio semanal/mensual y el historial agrupado por día.
- En la pestaña **Gráficos** podés filtrar por **7 días**, **30 días**, **90 días** o **Todo** para ver la tendencia en pantalla.

### 3. Configurar los recordatorios diarios
1. Entrá a la pestaña **Exportar**.
2. En **Recordatorios diarios**, activá o desactivá la toma de la **Mañana** y la de la **Noche**, y tocá la hora para elegir el horario que prefieras.

### 4. Enviar el reporte al médico
1. Entrá a la pestaña **Exportar**.
2. Elegí el período (por ejemplo, **Último mes** o un rango de fechas personalizado).
3. Tocá **"Generar y compartir PDF"** para crear el documento y enviarlo por WhatsApp, correo o imprimirlo (también podés tocar **"Enviar resumen en texto"** si preferís copiarlo rápido en un mensaje).

---

## Cómo instalar el APK en un celular Android

1. Descargá el archivo `.apk` de la aplicación.
2. En el celular, tocá el archivo descargado para iniciar la instalación.
3. Si es la primera vez que instalás una app fuera de Play Store, Android te pedirá permiso: tocá **Configuración → Permitir desde esta fuente**, volvé atrás y tocá **Instalar**.
4. *(Opcional)* Si aparece un aviso de Play Protect por no provenir de la tienda, tocá **Más detalles → Instalar de todas formas**.

---

## Datos técnicos (para compilar desde el código fuente)

- **Tecnología:** Kotlin, Jetpack Compose, Material Design 3, MVVM (`StateFlow` / Coroutines).
- **Almacenamiento local:** Room (SQLite) para mediciones y DataStore Preferences para horarios de recordatorios y umbrales personalizados.
- **Notificaciones y PDF:** `WorkManager` (offline) y `android.graphics.pdf.PdfDocument` + `FileProvider`.
- **Compatibilidad:** Android 8.0 o superior (`minSdk = 26`, `targetSdk = 35`).

### Compilar en Android Studio o por consola
1. Abrí esta carpeta en **Android Studio** (requiere JDK 17).
2. O desde la terminal:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```
   El APK compilado se genera en `app/build/outputs/apk/debug/app-debug.apk`.

---

> **Aviso médico:** *Mi Presión* es únicamente una herramienta de registro personal y **no reemplaza la consulta, el diagnóstico ni las indicaciones de un profesional de la salud**. Ante valores muy elevados o síntomas, consulte a un médico.
