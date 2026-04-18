package com.yourapp.nimons360.ui.families

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import coil.load
import coil.transform.RoundedCornersTransformation
import com.yourapp.nimons360.R
import com.yourapp.nimons360.databinding.ItemFamilyBinding

class FamilyAdapter(
    private val onItemClick: (Int) -> Unit,
    private val onPinToggle: (FamilyDisplayItem) -> Unit
) : RecyclerView.Adapter<FamilyAdapter.ViewHolder>() {

    private val items = mutableListOf<FamilyDisplayItem>()

    fun submitList(newItems: List<FamilyDisplayItem>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun getItemCount() = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemFamilyBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val isLast = position == items.size - 1
        holder.bind(item, isLast)
    }

    inner class ViewHolder(private val binding: ItemFamilyBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: FamilyDisplayItem, isLast: Boolean) {
            val family = item.family

            // Nama
            binding.tvFamilyName.text = family.name

            // Icon — load dengan rounded corners 12dp
            binding.ivFamilyIcon.load(family.iconUrl) {
                crossfade(true)
                transformations(RoundedCornersTransformation(24f))
                placeholder(R.drawable.ic_launcher_foreground)
                error(R.drawable.ic_launcher_foreground)
            }

            // Pin icon: filled biru vs outline abu
            if (item.isPinned) {
                binding.btnPin.setImageResource(R.drawable.ic_pin_filled)
            } else {
                binding.btnPin.setImageResource(R.drawable.ic_pin_outline)
            }
            binding.btnPin.clearColorFilter()

            // Sembunyikan divider untuk item terakhir
            binding.viewDivider.visibility = if (isLast) View.INVISIBLE else View.VISIBLE

            // Click handlers
            binding.itemRoot.setOnClickListener { onItemClick(family.id) }
            binding.btnPin.setOnClickListener { onPinToggle(item) }
        }
    }
}