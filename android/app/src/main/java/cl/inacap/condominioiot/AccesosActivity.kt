package cl.inacap.condominioiot

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.ImageView
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject

class AccesosActivity : AppCompatActivity() {

    private lateinit var sesion: Sesion
    private lateinit var adapter: EventoAdapter
    private lateinit var panelIntento: View
    private lateinit var lblIntento: TextView
    private lateinit var lblUltimo: TextView
    private lateinit var lblUltimoDetalle: TextView
    private lateinit var lblUltimoEstado: TextView

    private val handler = Handler(Looper.getMainLooper())
    private var ultimoId = 0
    private var primeraCarga = true
    private var cargando = false
    private var intentoPendiente: JSONObject? = null

    private val consulta = object : Runnable {
        override fun run() {
            cargarEventos()
            handler.postDelayed(this, 2000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_accesos)
        Estilo.prepararPantalla(this)
        sesion = Sesion(this)

        panelIntento = findViewById(R.id.panelIntento)
        lblIntento = findViewById(R.id.lblIntento)
        lblUltimo = findViewById(R.id.lblUltimo)
        lblUltimoDetalle = findViewById(R.id.lblUltimoDetalle)
        lblUltimoEstado = findViewById(R.id.lblUltimoEstado)
        adapter = EventoAdapter(this, mutableListOf())
        findViewById<ListView>(R.id.lstEventos).adapter = adapter

        findViewById<View>(R.id.btnPermitir).setOnClickListener { responderIntento("permitir") }
        findViewById<View>(R.id.btnDenegar).setOnClickListener { responderIntento("denegar") }
    }

    override fun onResume() {
        super.onResume()
        handler.post(consulta)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(consulta)
    }

    private fun cargarEventos() {
        if (cargando) return
        cargando = true
        Api.get(this, "eventos.php",
            mapOf("id_usuario" to sesion.idUsuario.toString(), "desde_id" to ultimoId.toString()),
            { json ->
                cargando = false
                val nuevos = json.getJSONArray("eventos")
                if (nuevos.length() == 0) {
                    if (primeraCarga) lblUltimo.text = "Sin accesos registrados"
                    primeraCarga = false
                    return@get
                }
                val lista = (0 until nuevos.length()).map { nuevos.getJSONObject(it) }
                adapter.eventos.addAll(0, lista)
                adapter.notifyDataSetChanged()
                ultimoId = lista.first().getInt("id_evento")
                mostrarUltimo(lista.first())
                if (!primeraCarga) {
                    lista.firstOrNull { it.optString("tipo_evento") == "ACCESO_RECHAZADO" }?.let { mostrarIntento(it) }
                }
                primeraCarga = false
            },
            { mensaje ->
                cargando = false
                lblUltimo.text = "Sin conexión"
                lblUltimoDetalle.text = mensaje
            })
    }

    private fun mostrarUltimo(e: JSONObject) {
        val tipo = e.optString("tipo_evento")
        val permitido = e.optString("resultado") == "PERMITIDO"
        Estilo.pintarIcono(
            findViewById(R.id.fondoUltimo),
            findViewById<ImageView>(R.id.imgUltimo),
            EventoAdapter.icono(tipo, permitido),
            if (permitido) R.color.verde else R.color.rojo,
            if (permitido) R.color.verdeClaro else R.color.rojoClaro
        )
        lblUltimo.text = e.optString("nombre_usuario")
        lblUltimoDetalle.text = "${EventoAdapter.textoTipo(tipo)}\n${e.optString("fecha_hora")}"
        lblUltimoEstado.visibility = View.VISIBLE
        Estilo.pintarChip(lblUltimoEstado, if (permitido) "VÁLIDO" else "FALLIDO")
    }

    private fun mostrarIntento(e: JSONObject) {
        intentoPendiente = e
        val codigo = EventoAdapter.texto(e, "codigo") ?: "sin código"
        lblIntento.text = "Quién: ${e.optString("nombre_usuario")}\nSensor: $codigo\nHora: ${e.optString("fecha_hora")}"
        panelIntento.visibility = View.VISIBLE
    }

    private fun responderIntento(accion: String) {
        val intento = intentoPendiente ?: return
        Api.post(this, "barrera.php",
            mapOf(
                "accion" to accion,
                "id_usuario" to sesion.idUsuario.toString(),
                "id_evento" to intento.optString("id_evento")
            ),
            { json ->
                Toast.makeText(this, json.optString("mensaje"), Toast.LENGTH_SHORT).show()
                panelIntento.visibility = View.GONE
                intentoPendiente = null
            },
            { mensaje -> Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show() })
    }
}
