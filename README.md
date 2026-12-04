# Lugares

Un catálogo de lugares pensado primero para el mapa.

**Lugares** es una pequeña aplicación web completa para recopilar y explorar puntos de interés. Inicia sesión para consultar lugares en un mapa interactivo de OpenStreetMap o en una lista con búsqueda, y administra lugares, categorías, usuarios, roles y permisos desde un entorno de administración sencillo. La interfaz está escrita en español.

---

## Contenido

- [Funcionalidades](#funcionalidades)
- [Tecnologías](#tecnologías)
- [Arquitectura](#arquitectura)
- [Inicio rápido con Docker](#inicio-rápido-con-docker)
- [Configuración](#configuración)
- [Cuentas, roles y permisos](#cuentas-roles-y-permisos)
- [Descripción general de la API](#descripción-general-de-la-api)
- [Base de datos y migraciones](#base-de-datos-y-migraciones)
- [Estructura del proyecto](#estructura-del-proyecto)
- [Desarrollo local sin Docker](#desarrollo-local-sin-docker)
- [Solución de problemas](#solución-de-problemas)
- [Notas de seguridad](#notas-de-seguridad)

---

## Funcionalidades

- **Mapa interactivo** — Leaflet y teselas de OpenStreetMap con un marcador por lugar, ventanas emergentes y zoom automático para ajustar los resultados actuales.
- **Lista y búsqueda** — cambia entre la vista de mapa y la vista de lista y filtra lugares por nombre o descripción mientras escribes.
- **Gestión de lugares** — crea, modifica y elimina lugares con nombre, descripción, coordenadas y categoría.
- **Categorías** — agrupa lugares en categorías para mantener el catálogo organizado.
- **Usuarios y control de acceso** — cuentas con contraseñas cifradas mediante BCrypt, roles y permisos detallados aplicados por la API.
- **Autenticación JWT** — tokens de inicio de sesión sin estado (HS256, caducidad de 12 horas), almacenados en el navegador y enviados como `Authorization: Bearer …`.
- **Datos de demostración** — el primer inicio carga lugares de ejemplo y una cuenta de administrador lista para usar: **`admin` / `changeme1`**.
- **Pila de un solo comando** — PostgreSQL, la API y la aplicación web se inician juntos con Docker Compose.

## Tecnologías

| Capa           | Tecnología                                                                          |
| -------------- | ----------------------------------------------------------------------------------- |
| Frontend       | Vue 3 (Composition API), Vite 6, Leaflet 1.9, CSS normal                            |
| Servidor web   | nginx 1.27 (sirve la SPA compilada y redirige `/api`)                               |
| Backend        | Java 21, Spring Boot 4, Spring Web, Spring Data JPA, Spring Security                |
| Autenticación  | Spring Security OAuth2 Resource Server, JWT (HS256), BCrypt                         |
| Base de datos  | PostgreSQL 17, migraciones de Flyway                                                |
| Orquestación   | Docker Compose                                                                      |

## Arquitectura

```text
                   Red de Docker Compose
┌──────────────┐        ┌────────────────────┐        ┌──────────────────┐
│  Navegador   │  :8081 │      frontend      │  /api  │     backend      │
│              ├───────►│  nginx + Vue SPA   ├───────►│  Spring Boot API │
└──────────────┘        └────────────────────┘        └────────┬─────────┘
                                                               │ JDBC
                                                               ▼
                                                      ┌──────────────────┐
                                                      │  postgres:17     │
                                                      │ volumen: datos   │
                                                      └──────────────────┘
```

- El navegador se comunica únicamente con nginx en el puerto **8081**.
- nginx sirve la aplicación Vue compilada y redirige todo lo que esté bajo `/api/` al backend.
- El backend gestiona el esquema de la base de datos mediante Flyway y lo valida con Hibernate (`ddl-auto: validate`).
- Los datos de PostgreSQL residen en el volumen Docker `postgres_data`, por lo que se conservan al reiniciar los contenedores.

## Inicio rápido con Docker

### Requisitos previos

- Docker Engine con Compose v2 (`docker compose version`)
- Acceso a Internet para descargar inicialmente las imágenes y las dependencias, y para obtener las teselas del mapa de OpenStreetMap
- Puertos **8081**, **8080** y **5432** libres en el equipo

### Iniciar la pila

Desde la raíz del proyecto:

```bash
docker compose up --build
```

La primera compilación descarga las dependencias de Maven y npm, por lo que tardará unos minutos. Espera a que el backend termine de iniciarse (aparecerá una línea de registro que contiene `Started LugaresApplication`) y a que el contenedor frontend esté activo.

Después, abre:

**<http://localhost:8081>**

### Credenciales predeterminadas

La migración de la base de datos crea una cuenta de administrador. Inicia sesión con:

| Usuario  | Contraseña  |
| -------- | ----------- |
| `admin`  | `changeme1` |

Cambia esta contraseña después del primer inicio de sesión (consulta [Cuentas, roles y permisos](#cuentas-roles-y-permisos)). Sirve únicamente para facilitar el desarrollo local.

### Ejecutar en segundo plano

```bash
docker compose up --build -d     # iniciar en segundo plano
docker compose logs -f backend   # seguir los registros de la API
docker compose down              # detener la pila (conservar los datos)
docker compose down -v           # detener y eliminar el volumen de la base de datos
```

> **Nota:** `docker compose down -v` elimina permanentemente todos los lugares, usuarios y configuraciones almacenados en PostgreSQL. En el siguiente inicio, Flyway vuelve a crear y rellenar la base de datos.

### Servicios y puertos

| Servicio   | Puerto del contenedor | Puerto del equipo | Finalidad                                  |
| ---------- | --------------------- | ----------------- | ------------------------------------------ |
| `frontend` | 80                    | **8081**          | Aplicación web y proxy inverso para `/api` |
| `backend`  | 8080                  | **8080**          | API REST (expuesta para depuración con curl o clientes de API) |
| `postgres` | 5432                  | **5432**          | Base de datos PostgreSQL                   |

Para el uso normal solo es necesario el frontend; los otros dos se exponen para la depuración y las herramientas de base de datos.

## Configuración

La configuración de ejecución se encuentra en [`docker-compose.yml`](docker-compose.yml):

| Variable                    | Valor predeterminado (Compose)      | Descripción                                                  |
| --------------------------- | ----------------------------------- | ------------------------------------------------------------ |
| `POSTGRES_DB`               | `lugares`                           | Nombre de la base de datos creado por la imagen de Postgres  |
| `POSTGRES_USER`             | `lugares`                           | Usuario de la base de datos                                  |
| `POSTGRES_PASSWORD`         | `lugares`                           | Contraseña de la base de datos                               |
| `SPRING_DATASOURCE_URL`     | `jdbc:postgresql://postgres:5432/lugares` | URL JDBC utilizada por el backend                     |
| `SPRING_DATASOURCE_USERNAME`| `lugares`                           | Usuario de la base de datos del backend                      |
| `SPRING_DATASOURCE_PASSWORD`| `lugares`                           | Contraseña de la base de datos del backend                   |
| `JWT_SECRET`                | `local-dev-jwt-secret-key-32bytes!` | Clave HMAC para firmar tokens: **debe tener al menos 32 bytes** |

Para cambiar un valor, modifica el bloque `environment:` de `docker-compose.yml` (o añade un archivo `docker-compose.override.yml`) y reinicia con `docker compose up -d`. Si cambias el nombre o las credenciales de la base de datos, actualiza los servicios `postgres` y `backend` para mantenerlos sincronizados.

El backend también acepta cualquier configuración estándar de Spring Boot; consulta [`backend/src/main/resources/application.yml`](backend/src/main/resources/application.yml) para ver los valores locales predeterminados.

## Cuentas, roles y permisos

El acceso se basa en roles. Un usuario tiene roles; cada rol agrupa permisos y la API comprueba los permisos de cada endpoint.

| Permiso         | Permite                                                                  |
| --------------- | ------------------------------------------------------------------------ |
| `read lugares`  | Consultar lugares (`GET /api/lugares`) y categorías (`GET /api/categorias`) |
| `write lugares` | Crear, modificar y eliminar lugares                                      |
| `manage`        | Gestionar categorías y administrar usuarios, roles y permisos            |

La aplicación incluye dos roles:

| Rol                 | Permisos                                           |
| ------------------- | -------------------------------------------------- |
| `read-only lugares` | `read lugares`                                     |
| `edit lugares`      | `read lugares`, `write lugares`, `manage`          |

La cuenta de administrador creada inicialmente es el usuario **`admin`** con la contraseña **`changeme1`**, y tiene el rol `edit lugares`, por lo que puede acceder a todas las secciones de la aplicación. Para cambiar su contraseña, inicia sesión, abre **Usuarios y permisos → Usuarios**, modifica `admin`, introduce una contraseña nueva y guarda los cambios. Las contraseñas nuevas deben tener al menos 8 caracteres.

Los administradores pueden crear usuarios y roles adicionales desde la misma pantalla. Usa la pestaña **Permisos** para revisar los permisos disponibles al crear un rol; incluye `manage` en un rol si sus usuarios deben administrar cuentas y categorías.

## Descripción general de la API

Todos los endpoints están bajo `/api`. Las solicitudes distintas del inicio de sesión requieren `Authorization: Bearer <token>`.

| Método                 | Endpoint             | Permiso necesario                  |
| ---------------------- | -------------------- | ---------------------------------- |
| `POST`                 | `/api/auth/login`    | Público — devuelve un JWT          |
| `GET`                  | `/api/hello`         | Público — comprobación de demostración de la base de datos |
| `GET`                  | `/api/lugares`       | `read lugares`                     |
| `GET`                  | `/api/lugares/{id}`  | `read lugares`                     |
| `POST/PUT/DELETE`      | `/api/lugares[/{id}]`| `write lugares`                    |
| `GET`                  | `/api/categorias`    | `read lugares` o `manage`          |
| `POST/PUT/DELETE`      | `/api/categorias[/{id}]` | `manage`                       |
| `GET/POST/PUT/DELETE`  | `/api/usuarios[/{id}]` | `manage`                         |
| `GET/POST/PUT/DELETE`  | `/api/roles[/{id}]`  | `manage`                           |
| `GET/POST/PUT/DELETE`  | `/api/permisos[/{id}]` | `manage`                         |

**Ejemplo de inicio de sesión**

```bash
curl -X POST http://localhost:8081/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"changeme1"}'
```

La respuesta contiene un `token`. Úsalo en las solicitudes posteriores:

```bash
curl http://localhost:8081/api/lugares \
  -H "Authorization: Bearer <token>"
```

Las credenciales no válidas devuelven `401`; un token válido sin el permiso necesario devuelve `403`.

## Base de datos y migraciones

Flyway se ejecuta automáticamente al iniciar el backend, por lo que el esquema se crea y actualiza sin intervención. Las migraciones están en [`backend/src/main/resources/db/migration`](backend/src/main/resources/db/migration):

| Migración                      | Qué hace                                                        |
| ------------------------------ | --------------------------------------------------------------- |
| `V1__init.sql`                 | Tabla de demostración `greetings` utilizada por `/api/hello`    |
| `V2__lugares_usuarios.sql`     | Esquema principal: lugares, categorías, usuarios, roles y permisos |
| `V3__usuario_password.sql`     | Hashes de contraseñas y cuenta inicial `admin`                  |
| `V4__seed_lugares.sql`         | Categoría y cinco lugares de ejemplo (Paterna, Valencia, Paris, San Francisco, London) |
| `V5__manage_permission.sql`    | Añade `manage` y lo asigna al rol `edit lugares`                |

Como Hibernate se ejecuta con `ddl-auto: validate`, modifica el esquema añadiendo una nueva migración de Flyway en lugar de editar una existente. Nunca edites una migración que ya se haya aplicado a una base de datos importante.

Para explorar directamente la base de datos:

```bash
docker compose exec postgres psql -U lugares -d lugares
```

## Estructura del proyecto

```text
.
├── docker-compose.yml          # Postgres + backend + frontend
├── backend/
│   ├── Dockerfile              # Compilación Maven multietapa → imagen JRE
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/lugares/   # Aplicación, modelo, repositorio, servicio, seguridad y web
│       └── resources/
│           ├── application.yml
│           └── db/migration/   # Migraciones SQL de Flyway
└── frontend/
    ├── Dockerfile              # Compilación Vite → imagen nginx
    ├── nginx.conf              # Respaldo SPA y proxy inverso /api
    ├── vite.config.js          # Proxy de desarrollo a localhost:8080
    └── src/
        ├── App.vue             # Inicio de sesión, navegación y pantallas de administración
        ├── PlaceMap.vue        # Mapa Leaflet
        └── main.js
```

## Desarrollo local sin Docker

Docker Compose es la forma recomendada de ejecutar Lugares. Si prefieres ejecutar las partes directamente, necesitas PostgreSQL, JDK 21 y Node.js 22.

**Base de datos** — crea una base de datos y un usuario que coincidan con los valores predeterminados, o configura el backend para usar los tuyos mediante las mismas variables `SPRING_DATASOURCE_*`.

**Backend**

```bash
cd backend
mvn spring-boot:run
```

La API escucha en <http://localhost:8080>.

**Frontend**

```bash
cd frontend
npm install
npm run dev
```

Vite sirve la aplicación en <http://localhost:5173> y redirige `/api` al backend en el puerto 8080, por lo que no se necesita ninguna configuración adicional.

## Solución de problemas

| Síntoma | Causa probable y solución |
| ------- | ------------------------- |
| `port is already allocated` | Uno de los puertos 8080, 8081 o 5432 está en uso. Detén el otro proceso o cambia la parte del puerto del equipo en `docker-compose.yml`. |
| El backend termina con `JWT secret must be at least 32 bytes` | `JWT_SECRET` es demasiado corto. Usa un valor más largo (32 bytes o más) en `docker-compose.yml`. |
| El inicio de sesión falla con la cuenta creada inicialmente | El volumen de la base de datos es anterior a la migración de datos iniciales o se cambió la contraseña. Inspecciona los registros de `backend` para consultar los resultados de Flyway, o restablece el volumen con `docker compose down -v` (destruye los datos). |
| El mapa está vacío o las teselas aparecen grises | Las teselas de OpenStreetMap se descargan de Internet; comprueba la conectividad o si existe un proxy bloqueante. |
| El frontend carga, pero las llamadas a la API fallan | Puede que el backend siga iniciándose. Consulta `docker compose logs -f backend` y vuelve a intentarlo cuando aparezca `Started LugaresApplication`. |
| Error de validación de Flyway después de cambiar SQL | Se modificó una migración ya aplicada. Restaura el archivo o, para una base de datos local descartable, vuelve a crear el volumen con `docker compose down -v`. |

## Notas de seguridad

Este proyecto está configurado para desarrollo local y demostraciones. Antes de hacerlo accesible fuera de tu equipo:

- Sustituye `JWT_SECRET` por un secreto fuerte generado aleatoriamente y no lo incluyas en el control de versiones.
- Cambia la contraseña inicial de `admin` y revisa todas las cuentas, roles y permisos.
- Usa credenciales de base de datos distintas de las predeterminadas y evita publicar el puerto 5432 salvo que sea necesario.
- Coloca la aplicación detrás de HTTPS (por ejemplo, con un proxy inverso que termine TLS) y revisa la limitación de intentos de inicio de sesión, que no está integrada.
- Haz una copia de seguridad del volumen de PostgreSQL antes de actualizarlo o realizar tareas destructivas.
