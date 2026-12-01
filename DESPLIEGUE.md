# Despliegue de ms-agenda

Publicado en **Azure App Service** como **JAR sin Dockerfile**, según la distribución de ejemplo del documento del proyecto:
https://eventoitch-agenda-bdbzbecrgbakejcn.belgiumcentral-01.azurewebsites.net

## 1. Base de datos

Cada servicio usa su propia base (MySQL) o esquema (PostgreSQL) con **su propio usuario**. Elige un motor y ejecuta los dos scripts como administrador, en orden. Antes, cambia la contraseña del primero y no la subas a git.

| Motor | Scripts en `db/` | Perfil |
|---|---|---|
| TiDB Cloud, MySQL, MariaDB | `mysql-1-usuario.sql`, `mysql-2-tablas.sql` | ninguno |
| PostgreSQL (Supabase, Neon) | `postgres-1-usuario.sql`, `postgres-2-tablas.sql` | `SPRING_PROFILES_ACTIVE=postgres` |

- Si la base **ya tiene las tablas**, ejecuta solo lo que crea el usuario y no ejecutes el script de tablas.
- **TiDB Cloud:** el usuario lleva el prefijo del clúster (`<prefijo>.ms_agenda`), también en `CREATE USER` y `GRANT`.
- **Supabase:** usa la conexión **Session pooler** (puerto 5432, funciona por IPv4), no la *Transaction pooler* (6543). El usuario es `ms_agenda.<ref-del-proyecto>`. No agregues estos esquemas a los expuestos por su Data API.
- Los scripts se probaron en MariaDB 11 y PostgreSQL 17 locales. **Producción usa TiDB Cloud** sobre tablas que ya existían: se creó el usuario `<prefijo>.ms_agenda` y se aplicaron solo los cambios de esquema faltantes; el script completo de tablas no se ha ejecutado desde cero en TiDB. En Supabase no se ha probado.
- Cambiar de motor **no copia los datos** existentes.

## 2. Publicar en Azure

Se usó una suscripción **Azure for Students** (crédito para estudiantes, sin tarjeta).

### Crear la aplicación (una sola vez)

En el portal: **App Services → Create → Web App**.

| Campo | Valor |
|---|---|
| Publish | **Code** |
| Runtime stack | **Java 17**, servidor **Java SE** |
| Sistema | Linux |
| Plan | **Free F1** |
| Región | Una permitida por tu suscripción y con cuota F1 |

Las cuentas de estudiante limitan las regiones (política *Allowed resource deployment regions*) y puede que alguna tenga cuota F1 en `0`. Para ver las regiones permitidas:

```bash
az policy assignment list --query "[].parameters.listOfAllowedLocations.value"
```

En nuestro caso, North Central US tenía cuota F1 en `0` y la aplicación quedó en Belgium Central.

### Variables

En **Settings → Environment variables → App settings**, captura las de `.env.produccion.example`. Revisa que los nombres estén escritos exactamente igual: una variable mal escrita se ignora y se usa el valor por defecto. `WEBSITES_CONTAINER_START_TIME_LIMIT=1800` da más tiempo para arrancar. No hace falta comando de inicio.

### Subir una versión

Un merge a `main` **no** actualiza Azure. Requiere JDK 17 y Azure CLI:

```bash
git switch main && git pull
./mvnw -B clean package          # debe terminar en BUILD SUCCESS
az login --use-device-code
az webapp deploy --resource-group <grupo> --name <app> \
  --src-path target/ms-agenda-0.0.1-SNAPSHOT.jar --type jar
```

Comprueba que el JAR sea el recién compilado. Para ver el arranque:

```bash
az webapp log config -g <grupo> -n <app> --docker-container-logging filesystem
az webapp log tail -g <grupo> -n <app>
```

Alternativa en cualquier máquina virtual con Java 17: `java -jar target/ms-agenda-0.0.1-SNAPSHOT.jar` con las variables exportadas.

## 3. Comprobar

```bash
curl https://<dominio>/actuator/health      # {"status":"UP"}
curl -i https://<dominio>/api/agenda/1    # 401 sin token
```

Después prueba las consultas con la colección de [`postman/`](postman/) (ver el README) y la integración con los demás servicios.

## 4. Antes de la presentación

- El plan F1 no mantiene la app siempre activa y tiene **60 minutos de CPU al día**; si se agotan, la app se detiene hasta que se renueva la cuota. Evita reinicios innecesarios.
- Abre `/actuator/health` varios minutos antes y comprueba que responda `UP`.
- Configura `ESPACIOS_URL` con la URL real de Espacios.
- La URL es pública y **todavía no hay control por rol**: cualquier usuario con un token válido puede usar todos los endpoints.
- Las condiciones de los planes cambian: confírmalas en la página del proveedor.
