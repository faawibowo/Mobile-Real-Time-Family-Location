package com.yourapp.nimons360.ui.home

import android.graphics.Color
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.google.android.material.card.MaterialCardView
import com.yourapp.nimons360.data.model.DiscoverFamily
import com.yourapp.nimons360.data.model.MemberBasic
import com.yourapp.nimons360.databinding.ItemFamilyDiscoverBinding
import kotlin.math.abs

class DiscoverFamilyAdapter(
    private val onJoinClick: (DiscoverFamily) -> Unit
) : RecyclerView.Adapter<DiscoverFamilyAdapter.ViewHolder>() {

    private val items = mutableListOf<DiscoverFamily>()

    fun submitList(newItems: List<DiscoverFamily>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    inner class ViewHolder(
        private val binding: ItemFamilyDiscoverBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        private val Int.dp: Int
            get() = (this * binding.root.context.resources.displayMetrics.density).toInt()

        fun bind(family: DiscoverFamily, isLast: Boolean) {
            binding.ivIcon.load(family.iconUrl) {
                crossfade(true)
            }

            val iconBgColor = AVATAR_COLORS[abs(family.id) % AVATAR_COLORS.size]
            binding.cardIcon.setCardBackgroundColor(Color.parseColor(iconBgColor))

            binding.tvFamilyName.text = family.name

            renderAvatars(family.members)

            binding.btnJoin.setOnClickListener { onJoinClick(family) }

            binding.viewDivider.visibility = if (isLast) View.GONE else View.VISIBLE
        }

        private fun renderAvatars(members: List<MemberBasic>) {
            binding.avatarContainer.removeAllViews()

            members.take(3).forEachIndexed { index, member ->
                val initial = member.fullName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
                val color = AVATAR_COLORS[abs(member.fullName.hashCode()) % AVATAR_COLORS.size]

                val card = MaterialCardView(binding.root.context).apply {
                    radius = 15.dp.toFloat()
                    cardElevation = 0f
                    strokeColor = Color.WHITE
                    strokeWidth = 2.dp
                    setCardBackgroundColor(Color.parseColor(color))
                    layoutParams = ViewGroup.MarginLayoutParams(30.dp, 30.dp).apply {
                        marginStart = if (index == 0) 0 else (-6).dp
                    }
                }
                val tv = TextView(binding.root.context).apply {
                    text = initial
                    textSize = 11f
                    setTextColor(Color.WHITE)
                    gravity = Gravity.CENTER
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                    layoutParams = FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                    )
                }
                card.addView(tv)
                binding.avatarContainer.addView(card)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ViewHolder(
            ItemFamilyDiscoverBinding.inflate(
                LayoutInflater.from(parent.context), parent, false
            )
        )

    override fun onBindViewHolder(holder: ViewHolder, position: Int) =
        holder.bind(items[position], position == items.size - 1)

    override fun getItemCount() = items.size
}
