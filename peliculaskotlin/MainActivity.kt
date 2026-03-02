package com.example.peliculaskotlin

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.ContextMenu
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.peliculaskotlin.databinding.ActivityMainBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity(), SwipeRefreshLayout.OnRefreshListener {

    private lateinit var binding: ActivityMainBinding
    private lateinit var adapter: PeliculaAdapter
    private var listaDePeliculas: MutableList<Pelicula> = mutableListOf()
    private var peliculaSeleccionada: Pelicula? = null
    private var posicionSeleccionada: Int = -1
    private lateinit var dbHelper: DBOpenHelper

    companion object {
        private const val MENU_ELIMINAR = 1
        private const val MENU_EDITAR = 2
        const val EXTRA_PELICULA = "pelicula_seleccionada"
    }

    private val editarLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val peliculaEditada = result.data?.getSerializableExtra(EditarActivity.EXTRA_PELICULA_EDITADA) as? Pelicula
            peliculaEditada?.let {
                dbHelper.actualizarPelicula(it)
                // Recargar lista para asegurar sincronía
                actualizarLista()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Titulo
        this.title = "Películas"

        dbHelper = DBOpenHelper(this)
        if (dbHelper.estaVacia()) cargarPeliculasIniciales()

        configurarRecyclerView()
        binding.swipeRefresh.setOnRefreshListener(this)
    }

    private fun configurarRecyclerView() {
        listaDePeliculas = dbHelper.obtenerTodasPeliculas()
        adapter = PeliculaAdapter(
            listaDePeliculas,
            onClickListener = { abrirDetalle(it) },
            onLongClickListener = { p, pos -> mostrarMenuContextual(p, pos) }
        )
        binding.rvPeliculas.layoutManager = LinearLayoutManager(this)
        binding.rvPeliculas.adapter = adapter
    }

    private fun actualizarLista() {
        listaDePeliculas.clear()
        listaDePeliculas.addAll(dbHelper.obtenerTodasPeliculas())
        adapter.notifyDataSetChanged()
    }

    // Lógica del SearchView
    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        val searchItem = menu?.findItem(R.id.action_search)
        val searchView = searchItem?.actionView as? SearchView

        searchView?.queryHint = "Buscar película..."
        searchView?.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean = false
            override fun onQueryTextChange(newText: String?): Boolean {
                val filtradas = if (newText.isNullOrEmpty()) {
                    dbHelper.obtenerTodasPeliculas()
                } else {
                    dbHelper.buscarPeliculas(newText)
                }
                adapter.setFilteredList(filtradas)
                return true
            }
        })
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_eliminar_todo -> { confirmarEliminarTodo(); true }
            R.id.action_logout -> { cerrarSesion(); true }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun cerrarSesion() {
        lifecycleScope.launch(Dispatchers.IO) {
            dataStore.edit { it.clear() }
            withContext(Dispatchers.Main) {
                startActivity(Intent(this@MainActivity, LoginActivity::class.java))
                finish()
            }
        }
    }

    override fun onRefresh() {
        actualizarLista()
        binding.swipeRefresh.isRefreshing = false
    }

    private fun cargarPeliculasIniciales() {
        PeliculaProvider.cargarLista().forEach { dbHelper.insertarPelicula(it) }
    }

    private fun abrirDetalle(pelicula: Pelicula) {
        val intent = Intent(this, DetalleActivity::class.java).apply {
            putExtra(EXTRA_PELICULA, pelicula)
        }
        startActivity(intent)
    }

    private fun mostrarMenuContextual(pelicula: Pelicula, position: Int): Boolean {
        peliculaSeleccionada = pelicula
        posicionSeleccionada = position
        registerForContextMenu(binding.rvPeliculas)
        openContextMenu(binding.rvPeliculas)
        return true
    }

    override fun onCreateContextMenu(menu: ContextMenu?, v: View?, menuInfo: ContextMenu.ContextMenuInfo?) {
        super.onCreateContextMenu(menu, v, menuInfo)
        menu?.setHeaderTitle(peliculaSeleccionada?.titulo)
        menu?.add(Menu.NONE, MENU_ELIMINAR, 1, "Eliminar")
        menu?.add(Menu.NONE, MENU_EDITAR, 2, "Editar")
    }

    override fun onContextItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            MENU_ELIMINAR -> { confirmarEliminar(); true }
            MENU_EDITAR -> { abrirEditar(); true }
            else -> super.onContextItemSelected(item)
        }
    }

    private fun confirmarEliminar() {
        peliculaSeleccionada?.let { p ->
            AlertDialog.Builder(this)
                .setTitle("Eliminar")
                .setMessage("¿Borrar '${p.titulo}'?")
                .setPositiveButton("Sí") { _, _ ->
                    dbHelper.eliminarPelicula(p.id)
                    actualizarLista()
                }
                .setNegativeButton("No", null).show()
        }
    }

    private fun abrirEditar() {
        peliculaSeleccionada?.let { p ->
            val intent = Intent(this, EditarActivity::class.java).apply {
                putExtra(EXTRA_PELICULA, p)
            }
            editarLauncher.launch(intent)
        }
    }

    private fun confirmarEliminarTodo() {
        AlertDialog.Builder(this)
            .setTitle("Borrar todo")
            .setMessage("¿Estás seguro?")
            .setPositiveButton("Sí") { _, _ ->
                dbHelper.eliminarTodasPeliculas()
                actualizarLista()
            }
            .setNegativeButton("No", null).show()
    }
}