package com.example.jlg_czg_sicenet_client

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {

    // URIs del Content Provider de la App Principal
    private val AUTHORITY = "com.example.jlg_czg_sicenet.provider"
    private val CONTENT_URI_CARGA = Uri.parse("content://$AUTHORITY/carga_academica")
    private val CONTENT_URI_KARDEX = Uri.parse("content://$AUTHORITY/kardex")

    // Matrícula de prueba proporcionada por el usuario
    private val TEST_MATRICULA = "S22120212"

    // Launcher para solicitar múltiples permisos
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val readGranted = permissions["com.example.jlg_czg_sicenet.permission.READ"] ?: false
        val writeGranted = permissions["com.example.jlg_czg_sicenet.permission.WRITE"] ?: false
        
        if (readGranted && writeGranted) {
            Toast.makeText(this, "Permisos concedidos", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Permisos denegados por el usuario", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ClientScreen()
                }
            }
        }
    }

    @Composable
    fun ClientScreen() {
        var resultText by remember { mutableStateOf("Toca un botón para iniciar la prueba...") }
        val scrollState = rememberScrollState()

        Column(
            modifier = Modifier
                .padding(16.dp)
                .verticalScroll(scrollState)
        ) {
            Text(
                text = "Cliente de Sicenet Content Provider",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            // 1. SOLICITAR PERMISOS
            Button(
                onClick = { checkAndRequestPermissions() },
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            ) {
                Text("1. Solicitar Permisos (Seguridad)")
            }

            // 2. CONSULTAR CARGA
            Button(
                onClick = { resultText = queryProvider(CONTENT_URI_CARGA, "CARGA") },
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            ) {
                Text("2. Consultar Carga Académica")
            }

            // 3. CONSULTAR KARDEX
            Button(
                onClick = { resultText = queryProvider(CONTENT_URI_KARDEX, "KARDEX") },
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            ) {
                Text("3. Consultar Kardex")
            }

            // 4. INSERTAR DATOS (PRUEBA DE ESCRITURA)
            Button(
                onClick = { resultText = testInsert() },
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
            ) {
                Text("4. Probar Escritura (Insert)")
            }

            Divider()

            Text(
                text = "Resultado:",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Text(
                    text = resultText,
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }

    private fun checkAndRequestPermissions() {
        val permissionsToRequest = mutableListOf<String>()
        
        if (ContextCompat.checkSelfPermission(this, "com.example.jlg_czg_sicenet.permission.READ") != PackageManager.PERMISSION_GRANTED) {
            permissionsToRequest.add("com.example.jlg_czg_sicenet.permission.READ")
        }
        if (ContextCompat.checkSelfPermission(this, "com.example.jlg_czg_sicenet.permission.WRITE") != PackageManager.PERMISSION_GRANTED) {
            permissionsToRequest.add("com.example.jlg_czg_sicenet.permission.WRITE")
        }

        if (permissionsToRequest.isNotEmpty()) {
            requestPermissionLauncher.launch(permissionsToRequest.toTypedArray())
        } else {
            Toast.makeText(this, "Los permisos ya están concedidos", Toast.LENGTH_SHORT).show()
        }
    }

    private fun queryProvider(uri: Uri, label: String): String {
        return try {
            val cursor = contentResolver.query(
                uri,
                null,
                TEST_MATRICULA, // Pasamos la matrícula como selección (según nuestro Provider)
                null,
                null
            )

            if (cursor == null) {
                return "Error: No se pudo acceder al Content Provider. ¿La app principal está instalada?"
            }

            if (cursor.moveToFirst()) {
                val sb = StringBuilder("Datos de $label encontrados:\n\n")
                do {
                    val matricula = cursor.getString(cursor.getColumnIndexOrThrow("matricula"))
                    val type = cursor.getString(cursor.getColumnIndexOrThrow("dataType"))
                    val json = cursor.getString(cursor.getColumnIndexOrThrow("data"))
                    
                    sb.append("Matrícula: $matricula\n")
                    sb.append("Tipo: $type\n")
                    sb.append("JSON: ${if (json.length > 200) json.substring(0, 200) + "..." else json}\n\n")
                } while (cursor.moveToNext())
                cursor.close()
                sb.toString()
            } else {
                cursor.close()
                "No se encontraron datos de $label para la matrícula $TEST_MATRICULA en el Provider."
            }
        } catch (e: SecurityException) {
            "ERROR DE SEGURIDAD: No tienes permiso para leer el Content Provider. Solicita los permisos primero.\nDetalle: ${e.message}"
        } catch (e: Exception) {
            "Error inesperado: ${e.message}"
        }
    }

    private fun testInsert(): String {
        return try {
            val values = ContentValues().apply {
                put("matricula", "CLIENTE_TEST")
                put("dataType", "TEST")
                put("data", "{'mensaje': 'Insertado desde App Cliente'}")
                put("lastUpdated", System.currentTimeMillis())
            }

            val uri = contentResolver.insert(CONTENT_URI_CARGA, values)
            if (uri != null) {
                "¡ÉXITO! Se insertó un registro de prueba en la base de datos de la app principal.\nURI devuelta: $uri"
            } else {
                "Fallo al insertar datos."
            }
        } catch (e: SecurityException) {
            "ERROR DE SEGURIDAD: No tienes permiso para ESCRIBIR en el Content Provider.\nDetalle: ${e.message}"
        } catch (e: Exception) {
            "Error en insert: ${e.message}"
        }
    }
}
