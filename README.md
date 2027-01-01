# 📁 FileSeeker

Explorador de archivos para Android 📱, en teléfono y tablet.

## ✨ Qué puedes hacer

- 🗂️ Recorrer carpetas y el almacenamiento
- 🔎 Buscar por nombre
- 🎛️ Filtrar por tipo, fecha y tamaño
- ↕️ Ordenar por nombre, fecha o tamaño
- 📂 Abrir archivos
- 🗑️ Mover archivos a la papelera, restaurarlos, eliminarlos para siempre o vaciarla con Vaciar papelera
- 📤 Compartir un archivo con el botón Compartir, hacia WhatsApp, correo, Drive u otra app instalada
- 🎬 Reproducir audio y video con VLC, sin convertir el archivo
- 🌗 Cambiar entre tema oscuro y claro

## 🧩 Organización

El código de la app está separado por responsabilidad:

- `MainActivity` arma la pantalla y las acciones
- `FileCatalog` y `BrowseQuery` listan, filtran y ordenan
- `FileTypes` reconoce el tipo y el MIME
- `TrashStore` mueve, restaura y borra
- `EntryAdapter` pinta cada fila
- `ThemeStore` guarda el tema
- `PlayerActivity` reproduce audio y video

## 💅 Estilo y pre-commit

Hace falta Node.js 20 o superior.

```bat
npm install
npm run format
```

Prettier revisa Markdown, JSON, XML y Kotlin. El hook de Husky corre `npm run format:check` antes de cada commit.

## 🛠️ Compilar el APK

Hace falta JDK 17 o superior y el Android SDK.

```bat
cd android
gradlew.bat assembleDebug
```

El APK queda en `android\app\build\outputs\apk\debug\app-debug.apk`.

## 🚀 Release

La versión publicada está en GitHub Releases, con el APK adjunto.

## 📦 Repositorio

https://github.com/RaffyRod/FileSeeker
