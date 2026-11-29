package com.example.crud

import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.crud.ui.theme.CRUDTheme
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import java.util.UUID

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CRUDTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    MyFirebaseAppScreen(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyFirebaseAppScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current

    // Reference to Firebase Database node "Persona"
    val databaseRef = remember { FirebaseDatabase.getInstance().getReference("Persona") }

    // Form inputs state
    var nombre by remember { mutableStateOf("") }
    var apellidos by remember { mutableStateOf("") }
    var correo by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var personaSeleccionada by remember { mutableStateOf<Persona?>(null) }

    // Validation error states
    var nombreError by remember { mutableStateOf<String?>(null) }
    var apellidosError by remember { mutableStateOf<String?>(null) }
    var correoError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }

    // Realtime list of persons from Firebase
    val listaPersonas = remember { mutableStateListOf<Persona>() }

    // Helper to clear form and errors
    fun limpiarCampos() {
        nombre = ""
        apellidos = ""
        correo = ""
        password = ""
        personaSeleccionada = null
        nombreError = null
        apellidosError = null
        correoError = null
        passwordError = null
    }

    // Realtime Listener for Firebase Database
    DisposableEffect(Unit) {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                listaPersonas.clear()
                for (item in snapshot.children) {
                    val p = item.getValue(Persona::class.java)
                    if (p != null) {
                        if (p.uid.isEmpty()) {
                            p.uid = item.key ?: ""
                        }
                        listaPersonas.add(p)
                    }
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(context, "Error en Firebase: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        }
        databaseRef.addValueEventListener(listener)
        onDispose {
            databaseRef.removeEventListener(listener)
        }
    }

    // Form Validation Logic
    fun validarFormulario(): Boolean {
        var esValido = true

        if (nombre.isBlank()) {
            nombreError = "El nombre no puede estar vacío"
            esValido = false
        } else {
            nombreError = null
        }

        if (apellidos.isBlank()) {
            apellidosError = "Los apellidos no pueden estar vacíos"
            esValido = false
        } else {
            apellidosError = null
        }

        if (correo.isBlank()) {
            correoError = "El correo no puede estar vacío"
            esValido = false
        } else if (!Patterns.EMAIL_ADDRESS.matcher(correo.trim()).matches()) {
            correoError = "Ingresa un correo electrónico válido"
            esValido = false
        } else {
            correoError = null
        }

        if (password.isBlank()) {
            passwordError = "La contraseña no puede estar vacía"
            esValido = false
        } else if (password.length < 6) {
            passwordError = "La contraseña debe tener al menos 6 caracteres"
            esValido = false
        } else {
            passwordError = null
        }

        return esValido
    }

    // CREATE / UPDATE operation
    fun guardarPersona() {
        if (!validarFormulario()) {
            Toast.makeText(context, "Por favor corrige los errores del formulario", Toast.LENGTH_SHORT).show()
            return
        }

        val uid = personaSeleccionada?.uid.ifNullOrEmpty { UUID.randomUUID().toString() }
        val persona = Persona(
            uid = uid,
            nombre = nombre.trim(),
            apellidos = apellidos.trim(),
            correo = correo.trim(),
            password = password.trim()
        )

        databaseRef.child(uid).setValue(persona).addOnCompleteListener { task ->
            if (task.isSuccessful) {
                val mensaje = if (personaSeleccionada == null) "Persona guardada con éxito" else "Persona actualizada con éxito"
                Toast.makeText(context, mensaje, Toast.LENGTH_SHORT).show()
                limpiarCampos()
            } else {
                Toast.makeText(context, "Error al guardar: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // DELETE operation
    fun eliminarPersona() {
        val selected = personaSeleccionada
        if (selected == null || selected.uid.isEmpty()) {
            Toast.makeText(context, "Por favor selecciona una persona de la lista para eliminar", Toast.LENGTH_SHORT).show()
            return
        }

        databaseRef.child(selected.uid).removeValue().addOnCompleteListener { task ->
            if (task.isSuccessful) {
                Toast.makeText(context, "Persona eliminada con éxito", Toast.LENGTH_SHORT).show()
                limpiarCampos()
            } else {
                Toast.makeText(context, "Error al eliminar: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("MyFirebaseApp", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                actions = {
                    IconButton(onClick = { limpiarCampos() }) {
                        Icon(Icons.Default.Add, contentDescription = "Nuevo")
                    }
                    IconButton(onClick = { guardarPersona() }) {
                        Icon(Icons.Default.Done, contentDescription = "Guardar")
                    }
                    IconButton(onClick = { eliminarPersona() }) {
                        Icon(Icons.Default.Delete, contentDescription = "Eliminar")
                    }
                }
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Nombre Field
            OutlinedTextField(
                value = nombre,
                onValueChange = {
                    nombre = it
                    if (nombreError != null) nombreError = null
                },
                label = { Text("Nombre") },
                isError = nombreError != null,
                supportingText = {
                    nombreError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // Apellidos Field
            OutlinedTextField(
                value = apellidos,
                onValueChange = {
                    apellidos = it
                    if (apellidosError != null) apellidosError = null
                },
                label = { Text("Apellidos") },
                isError = apellidosError != null,
                supportingText = {
                    apellidosError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // Correo Field
            OutlinedTextField(
                value = correo,
                onValueChange = {
                    correo = it
                    if (correoError != null) correoError = null
                },
                label = { Text("Correo") },
                isError = correoError != null,
                supportingText = {
                    correoError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // Password Field
            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    if (passwordError != null) passwordError = null
                },
                label = { Text("Password") },
                isError = passwordError != null,
                supportingText = {
                    passwordError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                visualTransformation = PasswordVisualTransformation()
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Button(onClick = { guardarPersona() }) {
                    Text(if (personaSeleccionada == null) "Agregar" else "Actualizar")
                }
                OutlinedButton(onClick = { limpiarCampos() }) {
                    Text("Limpiar")
                }
                if (personaSeleccionada != null) {
                    Button(
                        onClick = { eliminarPersona() },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Eliminar")
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Section Header: "Lista de Personas"
            Text(
                text = "Lista de Personas",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            // Realtime List View
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(listaPersonas) { persona ->
                    val isSelected = persona.uid == personaSeleccionada?.uid
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                personaSeleccionada = persona
                                nombre = persona.nombre
                                apellidos = persona.apellidos
                                correo = persona.correo
                                password = persona.password
                                nombreError = null
                                apellidosError = null
                                correoError = null
                                passwordError = null
                            },
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected)
                                MaterialTheme.colorScheme.primaryContainer
                            else
                                MaterialTheme.colorScheme.surfaceVariant
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "${persona.nombre} ${persona.apellidos}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Text(
                                text = persona.correo,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun String?.ifNullOrEmpty(defaultValue: () -> String): String {
    return if (this.isNullOrEmpty()) defaultValue() else this
}
