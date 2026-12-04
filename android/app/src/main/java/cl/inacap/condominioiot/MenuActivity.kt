package cl.inacap.condominioiot

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.drawable.Animatable
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MenuActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_menu)
        Estilo.prepararPantalla(this)
        val sesion = Sesion(this)

        findViewById<TextView>(R.id.lblBienvenida).text = sesion.nombre.trim().substringBefore(" ")
        findViewById<TextView>(R.id.lblDepto).text = sesion.departamento
        findViewById<TextView>(R.id.lblRol).text = if (sesion.esAdmin) "Administrador" else "Operador"

        opcion(R.id.opcionAccesos, R.drawable.ic_history, R.color.shu, "Accesos", "Historial en vivo", AccesosActivity::class.java)
        opcion(R.id.opcionBarrera, R.drawable.ilus_torii, R.color.sumi, "Barrera", "Llavero digital", BarreraActivity::class.java)
        opcion(R.id.opcionSensores, R.drawable.ic_nfc, R.color.ambar, "Sensores", "Tarjetas y llaveros", SensoresActivity::class.java)
        opcion(R.id.opcionUsuarios, R.drawable.ic_group, R.color.verde, "Usuarios", "Residentes", UsuariosActivity::class.java)

        findViewById<View>(R.id.filaAdmin).visibility = if (sesion.esAdmin) View.VISIBLE else View.GONE

        findViewById<View>(R.id.btnSalir).setOnClickListener {
            sesion.cerrar()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        (findViewById<ImageView>(R.id.imgSakura).drawable as? Animatable)?.start()
    }

    override fun onPause() {
        super.onPause()
        (findViewById<ImageView>(R.id.imgSakura).drawable as? Animatable)?.stop()
    }

    private fun opcion(id: Int, icono: Int, color: Int, titulo: String, subtitulo: String, destino: Class<*>) {
        val tarjeta = findViewById<View>(id)
        tarjeta.findViewById<View>(R.id.sello).backgroundTintList =
            ColorStateList.valueOf(ContextCompat.getColor(this, color))
        tarjeta.findViewById<ImageView>(R.id.imgSello).setImageResource(icono)
        tarjeta.findViewById<TextView>(R.id.lblTituloMenu).text = titulo
        tarjeta.findViewById<TextView>(R.id.lblSubtituloMenu).text = subtitulo
        tarjeta.setOnClickListener { startActivity(Intent(this, destino)) }
    }
}
