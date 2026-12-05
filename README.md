# DonghuaStream para CloudStream

Extensión experimental para explorar todo el catálogo de donghuastream.org, buscar series y abrir sus episodios. Las opciones públicas del reproductor se delegan en los extractores de CloudStream. No incluye anuncios propios, rastreadores, vídeos ni credenciales.

## Instalación

Tras la publicación, añadir a CloudStream:

https://raw.githubusercontent.com/Lumina1724/DonghuaStreamCloudStream/builds/repo.json

## Estado

La compilación local se ha realizado, pero falta la compilación en GitHub y probar la instalación y reproducción en Android. Los idiomas de cada servidor son etiquetas de la web; no se han inspeccionado pistas de audio ni reproducido vídeos. Un servidor sin extractor compatible no producirá enlace. No se elude DRM, autenticación ni restricciones del proveedor.

## Desarrollo

JDK 17 y Android SDK 35:

```
python3 verificar-proyecto.py
./gradlew make makePluginsJson
GITHUB_REPOSITORY=Lumina1724/DonghuaStreamCloudStream python3 preparar-publicacion.py
```

GitHub Actions publica `.cs3`, `plugins.json` y `repo.json` en la rama `builds` solo tras compilar y validar el paquete.
