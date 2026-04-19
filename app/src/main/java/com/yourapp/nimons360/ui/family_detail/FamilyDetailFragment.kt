package com.yourapp.nimons360.ui.family_detail

import android.Manifest
import android.app.Dialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.text.Spannable
import android.text.SpannableString
import android.text.style.StyleSpan
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import coil.load
import coil.transform.RoundedCornersTransformation
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.yourapp.nimons360.MainActivity
import com.yourapp.nimons360.R
import com.yourapp.nimons360.data.model.FamilyDetail
import com.yourapp.nimons360.databinding.FragmentFamilyDetailBinding
import com.yourapp.nimons360.ui.ViewModelFactory
import com.yourapp.nimons360.ui.livestream.LivestreamActivity
import com.yourapp.nimons360.utils.TokenManager
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class FamilyDetailFragment : Fragment() {

    private var _binding: FragmentFamilyDetailBinding? = null
    private val binding get() = _binding!!

    private val familyId: Int by lazy { requireArguments().getInt("familyId") }

    private val viewModel: FamilyDetailViewModel by viewModels {
        ViewModelFactory(TokenManager(requireContext()))
    }

    private lateinit var memberAdapter: MemberAdapter

    private var joinDialog: Dialog? = null
    private var joinTilCode: TextInputLayout? = null
    private var joinBtnJoin: MaterialButton? = null

    // launcher buat minta izin kamera + mikrofon sebelum mulai stream
    private val streamPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.CAMERA] == true &&
                perms[Manifest.permission.RECORD_AUDIO] == true
        if (granted) {
            launchBroadcast()
        } else {
            Toast.makeText(requireContext(), "Butuh izin kamera dan mikrofon buat live", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFamilyDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        // set back button immediately so it works even before data loads
        (requireActivity() as MainActivity).setHeader(
            title = "",
            isBold = true,
            showBack = true,
            onBackClick = { findNavController().popBackStack() }
        )
        setupRecyclerView()
        observeViewModel()
        viewModel.loadDetail(familyId)
    }

    private fun setupRecyclerView() {
        // kasih callback ke adapter - kalau user klik badge LIVE maka langsung buka stream-nya
        memberAdapter = MemberAdapter(
            currentUserEmail = null,
            onWatchLive = { channelName -> launchWatchStream(channelName) }
        )
        binding.rvMembers.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = memberAdapter
            isNestedScrollingEnabled = false
        }
    }

    private fun observeViewModel() {
        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
            binding.scrollContent.visibility = if (loading) View.GONE else View.VISIBLE
        }

        viewModel.errorMessage.observe(viewLifecycleOwner) { msg ->
            if (msg != null) Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show()
        }

        viewModel.currentUserEmail.observe(viewLifecycleOwner) { email ->
            // rebuild adapter dengan email yang bener buat badge "You"
            // jangan lupa kasih lagi callback dan live state supaya ga hilang
            memberAdapter = MemberAdapter(
                currentUserEmail = email,
                onWatchLive = { channelName -> launchWatchStream(channelName) }
            )
            binding.rvMembers.adapter = memberAdapter
            viewModel.familyDetail.value?.members?.let { memberAdapter.submitList(it) }
            viewModel.liveStreamingMap.value?.let { memberAdapter.updateLiveState(it) }
        }

        viewModel.familyDetail.observe(viewLifecycleOwner) { detail ->
            if (detail == null) return@observe
            (requireActivity() as MainActivity).setHeader(
                title = detail.name,
                isBold = true,
                showBack = true,
                onBackClick = { findNavController().popBackStack() }
            )

            binding.ivFamilyIcon.load(detail.iconUrl) {
                crossfade(true)
                transformations(RoundedCornersTransformation(12f))
            }

            binding.tvFamilyName.text = detail.name
            binding.tvFamilyMeta.text =
                "${detail.members.size} members · Created ${formatCreatedAt(detail.createdAt)}"
            if (detail.isMember) renderAsMember(detail) else renderAsNonMember(detail)
        }

        // setiap ada update siapa yang lagi live, langsung update adapter
        viewModel.liveStreamingMap.observe(viewLifecycleOwner) { liveMap ->
            memberAdapter.updateLiveState(liveMap)
        }

        // Join events
        viewModel.joinSuccess.observe(viewLifecycleOwner) { success ->
            if (!success) return@observe
            viewModel.joinSuccess.value = false
            joinDialog?.dismiss()
            joinDialog = null
            joinTilCode = null
            joinBtnJoin = null
            Toast.makeText(requireContext(), "Berhasil bergabung!", Toast.LENGTH_SHORT).show()
        }

        viewModel.joinError.observe(viewLifecycleOwner) { err ->
            if (err == null) return@observe
            viewModel.joinError.value = null

            if (joinDialog?.isShowing == true) {
                joinTilCode?.error = "Wrong Family Code!"
                joinBtnJoin?.isEnabled = true
                joinBtnJoin?.text = "Join"
            } else {
                Toast.makeText(requireContext(), err, Toast.LENGTH_LONG).show()
            }
        }

        // Leave events
        viewModel.leaveSuccess.observe(viewLifecycleOwner) { success ->
            if (!success) return@observe
            viewModel.leaveSuccess.value = false
            Toast.makeText(requireContext(), "Keluar dari family", Toast.LENGTH_SHORT).show()
            findNavController().popBackStack()
        }

        viewModel.leaveError.observe(viewLifecycleOwner) { err ->
            if (err == null) return@observe
            viewModel.leaveError.value = null
            Toast.makeText(requireContext(), err, Toast.LENGTH_LONG).show()
        }
    }

    // Render state: sudah member
    private fun renderAsMember(detail: FamilyDetail) {
        binding.badgeNotMember.visibility = View.GONE
        binding.sectionFamilyCode.visibility = View.VISIBLE
        binding.tvFamilyCode.text = detail.familyCode ?: "-"
        binding.btnCopyCode.setOnClickListener {
            val code = detail.familyCode ?: return@setOnClickListener
            val cb = requireContext()
                .getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cb.setPrimaryClip(ClipData.newPlainText("Family Code", code))
            Toast.makeText(requireContext(), "Kode disalin!", Toast.LENGTH_SHORT).show()
        }
        binding.rvMembers.visibility = View.VISIBLE
        binding.placeholderMembers.visibility = View.GONE
        memberAdapter.submitList(detail.members)
        binding.btnLeaveFamily.visibility = View.VISIBLE
        binding.btnLeaveFamily.setOnClickListener { showLeaveDialog(detail.id, detail.name) }
        binding.sectionJoin.visibility = View.GONE

        // tampilkan tombol go live karena kita udah jadi member
        binding.btnGoLive.visibility = View.VISIBLE
        binding.btnGoLive.setOnClickListener {
            streamPermissionLauncher.launch(
                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
            )
        }
    }

    // Render state: belum member
    private fun renderAsNonMember(detail: FamilyDetail) {
        binding.badgeNotMember.visibility = View.VISIBLE
        binding.sectionFamilyCode.visibility = View.GONE
        binding.rvMembers.visibility = View.GONE
        binding.placeholderMembers.visibility = View.VISIBLE
        binding.sectionJoin.visibility = View.VISIBLE
        binding.btnJoinFamily.setOnClickListener { showJoinDialog(detail.id) }
        binding.btnLeaveFamily.visibility = View.GONE
        // sembunyiin go live kalau bukan member
        binding.btnGoLive.visibility = View.GONE
    }

    // buka LivestreamActivity sebagai broadcaster
    private fun launchBroadcast() {
        val channelName = viewModel.getMyStreamChannelName()
        val intent = Intent(requireContext(), LivestreamActivity::class.java).apply {
            putExtra(LivestreamActivity.EXTRA_ROLE, LivestreamActivity.ROLE_BROADCASTER)
            putExtra(LivestreamActivity.EXTRA_CHANNEL, channelName)
        }
        startActivity(intent)
    }

    // buka LivestreamActivity sebagai penonton
    private fun launchWatchStream(channelName: String) {
        val intent = Intent(requireContext(), LivestreamActivity::class.java).apply {
            putExtra(LivestreamActivity.EXTRA_ROLE, LivestreamActivity.ROLE_AUDIENCE)
            putExtra(LivestreamActivity.EXTRA_CHANNEL, channelName)
        }
        startActivity(intent)
    }

    // Dialog Join
    private fun showJoinDialog(familyId: Int) {
        val dialog = Dialog(requireContext())
        dialog.setContentView(R.layout.dialog_join_family)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.88).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT
        )
        dialog.setCancelable(true)

        val etCode = dialog.findViewById<TextInputEditText>(R.id.etFamilyCode)
        val tilCode = dialog.findViewById<TextInputLayout>(R.id.tilFamilyCode)
        val btnCancel = dialog.findViewById<MaterialButton>(R.id.btnCancel)
        val btnJoin = dialog.findViewById<MaterialButton>(R.id.btnJoin)

        // Simpan referensi agar observer bisa akses
        joinDialog = dialog
        joinTilCode = tilCode
        joinBtnJoin = btnJoin

        // Reset error saat user mulai mengetik ulang
        etCode?.setOnFocusChangeListener { _, _ -> tilCode?.error = null }
        etCode?.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {
                if (!tilCode?.error.isNullOrEmpty()) tilCode?.error = null
            }
        })

        btnCancel.setOnClickListener {
            dialog.dismiss()
            joinDialog = null
            joinTilCode = null
            joinBtnJoin = null
        }

        btnJoin.setOnClickListener {
            val code = etCode?.text?.toString()?.trim() ?: ""
            if (code.length != 6) {
                tilCode?.error = "Wrong Family Code!"
                return@setOnClickListener
            }
            tilCode?.error = null
            btnJoin.isEnabled = false
            btnJoin.text = "Joining..."
            viewModel.joinFamily(familyId, code)
        }

        dialog.setOnDismissListener {
            if (joinDialog == dialog) {
                joinDialog = null
                joinTilCode = null
                joinBtnJoin = null
            }
        }

        dialog.show()
    }

    // Dialog Leave
    private fun showLeaveDialog(familyId: Int, familyName: String) {
        val dialog = Dialog(requireContext())
        dialog.setContentView(R.layout.dialog_leave_family)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.88).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT
        )

        val tvMessage = dialog.findViewById<TextView>(R.id.tvLeaveMessage)
        val fullText = "Are you sure you want to leave $familyName?"
        val spannable = SpannableString(fullText)
        val start = fullText.indexOf(familyName)
        spannable.setSpan(
            StyleSpan(Typeface.BOLD),
            start, start + familyName.length,
            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        tvMessage.text = spannable

        val btnCancel = dialog.findViewById<MaterialButton>(R.id.btnCancel)
        val btnLeave = dialog.findViewById<MaterialButton>(R.id.btnLeave)

        btnCancel.setOnClickListener { dialog.dismiss() }
        btnLeave.setOnClickListener {
            dialog.dismiss()
            viewModel.leaveFamily(familyId)
        }

        dialog.show()
    }

    private fun formatCreatedAt(createdAt: String): String {
        return try {
            val odt = OffsetDateTime.parse(createdAt)
            odt.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH))
        } catch (e: Exception) {
            createdAt
        }
    }

    override fun onDestroyView() {
        joinDialog?.dismiss()
        joinDialog = null
        super.onDestroyView()
        _binding = null
    }
}
