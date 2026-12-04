package cl.inacap.condominioiot

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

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
            Api.post(this, "login.php",
                mapOf("email" to email.text.toString().trim(), "password" to password.text.toString()),
                { json ->
                    sesion.guardar(json.getJSONObject("usuario"))
                    irAlMenu()
                },
                { mensaje ->
                    btn.isEnabled = true
                    Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show()
                })
        }
    }

    private fun irAlMenu() {
        startActivity(Intent(this, MenuActivity::class.java))
        finish()
    }
}
