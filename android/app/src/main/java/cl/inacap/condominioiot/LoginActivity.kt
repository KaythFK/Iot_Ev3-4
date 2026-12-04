package cl.inacap.condominioiot

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.airbnb.lottie.LottieAnimationView

class LoginActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sesion = Sesion(this)
        if (sesion.activa) {
            irAlMenu()
            return
        }
        setContentView(R.layout.activity_login)
        Estilo.prepararPantalla(this)

        val email = findViewById<EditText>(R.id.txtEmail)
        val password = findViewById<EditText>(R.id.txtPassword)
        val btn = findViewById<Button>(R.id.btnIngresar)

        btn.setOnClickListener {
            btn.isEnabled = false
            btn.text = "Ingresando…"
            Api.post(this, "login.php",
                mapOf("email" to email.text.toString().trim(), "password" to password.text.toString()),
                { json ->
                    val usuario = json.getJSONObject("usuario")
                    sesion.guardar(usuario)
                    mostrarEntrando(usuario.optString("nombre"))
                },
                { mensaje ->
                    btn.isEnabled = true
                    btn.text = "Ingresar"
                    Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show()
                })
        }
    }

    /** Spinner sakura con saludo; luego pasa al menú. */
    private fun mostrarEntrando(nombre: String) {
        val capa = findViewById<View>(R.id.capaEntrando)
        findViewById<TextView>(R.id.txtSaludo).text = "Hola, $nombre"
        capa.alpha = 0f
        capa.visibility = View.VISIBLE
        capa.animate().alpha(1f).setDuration(250).start()
        findViewById<LottieAnimationView>(R.id.animEntrando).playAnimation()
        capa.postDelayed({ if (!isFinishing) irAlMenu() }, 1800)
    }

    private fun irAlMenu() {
        startActivity(Intent(this, MenuActivity::class.java))
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }
}
