package cl.inacap.condominioiot

import android.os.Bundle
import android.widget.ArrayAdapter
import android.view.View
import android.widget.EditText
import android.widget.ListView
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import org.json.JSONObject

class SensoresActivity : AppCompatActivity() {

    private lateinit var sesion: Sesion
    private lateinit var lstSensores: ListView
    private lateinit var spnDueno: Spinner
    private var sensores = listOf<JSONObject>()
    private var usuarios = listOf<JSONObject>()

    private val estados = listOf("ACTIVO", "INACTIVO", "PERDIDO", "BLOQUEADO")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sensores)
        Estilo.prepararPantalla(this)
        sesion = Sesion(this)

        val txtCodigo = findViewById<EditText>(R.id.txtCodigo)
        val spnTipo = findViewById<Spinner>(R.id.spnTipo)
        val spnEstado = findViewById<Spinner>(R.id.spnEstado)
        spnDueno = findViewById(R.id.spnDueno)
        lstSensores = findViewById(R.id.lstSensores)

        spnTipo.adapter = opciones(listOf("TARJETA", "LLAVERO"))
        spnEstado.adapter = opciones(estados)

        findViewById<View>(R.id.btnGuardarSensor).setOnClickListener {
            val dueno = usuarios.getOrNull(spnDueno.selectedItemPosition)
            Api.post(this, "sensores.php",
                mapOf(
                    "accion" to "crear",
                    "id_admin" to sesion.idUsuario.toString(),
                    "codigo_sensor" to txtCodigo.text.toString(),
                    "tipo" to spnTipo.selectedItem.toString(),
                    "estado" to spnEstado.selectedItem.toString(),
                    "id_usuario" to (dueno?.optString("id_usuario") ?: sesion.idUsuario.toString())
                ),
                { json ->
                    aviso(json.optString("mensaje"))
                    txtCodigo.text.clear()
                    cargarSensores()
                },
                { aviso(it) })
        }

        lstSensores.setOnItemClickListener { _, _, pos, _ -> opcionesSensor(sensores[pos]) }

        cargarUsuarios()
        cargarSensores()
    }

    private fun opciones(items: List<String>) =
        ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, items)

    private fun cargarUsuarios() {
        Api.get(this, "usuarios.php", mapOf("id_usuario" to sesion.idUsuario.toString()),
            { json ->
                val arr = json.getJSONArray("usuarios")
                usuarios = (0 until arr.length()).map { arr.getJSONObject(it) }
                spnDueno.adapter = opciones(usuarios.map { "${it.optString("nombre")} (${it.optString("rol").lowercase()})" })
            },
            { aviso(it) })
    }

    private fun cargarSensores() {
        Api.get(this, "sensores.php", mapOf("id_usuario" to sesion.idUsuario.toString()),
            { json ->
                val arr = json.getJSONArray("sensores")
                sensores = (0 until arr.length()).map { arr.getJSONObject(it) }
                val filas = sensores.map {
                    val llavero = it.optString("tipo") == "LLAVERO"
                    mapOf<String, Any>(
                        "titulo" to it.optString("codigo_sensor"),
                        "detalle" to "${if (llavero) "Llavero" else "Tarjeta"} · ${it.optString("nombre_usuario")}",
                        "estado" to it.optString("estado"),
                        "icono" to if (llavero) R.drawable.ic_key else R.drawable.ic_nfc
                    )
                }
                lstSensores.adapter = Estilo.adaptadorTarjetas(this, filas)
            },
            { aviso(it) })
    }

    private fun opcionesSensor(sensor: JSONObject) {
        val opciones = listOf(
            Estilo.Opcion("Activar", R.drawable.ic_check, R.color.verde, R.color.verdeClaro),
            Estilo.Opcion("Desactivar", R.drawable.ic_pause, R.color.textoSuave, R.color.grisClaro),
            Estilo.Opcion("Marcar como perdido", R.drawable.ic_warning, R.color.ambar, R.color.ambarClaro),
            Estilo.Opcion("Bloquear", R.drawable.ic_block, R.color.rojo, R.color.rojoClaro),
            Estilo.Opcion("Eliminar", R.drawable.ic_delete, R.color.rojo, R.color.rojoClaro, peligrosa = true)
        )
        val estadoActual = sensor.optString("estado").lowercase().replaceFirstChar { it.uppercase() }
        Estilo.mostrarOpciones(this, "Sensor ${sensor.optString("codigo_sensor")} · $estadoActual", opciones) { i ->
            if (i == 4) confirmarEliminar(sensor) else cambiarEstado(sensor, estados[i])
        }
    }

    private fun cambiarEstado(sensor: JSONObject, estado: String) {
        Api.post(this, "sensores.php",
            mapOf(
                "accion" to "estado",
                "id_admin" to sesion.idUsuario.toString(),
                "id_sensor" to sensor.optString("id_sensor"),
                "estado" to estado
            ),
            { aviso(it.optString("mensaje")); cargarSensores() },
            { aviso(it) })
    }

    private fun confirmarEliminar(sensor: JSONObject) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Eliminar sensor")
            .setMessage("¿Eliminar el sensor ${sensor.optString("codigo_sensor")}? Esta acción no se puede deshacer.")
            .setPositiveButton("Eliminar") { _, _ ->
                Api.post(this, "sensores.php",
                    mapOf(
                        "accion" to "eliminar",
                        "id_admin" to sesion.idUsuario.toString(),
                        "id_sensor" to sensor.optString("id_sensor")
                    ),
                    { aviso(it.optString("mensaje")); cargarSensores() },
                    { aviso(it) })
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun aviso(mensaje: String) = Toast.makeText(this, mensaje, Toast.LENGTH_SHORT).show()
}
