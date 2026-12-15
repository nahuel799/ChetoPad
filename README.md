# ChetoPad 1.0

Groovebox para Android, en español, offline. Kotlin + Jetpack Compose.

## Funciones implementadas
- 16 pads con samples WAV originales sintetizados (batería, percusión, bajo, acorde y efectos).
- SoundPool, reproducción superpuesta y feedback visual al tocar.
- Secuenciador de 16 pasos para cada pad, loop, tempo 60–180 BPM y grabación de golpes al paso actual con REC.
- Mixer con volumen general y por pad.
- Mantener presionado un pad para renombrarlo, importar audio o grabar desde el micrófono.
- Proyectos locales nombrados y guardado automático.

## Obtener el APK con GitHub (sin instalar Android Studio)
1. Crear un repositorio privado vacío en GitHub.
2. Descomprimir este ZIP. Desde la carpeta ChetoPad ejecutar en Git Bash:
   ```sh
   git init -b main
   git add .
   git commit -m "ChetoPad v1.0"
   git remote add origin https://github.com/TU_USUARIO/ChetoPad.git
   git push -u origin main
   ```
3. En GitHub abrir Actions > Compilar ChetoPad APK. El push inicia el workflow; también se puede ejecutar con Run workflow.
4. Cuando termine correctamente, descargar el artifact ChetoPad-APK, descomprimir y copiar app-debug.apk al celular.
5. Abrir el APK y autorizar la instalación desde esa fuente si Android lo solicita. Es un APK de desarrollo firmado con una clave debug, no una publicación de Play Store.

## Android Studio / compilación local
Abrir la carpeta ChetoPad (la que contiene settings.gradle.kts). Requiere JDK 17, Gradle 8.9, Android SDK Platform 35 y Build Tools 35.0.0. No se incluye el Gradle Wrapper binario. Si Android Studio solicita seleccionar Gradle, usar una instalación local 8.9 o generar el wrapper con `gradle wrapper --gradle-version 8.9` usando Gradle instalado. Después ejecutar `gradlew.bat :app:assembleDebug` (Windows) o `./gradlew :app:assembleDebug` (Linux/macOS). También se puede usar Build > Build APK(s). Salida: `app/build/outputs/apk/debug/app-debug.apk`.

## Uso
- ▶ reproduce el patrón inicial; ■ lo detiene.
- REC captura los golpes en los 16 pasos mientras suena el patrón. No graba una pista de audio mezclada.
- Secuenciador permite editar las 16 pistas. Limpiar borra la pista seleccionada.
- Mixer ajusta niveles. Proyectos permite guardar y recuperar patrones, niveles y referencias a samples internos.
- Los audios importados/grabados se copian al almacenamiento privado de la aplicación. El permiso de micrófono se pide únicamente al grabar.

## Alcance y verificación
Primera versión de código fuente. No se pudo compilar ni ejecutar en un dispositivo en el entorno de creación por ausencia de SDK/Gradle y acceso a los repositorios de dependencias. El workflow también debe verificarse en GitHub. El secuenciador usa temporización monotónica con corutinas y SoundPool, no un motor DSP con precisión de muestra. SoundPool está diseñado para samples cortos y limita el tamaño decodificado de cada sonido (aproximadamente 1 MB); usar preferentemente audios de pocos segundos. No incluye exportación WAV de la mezcla, efectos, sintetizador editable, bancos extra ni reproducción en segundo plano. La compatibilidad, grabación y multitáctil deben probarse en un teléfono real.
