package com.yourapp.nimons360.ui.create_family

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import coil.load
import coil.transform.RoundedCornersTransformation
import com.yourapp.nimons360.R
import com.yourapp.nimons360.databinding.FragmentCreateFamilyBinding
import com.yourapp.nimons360.ui.ViewModelFactory
import com.yourapp.nimons360.utils.TokenManager

class CreateFamilyFragment : Fragment() {

    private var _binding: FragmentCreateFamilyBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CreateFamilyViewModel by viewModels {
        ViewModelFactory(TokenManager(requireContext()))
    }

    private lateinit var iconAdapter: IconAdapter

    // Default icon pertama
    private val defaultIconUrl = "https://mad.labpro.hmif.dev/assets/family_icon_1.png"

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCreateFamilyBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupIconGrid()
        setupButtons()
        observeViewModel()

        // Set preview icon awal
        updatePreviewIcon(defaultIconUrl)
    }

    private fun setupIconGrid() {
        iconAdapter = IconAdapter { selectedUrl ->
            iconAdapter.setSelected(selectedUrl)
            updatePreviewIcon(selectedUrl)
        }

        binding.rvIcons.apply {
            layoutManager = GridLayoutManager(requireContext(), 4)
            adapter = iconAdapter
            isNestedScrollingEnabled = false
        }
    }

    private fun setupButtons() {
        // Cancel/back
        binding.btnCancel.setOnClickListener {
            findNavController().popBackStack()
        }

        // Create, validate + call API
        binding.btnCreate.setOnClickListener {
            val name = binding.etFamilyName.text?.toString()?.trim() ?: ""
            if (name.isBlank()) {
                binding.tilFamilyName.error = "Nama family tidak boleh kosong"
                return@setOnClickListener
            }
            binding.tilFamilyName.error = null
            viewModel.createFamily(name, iconAdapter.getSelectedUrl())
        }

        // Clear error saat user mulai mengetik
        binding.etFamilyName.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {
                if (!binding.tilFamilyName.error.isNullOrEmpty()) {
                    binding.tilFamilyName.error = null
                }
            }
        })
    }

    private fun observeViewModel() {
        // Avatar letter
        viewModel.currentUserLetter.observe(viewLifecycleOwner) { letter ->
            binding.tvAvatarLetter.text = letter
        }

        // Loading
        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
            binding.btnCreate.isEnabled = !loading
            binding.btnCreate.text = if (loading) "Creating..." else "Create"
        }

        // Error
        viewModel.errorMessage.observe(viewLifecycleOwner) { msg ->
            if (msg != null) {
                Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show()
                viewModel.errorMessage.value = null
            }
        }

        // Success, navigate ke FamilyDetail dari family baru
        viewModel.createSuccess.observe(viewLifecycleOwner) { detail ->
            if (detail == null) return@observe
            viewModel.createSuccess.value = null
            Toast.makeText(requireContext(), "Family berhasil dibuat!", Toast.LENGTH_SHORT).show()
            val bundle = bundleOf("familyId" to detail.id)
            val navOptions = androidx.navigation.NavOptions.Builder()
                .setPopUpTo(R.id.familiesFragment, false) 
                .build()
            findNavController().navigate(R.id.familyDetailFragment, bundle, navOptions)
        }
    }

    private fun updatePreviewIcon(iconUrl: String) {
        binding.ivPreviewIcon.load(iconUrl) {
            crossfade(true)
            transformations(RoundedCornersTransformation(8f))
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}