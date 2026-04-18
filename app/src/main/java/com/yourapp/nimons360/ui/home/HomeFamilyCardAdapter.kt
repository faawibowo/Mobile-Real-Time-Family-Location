package com.yourapp.nimons360.ui.home

import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView
import com.yourapp.nimons360.databinding.ItemFamilyCardBinding
import coil.load
import com.yourapp.nimons360.data.model.MemberFull
import com.yourapp.nimons360.data.model.MyFamily
import kotlin.math.abs

val AVATAR_COLORS = listOf(
    "#E57373", "#64B5F6", "#81C784",
    "#FFB74D", "#BA68C8", "#4DB6AC",
    "#F06292", "#7986CB", "#A1887F"
)

class HomeFamilyCardAdapter(
    private val onItemClick: (MyFamily) -> Unit
) : RecyclerView.Adapter<HomeFamilyCardAdapter.FamilyViewHolder>() {

    private val items = mutableListOf<MyFamily>()

    fun submitList(newItems: List<MyFamily>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    inner class FamilyViewHolder(
        private val binding: ItemFamilyCardBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        private val Int.dp: Int
            get() = (this * binding.root.context.resources.displayMetrics.density).toInt()

        fun bind(family: MyFamily) {
            binding.tvFamilyName.text = family.name
            binding.tvMemberCount.text = "${family.members.size} members"

            binding.ivFamilyIcon.load(family.iconUrl) {
                crossfade(true)
            }

            val iconBgColor = AVATAR_COLORS[abs(family.id) % AVATAR_COLORS.size]
            binding.cardFamilyIcon.setCardBackgroundColor(Color.parseColor(iconBgColor))

            renderAvatars(binding.root.context, family.members)

            binding.root.setOnClickListener { onItemClick(family) }
        }

        private fun renderAvatars(context: Context, members: List<MemberFull>) {
            binding.avatarContainer.removeAllViews()
            val maxVisible = 3

            members.take(maxVisible).forEachIndexed { index, member ->
                val initial = member.fullName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
                val color = AVATAR_COLORS[abs(member.id) % AVATAR_COLORS.size]

                val card = MaterialCardView(context).apply {
                    radius = 13.dp.toFloat()
                    cardElevation = 0f
                    strokeColor = Color.WHITE
                    strokeWidth = 2.dp
                    setCardBackgroundColor(Color.parseColor(color))
                    layoutParams = ViewGroup.MarginLayoutParams(26.dp, 26.dp).apply {
                        marginStart = if (index == 0) 0 else (-6).dp
                    }
                }

                val tv = TextView(context).apply {
                    text = initial
                    textSize = 10f
                    setTextColor(Color.WHITE)
                    gravity = Gravity.CENTER
                    layoutParams = FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                    )
                }

                card.addView(tv)
                binding.avatarContainer.addView(card)
            }

            if (members.size > maxVisible) {
                val extra = members.size - maxVisible
                val badge = MaterialCardView(context).apply {
                    radius = 13.dp.toFloat()
                    cardElevation = 0f
                    strokeColor = Color.WHITE
                    strokeWidth = 2.dp
                    setCardBackgroundColor(Color.parseColor("#BDBDBD"))
                    layoutParams = ViewGroup.MarginLayoutParams(26.dp, 26.dp).apply {
                        marginStart = (-6).dp
                    }
                }
                val tv = TextView(context).apply {
                    text = "+$extra"
                    textSize = 9f
                    setTextColor(Color.WHITE)
                    gravity = Gravity.CENTER
                    layoutParams = FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                    )
                }
                badge.addView(tv)
                binding.avatarContainer.addView(badge)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        FamilyViewHolder(
            ItemFamilyCardBinding.inflate(
                LayoutInflater.from(parent.context), parent, false
            )
        )

    override fun onBindViewHolder(holder: FamilyViewHolder, position: Int) =
        holder.bind(items[position])

    override fun getItemCount() = items.size
}