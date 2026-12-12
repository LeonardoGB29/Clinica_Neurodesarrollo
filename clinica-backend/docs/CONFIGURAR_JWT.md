# Manual: configurar el JWT (clave secreta de la API)

## 1. Qué es y por qué importa

Al iniciar sesión la API entrega un **token JWT** firmado. En cada petición posterior (`Authorization: Bearer <token>`) la
API solo comprueba dos cosas: que la **firma** sea válida y que el **usuario** del token (`sub`) exista y esté activo.

La firma se calcula con una **clave secreta** que solo debe conocer el servidor. **Quien conozca esa clave puede fabricar un
token de cualquier usuario (incluida la coordinación) sin saber su contraseña.** Por eso:

- La clave **no tiene valor por defecto**: si falta `APP_JWT_SECRET`, la API **no arranca**.
- Las claves escritas en el repositorio (la de `docker-compose.yml`, la de `.env.example` y la que antes traía
  `application.yml`) son públicas: la API **se niega a arrancar** con ellas, salvo que se defina
  `APP_JWT_PERMITIR_SECRETO_DE_DESARROLLO=true`, que solo usan los perfiles de desarrollo de `docker-compose.yml`.
  **Nunca** defina esa variable en producción.

## 2. Variables

| Variable | Obligatoria | Por defecto | Qué hace |
| --- | --- | --- | --- |
| `APP_JWT_SECRET` | **Sí** | — | Clave de firma. Mínimo **32 bytes**. Si falta, es más corta o es una clave pública del repositorio, la API no arranca. |
| `APP_JWT_PERMITIR_SECRETO_DE_DESARROLLO` | No | `false` | Solo desarrollo: acepta las claves públicas del repositorio. **Nunca en producción.** |
| `APP_JWT_EXPIRATION_MINUTES` | No | `480` (8 horas) | Cuánto dura cada token. Pasado ese tiempo la API responde 401 y hay que iniciar sesión de nuevo. No hay renovación automática. |

Detalles que conviene saber:

- El largo se mide en **bytes UTF-8**, no en caracteres (una `ñ` ocupa 2). Con texto hexadecimal o ASCII, 1 carácter = 1 byte.
- La clave se usa **tal cual está escrita** (no se decodifica de base64).
- El algoritmo de firma lo decide el largo: 32–47 bytes → HS256, 48–63 → HS384, **64 o más → HS512** (el más fuerte).
  Se recomienda 64 caracteres o más.

## 3. Generar una clave nueva

Debe ser **aleatoria**, no una frase ni algo que se pueda adivinar. Genere una distinta para cada ambiente (pruebas, producción).

**Windows (PowerShell):**

```powershell
$b = New-Object byte[] 32
[Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b)
-join ($b | ForEach-Object { $_.ToString('x2') })
```

**Linux, macOS o Git Bash:**

```bash
openssl rand -hex 32
```

Ambos dan **64 caracteres hexadecimales** (256 bits de aleatoriedad, firma HS512). Solo letras `a-f` y números: no hay
caracteres que causen problemas en el `.env`.

## 4. Configurarla

### Opción A: archivo `.env` (servidor con la API como proceso normal)

En `clinica-backend/.env` (el archivo está ignorado por git; no lo suba ni lo envíe por correo o chat):

```properties
APP_JWT_SECRET=pegue_aqui_los_64_caracteres_generados
APP_JWT_EXPIRATION_MINUTES=480
```

Reglas del formato: una variable por línea, **sin comillas**, sin espacios alrededor del `=` y sin comentarios al final de
la línea. **El `.env` se busca en la carpeta desde la que se inicia la API**: si la inicia un servicio o una tarea
programada, configure que la carpeta de trabajo sea `clinica-backend/` (o use la opción B).

### Opción B: variable de entorno del sistema o del contenedor

Útil con servicios del sistema o Docker; **tiene prioridad sobre el `.env`**.

```bash
# Linux (servicio systemd: línea Environment= o EnvironmentFile=)
export APP_JWT_SECRET=pegue_aqui_los_64_caracteres_generados
```

```yaml
# docker-compose: lea el valor de un .env propio del servidor, no lo escriba en el compose
environment:
  APP_JWT_SECRET: ${APP_JWT_SECRET}
```

Después de configurarla, **reinicie la API** (el valor se lee solo al arrancar). Todas las sesiones abiertas se cierran.

## 5. Comprobar que quedó bien

**a) La API arrancó.** El arranque falla si falta la clave (`Falta APP_JWT_SECRET`), si tiene menos de 32 bytes
(`debe tener al menos 32 bytes`) o si es una clave pública del repositorio (`es una clave pública del repositorio`).

**b) El login funciona** y devuelve un `token` (`POST /api/v1/auth/login`).

**c) La API NO acepta la clave de desarrollo.** Esta prueba fabrica un token con la clave pública de desarrollo y se lo
presenta a la API; si responde `200`, **sigue usando la clave de desarrollo y cualquiera puede entrar**. Debe responder
`401`. Reemplace `USUARIO` por una cuenta real (que exista y esté activa) y `HOST:8080` por la dirección de la API.

*Git Bash / Linux:*

```bash
SECRETO_DE_DESARROLLO='clinica-san-juan-de-dios-neurodesarrollo-jwt-secreto-desarrollo-2026'
b64url() { openssl base64 -A | tr '+/' '-_' | tr -d '='; }
H=$(printf '{"alg":"HS256","typ":"JWT"}' | b64url)
P=$(printf '{"sub":"USUARIO","exp":%s}' $(( $(date +%s) + 300 )) | b64url)
S=$(printf '%s.%s' "$H" "$P" | openssl dgst -binary -sha256 -hmac "$SECRETO_DE_DESARROLLO" | b64url)
curl -s -o /dev/null -w '%{http_code}\n' -H "Authorization: Bearer $H.$P.$S" http://HOST:8080/api/v1/agenda
```

*PowerShell:*

```powershell
$secreto = 'clinica-san-juan-de-dios-neurodesarrollo-jwt-secreto-desarrollo-2026'
function B64Url([byte[]]$x) { [Convert]::ToBase64String($x).TrimEnd('=').Replace('+','-').Replace('/','_') }
$h = B64Url ([Text.Encoding]::UTF8.GetBytes('{"alg":"HS256","typ":"JWT"}'))
$exp = [DateTimeOffset]::UtcNow.AddMinutes(5).ToUnixTimeSeconds()
$p = B64Url ([Text.Encoding]::UTF8.GetBytes('{"sub":"USUARIO","exp":' + $exp + '}'))
$hmac = New-Object Security.Cryptography.HMACSHA256 (,[Text.Encoding]::UTF8.GetBytes($secreto))
$s = B64Url ($hmac.ComputeHash([Text.Encoding]::UTF8.GetBytes("$h.$p")))
curl.exe -s -o NUL -w "%{http_code}`n" -H "Authorization: Bearer $h.$p.$s" http://HOST:8080/api/v1/agenda
```

Para descartar que el `401` se deba a que la cuenta no existe, repita la petición con un token real obtenido del login:
debe dar `200`.

> No pegue tokens reales en páginas web de "decodificadores JWT". Un token válido es una llave de acceso hasta que vence.

## 6. Rotar o revocar

- **Cambiar la clave** (pasos 3 y 4) cierra la sesión de **todos** los usuarios a la vez: tendrán que ingresar de nuevo.
  No hay período de transición con dos claves. Hágalo fuera del horario de atención.
- **Cuándo cambiarla:** si se sospecha que se filtró (se subió a git, se envió por chat, se la llevó alguien que ya no
  trabaja ahí) y como rutina, por ejemplo una vez al año.
- **Un solo usuario:** no hay lista de tokens revocados. Si la cuenta se desactiva o se elimina en la clínica, la API le
  niega el acceso en la siguiente petición (el usuario se vuelve a consultar en cada petición; en modo clínica el resultado se
  reutiliza hasta 30 segundos).
  Para cortar a alguien de inmediato sin tocar a los demás, desactive su cuenta en la clínica.
- **Reducir el riesgo de un token robado:** baje `APP_JWT_EXPIRATION_MINUTES` (por ejemplo 240). Cuanto menor, más veces
  tendrán que iniciar sesión.

## 7. Problemas frecuentes

| Síntoma | Causa probable |
| --- | --- |
| La API no arranca: `Falta APP_JWT_SECRET` | No se definió la clave, o el `.env` no está en la carpeta desde la que se inicia la API. |
| La API no arranca: `debe tener al menos 32 bytes` | La clave es corta o tiene un espacio o un `#` que la cortó. Se usa `APP_JWT_SECRET=` sin comillas ni comentarios. |
| La API no arranca: `es una clave pública del repositorio` | Se copió el valor de ejemplo de `.env.example` o de `docker-compose.yml`. Genere una propia (paso 3). |
| Todos reciben `401` después de reiniciar | La clave cambió respecto a la anterior (normal: deben iniciar sesión otra vez), o hay dos instancias de la API con claves distintas detrás del mismo servidor. Todas las instancias deben usar la **misma** clave. |
| La clave del `.env` "no se aplica" | La API se inició desde otra carpeta (el `.env` se busca en la carpeta de trabajo) o hay una variable de entorno `APP_JWT_SECRET` que tiene prioridad. |
| Después de 8 horas piden iniciar sesión | Es la vigencia (`APP_JWT_EXPIRATION_MINUTES`); no hay renovación automática. |

## 8. Lista corta

- [ ] Clave nueva y aleatoria, de 64 caracteres, distinta en cada ambiente.
- [ ] Guardada solo en el `.env` del servidor o en variables de entorno; nunca en git, chat ni correo.
- [ ] La API reiniciada y el login funcionando.
- [ ] Comprobación 5c hecha: la clave de desarrollo da `401`.
- [ ] Vigencia revisada (`APP_JWT_EXPIRATION_MINUTES`).
