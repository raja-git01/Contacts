package com.example.practice_recycularview

import android.graphics.Color
import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.practice_recycularview.databinding.ItemContactBinding
import com.example.practice_recycularview.databinding.ItemGridContactBinding


class ContactAdapter(
    private val onClick: (Contact) -> Unit,
    private val onStarClick: (Contact) -> Unit,
    private val onLongClick: (Contact) -> Unit,
    var isGrid: Boolean = false)
    : ListAdapter<Contact, RecyclerView.ViewHolder>(DIFF) {

    class ContactViewHolder(val binding: ItemContactBinding) : RecyclerView.ViewHolder(binding.root)

    class GridViewHolder(val binding: ItemGridContactBinding) : RecyclerView.ViewHolder(binding.root)

    override fun getItemViewType(position: Int): Int {
        return if(isGrid) 1
        else 0
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): RecyclerView.ViewHolder {
        Log.d("contacts", "onCreate")
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == 1) {
            GridViewHolder(ItemGridContactBinding.inflate(inflater, parent, false))
        } else {
            ContactViewHolder(ItemContactBinding.inflate(inflater, parent, false))
        }

    }

    override fun onBindViewHolder(
        holder: RecyclerView.ViewHolder,
        position: Int
    ) {
        Log.d("contacts", "onBind $position")
        val contact = getItem(position)
        when(holder){
            is ContactViewHolder ->{

                holder.binding.name.text = contact.name
                holder.binding.phone.text = contact.phone
                holder.binding.avatar.text = contact.name.first().toString()
                holder.binding.email.text = contact.email
                holder.binding.star.setImageResource(
                    if (contact.isFavorite) R.drawable.baseline_star_24
                    else R.drawable.baseline_star_outline_24
                )
                holder.binding.root.setOnClickListener { onClick(contact) }
                holder.binding.phone.isVisible = contact.phone.isNotEmpty()
                holder.binding.avatar.setBackgroundResource(
                    if(contact.isFavorite) R.drawable.bg_avatar_fav
                    else R.drawable.bg_avatar)
                holder.binding.star.setOnClickListener { onStarClick(contact) }
                holder.binding.root.setOnLongClickListener{
                    AlertDialog.Builder(holder.itemView.context)
                        .setTitle("DELETE")
                        .setMessage("Do you want to delete this contact?")
                        .setPositiveButton("Yes") { dialog, _ ->
                            onLongClick(contact)
                            dialog.dismiss()
                        }
                        .setNegativeButton("No", null)
                        .show()
                    true
                }
            }
            is GridViewHolder -> {
                holder.binding.name.text = contact.name
                holder.binding.avatar.text = contact.name.first().toString()
            }
        }

    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<Contact>() {
            // Same person? Compare the id.
            override fun areItemsTheSame(oldItem: Contact, newItem: Contact) =
                oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: Contact, newItem: Contact) =
                oldItem == newItem
        }
    }

}


