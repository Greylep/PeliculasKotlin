package com.example.peliculaskotlin

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.peliculaskotlin.databinding.ActivityDetalleBinding

class DetalleActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDetalleBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetalleBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Recibir la película del Intent
        // Usamos la constante definida en MainActivity para evitar errores de escritura
        val pelicula = intent.getSerializableExtra(MainActivity.EXTRA_PELICULA) as? Pelicula

        // Si la película existe cargamos los datos
        pelicula?.let {
            // Título dinámico para la ActionBar
            this.title = it.titulo

            // Asignar los valores a las vistas usando View Binding
            binding.tvDetalleTitulo.text = it.titulo
            binding.ivDetalleFoto.setImageResource(it.foto)
            binding.tvDetalleDescripcion.text = it.descripcion

            // Información adicional
            val info = "Año: ${it.anio} | Duración: ${it.duracion} min | País: ${it.pais}"
            binding.tvDetalleInfo.text = info
        }
    }
}