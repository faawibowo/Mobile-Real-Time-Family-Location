package com.yourapp.nimons360.ui.family_detail

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.yourapp.nimons360.databinding.ItemMemberBinding
import com.yourapp.nimons360.data.model.MemberBasic

class MemberAdapter(
    private val currentUserEmail: String?,
    // callback fired when user taps the LIVE badge - passes the channel name to join
    private val onWatchLive: (channelName: String) -> Unit = {}
) : RecyclerView.Adapter<MemberAdapter.ViewHolder>() {

    private val members = mutableListOf<MemberBasic>()

    // maps email -> channel name for members who are currently live
    // updated from FamilyDetailFragment whenever viewModel.liveStreamingMap changes
    private var liveChannelMap: Map<String, String> = emptyMap()

    // rotating avatar colors
    private val avatarColors = listOf(
        0xFF1565C0.toInt(),
        0xFFC62828.toInt(),
        0xFF2E7D32.toInt(),
        0xFFE65100.toInt(),
        0xFF4A148C.toInt(),
        0xFF00838F.toInt(),
    )

    fun submitList(newList: List<MemberBasic>) {
        members.clear()
        members.addAll(newList)
        notifyDataSetChanged()
    }

    // called from FamilyDetailFragment whenever there's an update on who's live
    fun updateLiveState(map: Map<String, String>) {
        liveChannelMap = map
        notifyDataSetChanged()
    }

    override fun getItemCount() = members.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemMemberBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val isLast = position == members.size - 1
        holder.bind(members[position], position, isLast)
    }

    inner class ViewHolder(private val binding: ItemMemberBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(member: MemberBasic, position: Int, isLast: Boolean) {
            // avatar letter
            val letter = member.fullName.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
            binding.tvAvatarLetter.text = letter

            // avatar background color
            val color = avatarColors[position % avatarColors.size]
            (binding.avatarContainer.background as? android.graphics.drawable.GradientDrawable)
                ?.setColor(color)
                ?: binding.avatarContainer.setBackgroundColor(color)

            // name + email
            binding.tvMemberName.text = member.fullName
            binding.tvMemberEmail.text = member.email

            // "You" badge
            val isCurrentUser = !currentUserEmail.isNullOrEmpty() &&
                    member.email.equals(currentUserEmail, ignoreCase = true)
            binding.tvYouBadge.visibility = if (isCurrentUser) View.VISIBLE else View.GONE

            // show LIVE badge if this member is in liveChannelMap
            // don't show it for ourselves - no point watching your own stream
            val channelName = liveChannelMap[member.email]
            if (channelName != null && !isCurrentUser) {
                binding.liveBadge.visibility = View.VISIBLE
                binding.liveBadge.setOnClickListener {
                    onWatchLive(channelName)
                }
            } else {
                binding.liveBadge.visibility = View.GONE
            }

            // hide divider for the last item
            binding.viewDivider.visibility = if (isLast) View.INVISIBLE else View.VISIBLE
        }
    }
}
