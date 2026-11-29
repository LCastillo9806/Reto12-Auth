<p align="center"><img src="docs/logo.png" width="110" alt="Logo" style="border:0"></p>

# Reto 12: Delegando la Autenticación

App Android (Kotlin + Jetpack Compose) que delega la autenticación en **GitHub** por medio de **Firebase Authentication**.

📖 **[Manual de uso y desarrollo con pantallazos](MANUAL.md)** · también publicado en **https://reto12-auth-lcastillo.web.app** (Firebase Hosting)

## Cómo funciona

- La app **no pide ni almacena contraseñas**.
- Al tocar **«Ingresar con GitHub»** se abre una pestaña del navegador (Custom Tab) en github.com, y es GitHub quien solicita las credenciales.
- Al volver a la app se muestra un mensaje de **autenticación exitosa** (con el nombre del usuario) o de **autenticación fallida** (con el motivo: cancelación, error de red, etc.).
- Con la sesión iniciada se ven el nombre, el correo y el UID de Firebase, y hay un botón para **cerrar sesión**.

La app tiene un logo propio (escudo con cerradura e insignia de verificación) hecho con Vector Drawables e ícono adaptativo.

Toda la lógica está en `app/src/main/java/co/edu/unal/reto12auth/MainActivity.kt` y usa `OAuthProvider.newBuilder("github.com")` junto con `FirebaseAuth.startActivityForSignInWithProvider`.

## Configuración

1. Crear un proyecto en [Firebase](https://console.firebase.google.com) y registrar una app Android con el paquete `co.edu.unal.reto12auth`.
2. Registrar el **SHA-1** y el **SHA-256** del certificado de firma (`./gradlew signingReport`). Sin ellos Firebase responde *"There was an error while trying to get your package certificate hash"*. Luego descargar `google-services.json` y ponerlo en `app/`.
3. En **Authentication → Sign-in method**, activar **GitHub** y copiar la *callback URL* (`https://<proyecto>.firebaseapp.com/__/auth/handler`).
4. En GitHub, en **Settings → Developer settings → OAuth Apps**, crear una OAuth App con esa callback URL y pegar en Firebase el *Client ID* y el *Client Secret*.

## Ejecutar

Abrir el proyecto en Android Studio y ejecutarlo en un emulador o dispositivo con acceso a Internet.

## Autoría

Desarrollado por **Luis Alberto Castillo Sanabria** ([@LCastillo9806](https://github.com/LCastillo9806)) para el curso *Desarrollo de Aplicaciones para Dispositivos Móviles* de la **Universidad Nacional de Colombia**.
