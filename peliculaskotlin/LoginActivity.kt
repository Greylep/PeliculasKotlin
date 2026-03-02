package com.example.peliculaskotlin

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.lifecycleScope
import com.example.peliculaskotlin.databinding.ActivityLoginBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// Inicialización de DataStore
val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding

    companion object {
        val KEY_EMAIL = stringPreferencesKey("email")
        val KEY_PASSWORD = stringPreferencesKey("password")
        val KEY_REMEMBER = booleanPreferencesKey("remember")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Titulo
        this.title = "UD9CP2"

        iniciarComponentes()
    }

    private fun iniciarComponentes() {
        // Cargar datos guardados si existen
        lifecycleScope.launch {
            dataStore.data.map { preferences ->
                val email = preferences[KEY_EMAIL] ?: ""
                val password = preferences[KEY_PASSWORD] ?: ""
                val remember = preferences[KEY_REMEMBER] ?: false
                Triple(email, password, remember)
            }.collect { (email, password, remember) ->
                if (remember) {
                    binding.etEmail.setText(email)
                    binding.etPassword.setText(password)
                    binding.swRecordar.isChecked = true
                }
            }
        }

        binding.btnLogin.setOnClickListener {
            val email = binding.etEmail.text.toString()
            val password = binding.etPassword.text.toString()
            val remember = binding.swRecordar.isChecked

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Introduce todos los datos", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Simulación de validación
            if (email == "pedrito@gmail.com" && password == "cesur1") {
                lifecycleScope.launch(Dispatchers.IO) {
                    dataStore.edit { preferences ->
                        if (remember) {
                            preferences[KEY_EMAIL] = email
                            preferences[KEY_PASSWORD] = password
                            preferences[KEY_REMEMBER] = true
                        } else {
                            preferences.clear()
                        }
                    }
                }
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            } else {
                Toast.makeText(this, "Datos incorrectos", Toast.LENGTH_SHORT).show()
            }
        }
    }
}