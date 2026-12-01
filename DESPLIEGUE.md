# Despliegue de ms-agenda

Destino: Railway, como **JAR sin Dockerfile**, según la distribución de ejemplo del documento del proyecto.

## 1. Base de datos

Cada servicio usa su propia base (MySQL) o esquema (PostgreSQL) con **su propio usuario**. Elige un motor y ejecuta los dos scripts como administrador, en orden. Antes, cambia la contraseña del primero y no la subas a git.

| Motor | Scripts en `db/` | Perfil |
|---|---|---|
| TiDB Cloud, MySQL, MariaDB | `mysql-1-usuario.sql`, `mysql-2-tablas.sql` | ninguno |
| PostgreSQL (Supabase, Neon) | `postgres-1-usuario.sql`, `postgres-2-tablas.sql` | `SPRING_PROFILES_ACTIVE=postgres` |

- Si la base **ya tiene las tablas**, ejecuta solo lo que crea el usuario y no ejecutes el script de tablas.
- **TiDB Cloud:** el usuario lleva el prefijo del clúster (`<prefijo>.ms_agenda`), también en `CREATE USER` y `GRANT`.
- **Supabase:** usa la conexión **Session pooler** (puerto 5432, funciona por IPv4), no la *Transaction pooler* (6543). El usuario es `ms_agenda.<ref-del-proyecto>`. No agregues estos esquemas a los expuestos por su Data API.
- Los scripts se probaron en MariaDB 11 y PostgreSQL 17 locales, **no en TiDB ni en Supabase**.
- Cambiar de motor **no copia los datos** existentes.

## 2. Publicar

Las plataformas despliegan desde GitHub: los cambios deben estar en la rama que elijas.

1. En Railway: **New Project → Deploy from GitHub repo** y elige este repo. No lleva Dockerfile; Railpack detecta Maven por `pom.xml`.
2. En **Variables**, captura las de `.env.produccion.example`. `RAILPACK_JDK_VERSION=17` es necesaria: sin ella usa Java 21.
3. En **Settings → Deploy → Custom Start Command**:
   ```
   java $JAVA_OPTS -jar target/ms-agenda-0.0.1-SNAPSHOT.jar
   ```
4. En **Settings → Networking**, genera el dominio público. En **Healthcheck Path** pon `/actuator/health`.

> La compilación en Railway **no se ha probado**. Lo comprobado es que el JAR de `mvn package` funciona con MariaDB y PostgreSQL. La documentación de Railpack consultada no describe sus comandos de compilación; si falla, revisa el log y define el comando de compilación `./mvnw -DskipTests clean package`.

Alternativa en cualquier máquina virtual con Java 17: `./mvnw clean package` y `java -jar target/ms-agenda-0.0.1-SNAPSHOT.jar` con las variables exportadas.

## 3. Comprobar

```bash
curl https://<dominio>/actuator/health      # {"status":"UP"}
curl -i https://<dominio>/api/agenda/1    # 401 sin token
```

Después, con un access token real, prueba un endpoint y su integración con los demás servicios.

## 4. Antes de la presentación

- Un servicio gratuito de Render **se duerme tras 15 minutos** sin tráfico. Abre `/actuator/health` de todos varios minutos antes y comprueba que respondan `UP`.
- Las 750 horas gratuitas al mes de Render se comparten entre los servicios gratuitos de un mismo espacio de trabajo.
- La URL es pública y **todavía no hay control por rol**: cualquier usuario con un token válido puede usar todos los endpoints.
- Las condiciones de los planes cambian: confírmalas en la página de cada proveedor.
