package com.example.practice_recycularview

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.widget.EditText
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.practice_recycularview.databinding.ActivityMainBinding
import com.google.android.material.divider.MaterialDividerItemDecoration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException
import kotlin.time.Duration.Companion.milliseconds


class MainActivity : AppCompatActivity() {

    lateinit var binding: ActivityMainBinding
    private lateinit var adapter: ContactAdapter
    private val viewModel: ContactsViewModel by viewModels()
    private lateinit var searchStore: SearchStore

    private var countdownJob: Job? = null


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setSupportActionBar(binding.toolbar)
        setContentView(binding.root)
        searchStore = SearchStore(applicationContext)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        adapter = ContactAdapter(
            onClick = { contact ->
                lifecycleScope.launch {
                    try {
                        val posts = ApiClient.api.getPosts(contact.id)
                        println(posts)
                        val intent = Intent(this@MainActivity, SecondActivity::class.java)
                        intent.putExtra("name", contact.name)
                        intent.putExtra("post_count", posts.size.toString())
                        startActivity(intent)

                    } catch (e: HttpException) {
                        showError("Server answered ${e.code()}")
                    } catch (e: IOException) {
                        showError("No connection. Check your internet.")
                    } finally {
                        Log.d("final", "completed... ")
                    }
                }
            },
            onStarClick = { contact -> viewModel.toggleFavorite(contact) },
            onLongClick = { contact ->
                val update = adapter.currentList.toMutableList()
                update.remove(contact)
                adapter.submitList(update)
            }
        )
        binding.retryButton.setOnClickListener { viewModel.loadContacts() }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state -> render(state) }
            }
        }
        binding.contactList.layoutManager = LinearLayoutManager(this)
        binding.contactList.adapter = adapter

//        binding.addContact.setOnClickListener {
//            val update = layoutInflater.inflate(R.layout.new_contact, null)
//            val name = update.findViewById<EditText>(R.id.Name)
//            val phone = update.findViewById<EditText>(R.id.Phone)
//            AlertDialog.Builder(this)
//                .setView(update)
//                .setPositiveButton("save") { _, _ ->
//                    val newContact = Contact(
//                        id = (contacts.last().id + 1),
//                        name = name.text.toString(),
//                        phone = phone.text.toString(),
//                        isFavorite = false,
//                        email = ""
//                    )
//                    val newList = adapter.currentList
//                    newList.add(0, newContact)
//                    adapter.submitList(newList) {
//                        binding.contactList.scrollToPosition(0)
//                    }
//                }
//                .setNegativeButton("No", null)
//                .show()
//        }

        binding.favourites.setOnCheckedChangeListener { _, isChecked ->
            val state = viewModel.uiState.value
            if (state is ContactsUiState.Success) {
                val newList = if (isChecked) {
                    state.contacts.filter {
                        it.isFavorite
                    }
                } else {
                    state.contacts
                }
                adapter.submitList(newList)
            }
        }



        binding.swipeRefreshLayout.setOnRefreshListener {
            binding.swipeRefreshLayout.isRefreshing = false
        }

        binding.searchInput.doAfterTextChanged { text ->
            viewModel.search(text.toString())
//            lifecycleScope.launch { searchStore.save(text.toString()) }
        }

        binding.freezeButton.setOnClickListener {
            binding.status.text = "Working…"
            Thread.sleep(3000)
            binding.status.text = "Done"
        }
        binding.smoothButton.setOnClickListener {
           countdownJob = lifecycleScope.launch {
                Log.d("Thread", "${Thread.currentThread()} ")
                val startTime = System.currentTimeMillis()
//               for(i in 5 downTo 1){
//                   binding.status.text = i.toString()
//                   delay(1000.milliseconds)
//               }
                val name = loadName()
                val phone = loadPhone()
                val endTime = System.currentTimeMillis()
                val totalTime = endTime - startTime
                binding.status.text = "Time: $totalTime"
                delay(3000.milliseconds)
                binding.status.text = "${name}, ${phone}"
            }
            binding.stop.setOnClickListener {
                countdownJob?.cancel()
            }
        }

        lifecycleScope.launch {
            val saved = searchStore.lastSearch.first()
            binding.searchInput.setText(saved)
        }

        lifecycleScope.launch {
            val currentCount = searchStore.openCount.first()
            val newCount = currentCount+1
            searchStore.countSave(newCount)
            Toast.makeText(
                this@MainActivity,
                "App opened $newCount times",
                Toast.LENGTH_SHORT
            ).show()
        }

        viewModel.loadFavouriteCount()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.favoriteCount.collect { count ->
                    binding.favouritesCount.text = "Starred Contacts: $count"
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        lifecycleScope.launch {
            searchStore.save(binding.searchInput.text.toString())
        }
    }

    private fun render(state: ContactsUiState) {
        binding.progress.isVisible = state is ContactsUiState.Loading
        binding.contactList.isVisible = state is ContactsUiState.Success
        binding.errorText.isVisible = state is ContactsUiState.Error
        binding.retryButton.isVisible = state is ContactsUiState.Error
        when (state) {
            is ContactsUiState.Loading -> Unit
            is ContactsUiState.Success -> {
                adapter.submitList(state.contacts)
                binding.contactsCount.text = "Total contacts = ${state.contacts.size}"
            }
            is ContactsUiState.Error -> binding.errorText.text = state.message
        }
    }


    suspend fun loadName(): String {
        delay(1000.milliseconds)
        return "Asha"
    }

    suspend fun loadPhone(): String {
        delay(1000.milliseconds)
        return "98400 10001"
    }

    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        val inflater: MenuInflater = menuInflater
        inflater.inflate(R.menu.sort_contact, menu)
        Log.d("sort", "sorted")
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        // Handle item selection.
        return when (item.itemId) {
            R.id.sort -> {
                viewModel.sortByName()
                true
            }

            R.id.grid -> {
                if (adapter.isGrid) {
                    binding.contactList.layoutManager = LinearLayoutManager(this)
                    binding.contactList.addItemDecoration(
                        MaterialDividerItemDecoration(
                            this,
                            LinearLayoutManager.VERTICAL
                        )
                    )
                    item.title = "Grid"
                    adapter.isGrid = false
                } else {
                    binding.contactList.layoutManager = GridLayoutManager(this, 2)
                    item.title = "List"
                    adapter.isGrid = true
                }
                adapter.notifyDataSetChanged()
                true
            }

            else -> super.onOptionsItemSelected(item)
        }

    }


}

