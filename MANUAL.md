<p align="center"><img src="docs/logo.png" width="120" alt="Logo de la app" style="border:0"></p>

# Manual – Reto 12: Delegando la Autenticación

**App:** Login con GitHub · **Autor:** Luis Alberto Castillo Sanabria · **Plataforma:** Android (Kotlin + Jetpack Compose) · **Proveedor:** GitHub mediante Firebase Authentication

Este documento tiene dos partes:

1. [Manual de uso](#parte-1--manual-de-uso): cómo se usa cada función de la aplicación.
2. [Cómo se desarrolló](#parte-2--cómo-se-desarrolló): pasos, decisiones técnicas y código principal.

Todos los pantallazos se tomaron en un **teléfono Samsung físico** con Android.

---

## Parte 1 – Manual de uso

### 1.1 Abrir la app y pantalla inicial

La app se abre desde su ícono: un **escudo con cerradura** y una insignia de verificación. Al abrirla, Android muestra el logo en la pantalla de carga y luego aparece la pantalla de inicio. Allí, debajo del logo, se explica que **la app no guarda contraseñas** y que el usuario será redirigido a GitHub, que es quien pide y verifica las credenciales.

| Pantalla de carga | Pantalla inicial |
|---|---|
| <img src="docs/00_splash.png" width="270"> | <img src="docs/01_inicio.png" width="270"> |

### 1.2 Iniciar sesión: redirección a GitHub

1. Toca **Ingresar con GitHub**.
2. La app muestra *«Esperando respuesta de GitHub…»* y abre una pestaña del navegador en **github.com**.
3. GitHub muestra su propio formulario, *«Sign in to GitHub to continue to Reto12 Auth»*. Allí escribes tu usuario y contraseña. Ese formulario es de GitHub, no de la app.

| La app espera | GitHub pide las credenciales |
|---|---|
| <img src="docs/02_esperando.png" width="270"> | <img src="docs/03_login_github.png" width="270"> |

### 1.3 Verificación de dispositivo y autorización (las hace GitHub)

- **Verificación de dispositivo:** la primera vez que inicias sesión desde un navegador nuevo, GitHub muestra un número de dos dígitos (aquí, **66**) y manda una notificación a la app **GitHub Mobile**. Ahí tocas el mismo número para aprobar. Si no tienes GitHub Mobile, puedes pedir un código por correo.
- **Autorización:** la primera vez GitHub también pregunta si autorizas a *Reto12 Auth* a leer tu perfil y tu correo (solo lectura). Al tocar **Authorize**, GitHub redirige a Firebase (`reto12-auth-lcastillo.firebaseapp.com`) y Firebase devuelve el resultado a la app.

Las dos pantallas las controla GitHub. La app no participa en ninguna verificación de credenciales.

| Verificación de dispositivo | Autorizar la app |
|---|---|
| <img src="docs/04_verificacion_dispositivo.png" width="270"> | <img src="docs/05_autorizar_app.png" width="270"> |

En los siguientes inicios de sesión estas dos pantallas ya no aparecen y el login es casi inmediato.

### 1.4 Autenticación exitosa

Al volver a la app aparece el mensaje **«✅ Autenticación exitosa»** con el nombre del usuario que entregó GitHub. Al tocar **Aceptar** se ve la tarjeta de **Sesión iniciada**, con el nombre, el correo, el proveedor y el UID que Firebase le asignó al usuario.

| Mensaje de éxito | Sesión iniciada |
|---|---|
| <img src="docs/06_exito.png" width="270"> | <img src="docs/07_sesion_iniciada.png" width="270"> |

*(En el pantallazo se ocultó el correo.)*

La sesión se conserva aunque cierres la app: Firebase guarda un **token** de sesión, nunca una contraseña.

### 1.5 Cerrar sesión

Toca **Cerrar sesión**. La app muestra *«Sesión cerrada»* y vuelve a la pantalla inicial con el botón **Ingresar con GitHub**.

<img src="docs/10_sesion_cerrada.png" width="270">

### 1.6 Autenticación fallida

Si algo sale mal, la app muestra **«❌ Autenticación fallida»** con el motivo. Dos casos reales que ocurrieron durante las pruebas:

| Cancelación | Error de configuración |
|---|---|
| <img src="docs/09_cancelado.png" width="270"> | <img src="docs/08_error_certificado.png" width="270"> |

- **«The web operation was canceled by the user»:** el usuario cerró el navegador o volvió a la app sin terminar el login en GitHub.
- **«There was an error while trying to get your package certificate hash»:** apareció en la primera prueba, porque aún no se había registrado en Firebase la huella SHA-1 del certificado de la app (ver [paso 2.5](#25-paso-4--registrar-la-huella-sha-1--sha-256)).

Otros errores posibles, como no tener Internet, se muestran en el mismo diálogo con el mensaje de Firebase.

---

## Parte 2 – Cómo se desarrolló

### 2.1 Requisitos del reto

| Requisito | Cómo se cumple |
|---|---|
| Delegar la autenticación en un proveedor (red social u otro servicio) | Se usa **GitHub** como proveedor, integrado mediante **Firebase Authentication**. |
| La app no debe almacenar contraseñas | La app no tiene campos de usuario ni de contraseña. En Firebase, el usuario queda registrado solo con el proveedor `github.com` y **sin hash de contraseña** (se verificó exportando los usuarios con `firebase auth:export`). |
| Redireccionar al servicio del tercero, que pide las credenciales | `startActivityForSignInWithProvider` abre el navegador en `github.com/login/oauth/authorize`, donde GitHub pide las credenciales. |
| Mostrar un mensaje de autenticación exitosa o fallida | Un `AlertDialog` muestra «✅ Autenticación exitosa» o «❌ Autenticación fallida» con el motivo. |

### 2.2 Flujo OAuth

```
App ──(1) toca "Ingresar con GitHub"──▶ Firebase Auth SDK
Firebase SDK ──(2) abre navegador──▶ github.com/login/oauth/authorize
Usuario ──(3) credenciales + verificación──▶ GitHub
GitHub ──(4) código de autorización──▶ reto12-auth-lcastillo.firebaseapp.com/__/auth/handler
Firebase ──(5) intercambia el código por un token (con el Client Secret, en el servidor)
Firebase ──(6) devuelve el resultado──▶ App (AuthResult / excepción)
App ──(7) muestra mensaje de éxito o fallo
```

El **Client Secret** de GitHub vive solo en Firebase (en el servidor). La app nunca lo conoce.

### 2.3 Paso 1 – Crear el proyecto Android

Proyecto nuevo en Android Studio con Kotlin y Jetpack Compose, paquete `co.edu.unal.reto12auth`, `minSdk 24`. Se agregó el permiso de Internet en el `AndroidManifest.xml`:

```xml
<uses-permission android:name="android.permission.INTERNET" />
```

### 2.4 Paso 2 y 3 – Firebase y la OAuth App de GitHub

1. **Firebase:** se creó el proyecto `reto12-auth-lcastillo` y se registró la app Android `co.edu.unal.reto12auth`. Se descargó `google-services.json` en `app/`. Ese archivo está en `.gitignore` y no se sube al repositorio.
2. **Authentication:** en *Authentication → Comenzar* se inicializó el servicio y en *Sign-in method* se habilitó **GitHub**.
3. **GitHub:** en *Settings → Developer settings → OAuth Apps → New OAuth App* se creó la app **Reto12 Auth** con:
   - Homepage URL: `https://reto12-auth-lcastillo.firebaseapp.com`
   - Authorization callback URL: `https://reto12-auth-lcastillo.firebaseapp.com/__/auth/handler`
4. El **Client ID** y el **Client Secret** de GitHub se pegaron en la configuración del proveedor GitHub en Firebase.

### 2.5 Paso 4 – Registrar la huella SHA-1 / SHA-256

Firebase verifica que la app que inicia el login sea la registrada, comparando la huella del certificado con que se firmó el APK. Las huellas se obtienen con:

```
./gradlew signingReport
```

Los valores `SHA1` y `SHA-256` de la variante `debug` se agregaron en *Configuración del proyecto → Tus apps → Agregar huella digital*. Después se volvió a descargar `google-services.json`. Sin este paso aparece el error de la sección [1.6](#16-autenticación-fallida).

### 2.6 Paso 5 – Dependencias (Gradle)

En `gradle/libs.versions.toml`:

```toml
firebaseBom = "34.4.0"
googleServices = "4.5.0"

firebase-bom  = { group = "com.google.firebase", name = "firebase-bom", version.ref = "firebaseBom" }
firebase-auth = { group = "com.google.firebase", name = "firebase-auth" }

google-services = { id = "com.google.gms.google-services", version.ref = "googleServices" }
```

En `app/build.gradle.kts`:

```kotlin
plugins {
    alias(libs.plugins.google.services)
}

dependencies {
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
}
```

### 2.7 Paso 6 – Código (`MainActivity.kt`)

Toda la lógica está en una sola actividad.

**Iniciar el login delegado.** Se crea un `OAuthProvider` para `github.com` con los permisos de solo lectura y se le pide a Firebase que abra el flujo en el navegador:

```kotlin
private fun iniciarSesionConGitHub() {
    val proveedor = OAuthProvider.newBuilder("github.com")
        .setScopes(listOf("read:user", "user:email"))
        .build()
    cargando = true
    manejarResultado(auth.startActivityForSignInWithProvider(this, proveedor))
}
```

**Mostrar el resultado.** Si la tarea termina bien, se muestra el mensaje de éxito con el nombre del usuario. Si falla, se muestra el mensaje de fallo con el motivo:

```kotlin
tarea
    .addOnSuccessListener { resultado ->
        usuario = resultado.user
        mensaje = Mensaje(true, "✅ Autenticación exitosa",
            "Bienvenido, $nombre. GitHub confirmó tu identidad.")
    }
    .addOnFailureListener { e ->
        mensaje = Mensaje(false, "❌ Autenticación fallida",
            "No fue posible iniciar sesión con GitHub.\n\n${e.localizedMessage}")
    }
```

**Resultado pendiente.** Si Android destruye la actividad mientras el usuario está en el navegador, el resultado se recupera al volver:

```kotlin
auth.pendingAuthResult?.let { manejarResultado(it) }
```

**Sesión y cierre de sesión.** Al abrir la app se lee `auth.currentUser` para saber si ya hay una sesión. `auth.signOut()` la cierra.

**Interfaz.** Es un `Composable` con tres estados: *cargando* (spinner), *sin sesión* (explicación y botón «Ingresar con GitHub») y *con sesión* (tarjeta con los datos y botón «Cerrar sesión»). Los mensajes se muestran en un `AlertDialog`.

### 2.8 Paso 7 – Logo e ícono de la app

Para que la app se vea más profesional se diseñó un logo propio, dibujado como **vector** (Vector Drawable), así que se ve nítido en cualquier resolución:

- **Escudo con cerradura** en blanco: representa la seguridad y la autenticación.
- **Insignia amarilla con check**: representa la autenticación exitosa.
- **Fondo con degradado azul petróleo**, que combina con los colores de la app.

No se usó el logo de GitHub porque es una marca registrada. La app deja claro el proveedor en el texto del botón.

| Archivo | Uso |
|---|---|
| `res/drawable/ic_launcher_background.xml` | Fondo del ícono adaptativo (degradado). |
| `res/drawable/ic_launcher_foreground.xml` | Frente del ícono adaptativo (escudo e insignia), dentro de la zona segura de 66 dp para que ninguna máscara del launcher lo recorte. |
| `res/drawable/ic_launcher_monochrome.xml` | Versión de un solo color para los **íconos temáticos** de Android 13+. |
| `res/mipmap-anydpi-v26/ic_launcher*.xml` | Ícono adaptativo (Android 8+), que une fondo, frente y monocromo. |
| `res/mipmap-anydpi/ic_launcher*.xml` | Ícono para Android 7 (cuadrado redondeado y versión circular). |
| `res/drawable/logo_app.xml` | Logo que se muestra dentro de la app. |

El logo se muestra en la parte superior de la pantalla con un `Image` de Compose:

```kotlin
Image(
    painter = painterResource(R.drawable.logo_app),
    contentDescription = "Logo de la aplicación",
    modifier = Modifier.size(96.dp)
)
```

Al ser vectores, se eliminaron los íconos `.webp` por densidad (`mipmap-hdpi`, `mipmap-xhdpi`, etc.) que traía la plantilla de Android Studio.

### 2.9 Paso 8 – Compilar y probar

1. Compilar con `./gradlew assembleDebug` e instalar en el teléfono.
2. Probar el login completo: redirección, credenciales en GitHub, verificación de dispositivo, autorización y mensaje de éxito.
3. Probar los casos de fallo: sin la huella SHA-1 registrada (error de certificado) y cerrando el navegador sin terminar (cancelación).
4. Comprobar en Firebase que el usuario quedó registrado solo con el proveedor `github.com` y sin contraseña.

### 2.10 Tecnologías

- Kotlin y Jetpack Compose (Material 3)
- Vector Drawables e íconos adaptativos para el logo
- Firebase Authentication (BoM 34.4.0) con proveedor OAuth genérico `github.com`
- GitHub OAuth Apps
- Android Gradle Plugin 9.3 y plugin `com.google.gms.google-services` 4.5.0
