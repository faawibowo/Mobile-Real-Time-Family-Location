package com.yourapp.nimons360.ui.family_detail

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.yourapp.nimons360.databinding.ItemMemberBinding
import com.yourapp.nimons360.data.model.MemberBasic

class MemberAdapter(
    private val currentUserEmail: String?,
    // callback yang dipanggil kalau user klik badge LIVE - dikasih channel name-nya buat join stream
    private val onWatchLive: (channelName: String) -> Unit = {}
) : RecyclerView.Adapter<MemberAdapter.ViewHolder>() {

    private val members = mutableListOf<MemberBasic>()

    // map dari email ke channel name untuk member yang lagi live
    // diupdate dari FamilyDetailFragment setiap kali viewModel.liveStreamingMap berubah
    private var liveChannelMap: Map<String, String> = emptyMap()

    // Warna avatar bergiliran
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

    // dipanggil dari FamilyDetailFragment tiap kali ada update siapa yang lagi live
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
            // Avatar letter
            val letter = member.fullName.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
            binding.tvAvatarLetter.text = letter

            // Avatar background color
            val color = avatarColors[position % avatarColors.size]
            (binding.avatarContainer.background as? android.graphics.drawable.GradientDrawable)
                ?.setColor(color)
                ?: binding.avatarContainer.setBackgroundColor(color)

            // Name + email
            binding.tvMemberName.text = member.fullName
            binding.tvMemberEmail.text = member.email

            // "You" badge
            val isCurrentUser = !currentUserEmail.isNullOrEmpty() &&
                    member.email.equals(currentUserEmail, ignoreCase = true)
            binding.tvYouBadge.visibility = if (isCurrentUser) View.VISIBLE else View.GONE

            // tampilin badge LIVE kalau orang ini ada di liveChannelMap
            // ga tampilin kalau itu kita sendiri (buat apa nonton stream sendiri)
            val channelName = liveChannelMap[member.email]
            if (channelName != null && !isCurrentUser) {
                binding.liveBadge.visibility = View.VISIBLE
                binding.liveBadge.setOnClickListener {
                    onWatchLive(channelName)
                }
            } else {
                binding.liveBadge.visibility = View.GONE
            }

            // Divider (sembunyikan untuk item terakhir)
            binding.viewDivider.visibility = if (isLast) View.INVISIBLE else View.VISIBLE
        }
    }
}
