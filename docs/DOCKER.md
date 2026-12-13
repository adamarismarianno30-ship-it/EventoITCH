# Empaquetado y ejecución con Docker

El `Dockerfile` compila el código con Maven y Java 21 en una primera etapa y ejecuta el JAR con Java 21 en una segunda etapa. `docker-compose.yml` levanta dos servicios:

- MySQL 8.4, con el volumen persistente `datos_mysql`.
- La aplicación EventoITCH, publicada en el puerto 8080 y conectada a MySQL mediante la red interna de Compose.

## Ejecución local

1. Instala Docker Desktop.
2. Abre una terminal en la raíz del proyecto.
3. Copia o fusiona las imágenes y archivos que quieras conservar en `./imagenes`.
4. Ejecuta:

```bash
docker compose up -d --build
```

5. Abre `http://localhost:8080/`.

Cada reconstrucción compila el código fuente dentro de Docker, por lo que `docker compose up -d --build` incorpora los cambios de Java, HTML, CSS y recursos sin depender de un JAR viejo en `target`.

La carpeta `./imagenes` de la raíz se monta dentro del contenedor como `/app/imagenes`. Por eso Docker utiliza `FILE_UPLOAD_DIR=/app/imagenes`. Al ejecutar desde Spring Tools, `application.properties` utiliza `./imagenes`, relativa a la raíz del proyecto.

## Migración para QR compartido por evento

Los QR personales siguen en `codigo_qr`. Los QR compartidos de evento se guardan por separado en `codigo_qr_evento`, con un solo registro por evento. Al actualizar una base de datos que ya existe, ejecuta una sola vez el archivo `sql/migracion_qr_evento.sql` en MySQL Workbench antes de abrir la pantalla Códigos QR. En una base nueva, la tabla se crea desde `sql/tspproyecto.sql`.

Las imágenes de QR se guardan como Base64 en MySQL, no como archivos PNG dentro de `imagenes`. Las fotografías, imágenes de espacios, constancias y reportes sí utilizan la carpeta `imagenes`.

## Detener servicios

```bash
docker compose down
```

Este comando conserva los volúmenes. No ejecutes `docker compose down -v` si deseas conservar los datos de MySQL, porque elimina el volumen `datos_mysql`.

## Almacenamiento en Azure

El montaje `./imagenes:/app/imagenes` corresponde al Docker local y a una carpeta del equipo anfitrión. Para una publicación en un servicio de contenedores de Azure, se debe montar un recurso persistente de Azure Files en `/app/imagenes`; el montaje local no crea por sí solo ese almacenamiento en la nube.
