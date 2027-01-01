# Ordearly API

Servidor de Ordearly, punto de venta para restaurantes. Java 21, Spring Boot y PostgreSQL. Atiende a muchas empresas; cada una ve solo sus locales.

## Desarrollo

1. `docker compose up -d` crea una base local en el puerto 5433.
2. Define las variables y ejecuta `./mvnw spring-boot:run`:

| Variable | Para qué sirve |
| --- | --- |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Conexión a PostgreSQL |
| `JWT_SECRET` | Firma de las sesiones (obligatoria; por ejemplo, `openssl rand -hex 48`) |
| `CORS_ALLOWED_ORIGINS` | Dirección exacta de la web |
| `REGISTRO_CODIGO` | Opcional: permite registrar empresas con ese código. Vacío, solo con invitación |
| `RECUPERACION_CODIGO` | Opcional: recupera la contraseña de un administrador. Vacíalo al terminar |
| `SWAGGER_ENABLED` | `true` muestra la documentación en `/swagger-ui.html`; solo en desarrollo |

Las pruebas (`./mvnw test`) necesitan esas mismas variables y una base vacía: nunca uses la publicada.

## Carpetas

`src/main/java/com/ordearly/ordearly/` tiene una carpeta por tema (`pedidos`, `caja`, `mesa`, `catalogo`, `reportes`, `usuario`, `local`, `empresa`, `seguridad`). Dentro: `infrastructure` recibe las solicitudes, `application` tiene las reglas, `domain` los datos y consultas, y `dto` lo que entra y sale.

La base se cambia solo con archivos nuevos en `src/main/resources/db/migration`; nunca edites uno ya publicado.

## Publicación

La base está en Supabase y el servidor en Render, con el `Dockerfile`. Subir a `main` no publica: se hace a mano en Render («Manual Deploy»), que revisa `/actuator/health`. Publica el servidor antes que la web.
