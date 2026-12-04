package cl.inacap.condominioiot

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ListView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputLayout
import org.json.JSONObject

class UsuariosActivity : AppCompatActivity() {

    private lateinit var sesion: Sesion
    private lateinit var lstUsuarios: ListView
    private var usuarios = listOf<JSONObject>()

    private val estados = listOf("ACTIVO", "INACTIVO", "BLOQUEADO")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_usuarios)
        Estilo.prepararPantalla(this)
        sesion = Sesion(this)
        lstUsuarios = findViewById(R.id.lstUsuarios)

        findViewById<View>(R.id.btnNuevoUsuario).setOnClickListener { formulario(null) }
        lstUsuarios.setOnItemClickListener { _, _, pos, _ -> opcionesUsuario(usuarios[pos]) }

        cargarUsuarios()
    }

    private fun cargarUsuarios() {
        Api.get(this, "usuarios.php", mapOf("id_usuario" to sesion.idUsuario.toString()),
            { json ->
                val arr = json.getJSONArray("usuarios")
                usuarios = (0 until arr.length()).map { arr.getJSONObject(it) }
                val filas = usuarios.map {
                    val admin = it.optString("rol") == "ADMINISTRADOR"
                    mapOf<String, Any>(
                        "titulo" to it.optString("nombre"),
                        "detalle" to "${if (admin) "Administrador" else "Operador"} · ${it.optString("sensores")} sensor(es)\n${it.optString("email")}",
                        "estado" to it.optString("estado"),
                        "icono" to if (admin) R.drawable.ic_key else R.drawable.ic_person
                    )
                }
                lstUsuarios.adapter = Estilo.adaptadorTarjetas(this, filas)
                val activos = usuarios.count { it.optString("estado") == "ACTIVO" }
                findViewById<TextView>(R.id.lblTotalUsuarios).text = "${usuarios.size} en el departamento · $activos activos"
            },
            { aviso(it) })
    }

    private fun opcionesUsuario(usuario: JSONObject) {
        val opciones = listOf(
            Estilo.Opcion("Modificar", R.drawable.ic_edit, R.color.sumi, R.color.grisClaro),
            Estilo.Opcion("Eliminar", R.drawable.ic_delete, R.color.rojo, R.color.rojoClaro, peligrosa = true)
        )
        Estilo.mostrarOpciones(this, usuario.optString("nombre"), opciones) { i ->
            if (i == 0) formulario(usuario) else confirmarEliminar(usuario)
        }
    }

    private fun formulario(usuario: JSONObject?) {
        val vista = LayoutInflater.from(this).inflate(R.layout.dialog_usuario, null)
        val txtNombre = vista.findViewById<EditText>(R.id.txtNombre)
        val txtEmail = vista.findViewById<EditText>(R.id.txtEmailUsuario)
        val txtPassword = vista.findViewById<EditText>(R.id.txtPasswordUsuario)
        val spnEstado = vista.findViewById<Spinner>(R.id.spnEstadoUsuario)
        val lblEstado = vista.findViewById<TextView>(R.id.lblEstadoUsuario)

        spnEstado.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, estados)

        if (usuario == null) {
            spnEstado.visibility = View.GONE
            lblEstado.visibility = View.GONE
        } else {
            txtNombre.setText(usuario.optString("nombre"))
            txtEmail.setText(usuario.optString("email"))
            vista.findViewById<TextInputLayout>(R.id.campoPassword).hint = "Nueva contraseña (opcional)"
            spnEstado.setSelection(estados.indexOf(usuario.optString("estado")).coerceAtLeast(0))
        }

        val dialogo = MaterialAlertDialogBuilder(this)
            .setTitle(if (usuario == null) "Nuevo usuario" else "Modificar usuario")
            .setView(vista)
            .setPositiveButton("Guardar", null)
            .setNegativeButton("Cancelar", null)
            .create()

        dialogo.setOnShowListener {
            dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val params = mutableMapOf(
                    "accion" to if (usuario == null) "crear" else "modificar",
                    "id_admin" to sesion.idUsuario.toString(),
                    "nombre" to txtNombre.text.toString().trim(),
                    "email" to txtEmail.text.toString().trim(),
                    "password" to txtPassword.text.toString()
                )
                if (usuario != null) {
                    params["id_usuario"] = usuario.optString("id_usuario")
                    params["estado"] = spnEstado.selectedItem.toString()
                }
                Api.post(this, "usuarios.php", params,
                    { json ->
                        aviso(json.optString("mensaje"))
                        dialogo.dismiss()
                        cargarUsuarios()
                    },
                    { aviso(it) })
            }
        }
        dialogo.show()
    }

    private fun confirmarEliminar(usuario: JSONObject) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Eliminar usuario")
            .setMessage("¿Eliminar a ${usuario.optString("nombre")}? También se eliminarán sus sensores.")
            .setPositiveButton("Eliminar") { _, _ ->
                Api.post(this, "usuarios.php",
                    mapOf(
                        "accion" to "eliminar",
                        "id_admin" to sesion.idUsuario.toString(),
                        "id_usuario" to usuario.optString("id_usuario")
                    ),
                    { aviso(it.optString("mensaje")); cargarUsuarios() },
                    { aviso(it) })
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun aviso(mensaje: String) = Toast.makeText(this, mensaje, Toast.LENGTH_SHORT).show()
}
