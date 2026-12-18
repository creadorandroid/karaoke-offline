# Karaoke Offline (Android)

Aplicación Android básica para reproducir videos locales, mostrar letras sincronizadas desde archivos `.lrc` y cambiar el tono sin cambiar la velocidad.

## Funciones
- Reproduce videos seleccionados desde el almacenamiento del dispositivo mediante el selector de archivos de Android.
- Lee archivos de letras sincronizadas `.lrc` (UTF-8).
- Muestra la línea actual y la siguiente según el tiempo de reproducción.
- Ajusta el tono entre −6 y +6 semitonos, manteniendo la velocidad en 1x.
- No requiere permisos generales de almacenamiento ni conexión a Internet: utiliza el selector de archivos del sistema.

## Cómo preparar las canciones
1. Guardá el video de karaoke en el celular o tablet (por ejemplo, MP4).
2. Para ver la letra sincronizada, guardá también un archivo `.lrc` correspondiente a esa canción.
3. Abrí el video desde **Abrir video** y luego la letra desde **Abrir letra**.

Un archivo LRC tiene marcas de tiempo, por ejemplo:

```text
[00:12.00]Primera línea de la canción
[00:17.50]Segunda línea de la canción
[00:23.00]Tercera línea de la canción
```

El video puede tener ya la letra incrustada; en ese caso se verá como parte de la imagen. El archivo LRC agrega la letra sincronizada en el panel inferior.

## Crear el APK con Android Studio
1. Instalá Android Studio en una computadora.
2. Elegí **Open** y seleccioná la carpeta `KaraokeOffline` descomprimida.
3. Esperá a que Gradle sincronice el proyecto (la primera compilación requiere Internet para descargar Android Gradle Plugin y dependencias).
4. En el menú **Build > Build Bundle(s) / APK(s) > Build APK(s)**, generá el APK.
5. Copiá el APK al Android e instalalo. Una vez instalada, la reproducción de archivos locales funciona sin Internet.

## Requisitos técnicos
- Android 6.0 (API 23) o superior.
- Proyecto configurado con compileSdk 35.
- AndroidX Media3 / ExoPlayer.

## Alcance de esta primera versión
Esta entrega contiene el proyecto fuente Android Studio, no un APK ya compilado. La primera compilación necesita Android Studio y conexión para descargar dependencias. Después, el uso normal de la app es sin conexión. La aplicación no descarga videos ni letras: deben estar guardados previamente en el dispositivo.
