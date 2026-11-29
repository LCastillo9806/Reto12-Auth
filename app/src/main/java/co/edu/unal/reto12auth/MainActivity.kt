package co.edu.unal.reto12auth

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import co.edu.unal.reto12auth.ui.theme.Reto12AuthTheme
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.OAuthProvider
import com.google.android.gms.tasks.Task

/**
 * Reto 12: Delegando la autenticación.
 *
 * La app NO pide ni guarda contraseñas: al tocar "Ingresar con GitHub" Firebase
 * Authentication abre una pestaña del navegador (Custom Tab) en github.com, donde
 * GitHub solicita las credenciales. Al volver, Firebase entrega el resultado y la
 * app muestra un mensaje de autenticación exitosa o fallida.
 */
class MainActivity : ComponentActivity() {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    // Estado observable por Compose
    private var usuario by mutableStateOf<FirebaseUser?>(null)
    private var cargando by mutableStateOf(false)
    private var mensaje by mutableStateOf<Mensaje?>(null)

    data class Mensaje(val exito: Boolean, val titulo: String, val detalle: String)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        usuario = auth.currentUser

        // Si Android destruyó la actividad mientras el usuario estaba en el
        // navegador, el resultado queda "pendiente" y se recupera aquí.
        auth.pendingAuthResult?.let { manejarResultado(it) }

        setContent {
            Reto12AuthTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { padding ->
                    Pantalla(
                        modifier = Modifier.padding(padding),
                        usuario = usuario,
                        cargando = cargando,
                        onLogin = ::iniciarSesionConGitHub,
                        onLogout = ::cerrarSesion
                    )
                    mensaje?.let { m ->
                        AlertDialog(
                            onDismissRequest = { mensaje = null },
                            confirmButton = {
                                TextButton(onClick = { mensaje = null }) { Text("Aceptar") }
                            },
                            title = { Text(m.titulo) },
                            text = { Text(m.detalle) }
                        )
                    }
                }
            }
        }
    }

    /** Redirige al servicio de GitHub (vía Firebase) para que pida las credenciales. */
    private fun iniciarSesionConGitHub() {
        val proveedor = OAuthProvider.newBuilder("github.com")
            .setScopes(listOf("read:user", "user:email"))
            .build()
        cargando = true
        manejarResultado(auth.startActivityForSignInWithProvider(this, proveedor))
    }

    private fun manejarResultado(tarea: Task<AuthResult>) {
        cargando = true
        tarea
            .addOnSuccessListener { resultado ->
                usuario = resultado.user
                val perfil = resultado.additionalUserInfo?.profile
                val login = perfil?.get("login") as? String
                val nombre = resultado.user?.displayName ?: login ?: "usuario"
                mensaje = Mensaje(
                    exito = true,
                    titulo = "✅ Autenticación exitosa",
                    detalle = "Bienvenido, $nombre. GitHub confirmó tu identidad."
                )
            }
            .addOnFailureListener { e ->
                usuario = auth.currentUser
                val detalle = when (e) {
                    is FirebaseAuthUserCollisionException ->
                        "Ya existe una cuenta con ese correo usando otro proveedor."
                    else -> e.localizedMessage ?: "Error desconocido."
                }
                mensaje = Mensaje(
                    exito = false,
                    titulo = "❌ Autenticación fallida",
                    detalle = "No fue posible iniciar sesión con GitHub.\n\n$detalle"
                )
            }
            .addOnCompleteListener { cargando = false }
    }

    private fun cerrarSesion() {
        auth.signOut()
        usuario = null
        mensaje = Mensaje(true, "Sesión cerrada", "Cerraste la sesión correctamente.")
    }
}

@Composable
fun Pantalla(
    modifier: Modifier = Modifier,
    usuario: FirebaseUser?,
    cargando: Boolean,
    onLogin: () -> Unit,
    onLogout: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(R.drawable.logo_app),
            contentDescription = "Logo de la aplicación",
            modifier = Modifier.size(96.dp)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            "Reto 12",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            "Delegando la autenticación",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(32.dp))

        when {
            cargando -> {
                CircularProgressIndicator(Modifier.size(48.dp))
                Spacer(Modifier.height(12.dp))
                Text("Esperando respuesta de GitHub…")
            }

            usuario == null -> {
                Text(
                    "Esta app no guarda contraseñas. Al ingresar serás redirigido a GitHub, " +
                        "que es quien solicita y verifica tus credenciales.",
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(24.dp))
                Button(onClick = onLogin, modifier = Modifier.fillMaxWidth()) {
                    Text("Ingresar con GitHub")
                }
            }

            else -> {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp)) {
                        Text("Sesión iniciada", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text("Nombre: ${usuario.displayName ?: "(sin nombre público)"}")
                        Text("Correo: ${usuario.email ?: "(no compartido)"}")
                        Text("Proveedor: GitHub")
                        Text("UID Firebase: ${usuario.uid}", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(Modifier.height(24.dp))
                OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) {
                    Text("Cerrar sesión")
                }
            }
        }
    }
}
