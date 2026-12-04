package cl.inacap.condominioiot

import android.content.res.ColorStateList
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class BarreraActivity : AppCompatActivity() {

    private lateinit var sesion: Sesion
    private lateinit var lblEstado: TextView
    private lateinit var lblPendiente: TextView
    private val handler = Handler(Looper.getMainLooper())

    private val consulta = object : Runnable {
        override fun run() {
            cargarEstado()
            handler.postDelayed(this, 1500)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_barrera)
        Estilo.prepararPantalla(this)
        sesion = Sesion(this)
        lblEstado = findViewById(R.id.lblEstadoBarrera)
        lblPendiente = findViewById(R.id.lblPendiente)

        findViewById<View>(R.id.btnAbrir).setOnClickListener { enviar("abrir") }
        findViewById<View>(R.id.btnCerrar).setOnClickListener { enviar("cerrar") }
    }

    override fun onResume() {
        super.onResume()
        handler.post(consulta)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(consulta)
    }

    private fun cargarEstado() {
        Api.get(this, "barrera.php", emptyMap(),
            { json -> mostrarEstado(json.optString("estado") == "ABIERTA", json.optString("comando")) },
            { mensaje ->
                lblEstado.text = "Sin conexión"
                lblPendiente.text = mensaje
            })
    }

    private fun mostrarEstado(abierta: Boolean, pendiente: String) {
        val color = ContextCompat.getColor(this, if (abierta) R.color.verde else R.color.rojo)
        val fondo = ContextCompat.getColor(this, if (abierta) R.color.verdeClaro else R.color.rojoClaro)
        findViewById<View>(R.id.circuloEstado).backgroundTintList = ColorStateList.valueOf(color)
        findViewById<View>(R.id.circuloExterno).backgroundTintList = ColorStateList.valueOf(fondo)
        lblEstado.text = if (abierta) "Abierta" else "Cerrada"
        lblEstado.setTextColor(color)
        lblPendiente.text = if (pendiente != "NINGUNO") {
            "Enviando orden: ${pendiente.lowercase()}…"
        } else {
            "Se actualiza automáticamente"
        }
    }

    private fun enviar(accion: String) {
        Api.post(this, "barrera.php",
            mapOf("accion" to accion, "id_usuario" to sesion.idUsuario.toString()),
            { json ->
                Toast.makeText(this, json.optString("mensaje"), Toast.LENGTH_SHORT).show()
                cargarEstado()
            },
            { mensaje -> Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show() })
    }
}
