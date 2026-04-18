package com.yourapp.nimons360.ui.create_family

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.yourapp.nimons360.R
import com.yourapp.nimons360.databinding.ItemFamilyIconBinding

class IconAdapter(
    private val onIconSelected: (String) -> Unit
) : RecyclerView.Adapter<IconAdapter.ViewHolder>() {

    private val icons = listOf(
        "https://mad.labpro.hmif.dev/assets/family_icon_1.png",
        "https://mad.labpro.hmif.dev/assets/family_icon_2.png",
        "https://mad.labpro.hmif.dev/assets/family_icon_3.png",
        "https://mad.labpro.hmif.dev/assets/family_icon_4.png",
        "https://mad.labpro.hmif.dev/assets/family_icon_5.png",
        "https://mad.labpro.hmif.dev/assets/family_icon_6.png",
        "https://mad.labpro.hmif.dev/assets/family_icon_7.png",
        "https://mad.labpro.hmif.dev/assets/family_icon_8.png",
    )

    private var selectedUrl: String = icons[0]

    fun getSelectedUrl(): String = selectedUrl

    fun setSelected(url: String) {
        val old = icons.indexOf(selectedUrl)
        selectedUrl = url
        val new = icons.indexOf(url)
        if (old >= 0) notifyItemChanged(old)
        if (new >= 0) notifyItemChanged(new)
    }

    override fun getItemCount() = icons.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemFamilyIconBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(icons[position])
    }

    inner class ViewHolder(private val binding: ItemFamilyIconBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(url: String) {
            val isSelected = url == selectedUrl

            binding.ivIcon.load(url) {
                crossfade(true)
                placeholder(R.drawable.ic_launcher_foreground)
                error(R.drawable.ic_launcher_foreground)
            }

            binding.ivIcon.setBackgroundResource(
                if (isSelected) R.drawable.bg_icon_selected
                else R.drawable.bg_icon_normal
            )

            binding.root.setOnClickListener {
                onIconSelected(url)
            }
        }
    }
}