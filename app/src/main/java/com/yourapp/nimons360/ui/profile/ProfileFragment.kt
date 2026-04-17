package com.yourapp.nimons360.ui.profile

import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.yourapp.nimons360.MainActivity
import com.yourapp.nimons360.databinding.FragmentProfileBinding
import com.yourapp.nimons360.ui.ViewModelFactory
import com.yourapp.nimons360.utils.TokenManager

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ProfileModelView by viewModels {
        ViewModelFactory(TokenManager(requireContext()))
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        (requireActivity() as MainActivity).setHeader(
            title = "Profile",
            isBold = true,
            showBack = true,
            onBackClick = { findNavController().navigateUp() }
        )

        viewModel.fullName.observe(viewLifecycleOwner) { name ->
            binding.tvFullName.text = name
            binding.tvInitial.text = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
        }

        viewModel.email.observe(viewLifecycleOwner) { binding.tvEmail.text = it }

        viewModel.avatarColor.observe(viewLifecycleOwner) { color ->
            binding.cardAvatar.setCardBackgroundColor(Color.parseColor(color))
        }

        viewModel.updateError.observe(viewLifecycleOwner) { error ->
            if (error != null) Toast.makeText(requireContext(), error, Toast.LENGTH_SHORT).show()
        }

        binding.btnEditName.setOnClickListener { showEditNameDialog() }

        binding.logOutBtn.setOnClickListener {
            TokenManager(requireContext()).clearAll()
            (requireActivity() as MainActivity).navigateToLogin()
        }

        viewModel.fetchUserProfile()
    }

    private fun showEditNameDialog() {
        val input = EditText(requireContext()).apply {
            hint = "Full name"
            setText(viewModel.fullName.value)
            setSingleLine()
            setPadding(48, 32, 48, 32)
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Edit Name")
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                val newName = input.text.toString().trim()
                if (newName.isNotBlank()) viewModel.updateFullName(newName)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
