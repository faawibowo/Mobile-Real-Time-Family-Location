package com.yourapp.nimons360.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.yourapp.nimons360.databinding.BottomSheetNoNetworkBinding

class NoNetworkBottomSheet : BottomSheetDialogFragment() {

    private var _binding: BottomSheetNoNetworkBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetNoNetworkBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        isCancelable = false
        binding.btnRetry.setOnClickListener {
            // Dismissal is handled by MainActivity when network is restored.
            // Tapping Retry gives visual feedback but does nothing else.
            binding.btnRetry.isEnabled = false
            binding.btnRetry.text = "Checking…"
            view.postDelayed({
                if (isAdded) {
                    binding.btnRetry.isEnabled = true
                    binding.btnRetry.text = "Retry"
                }
            }, 2000)
        }
    }

    override fun onStart() {
        super.onStart()
        val dialog = dialog as? BottomSheetDialog
        dialog?.let {
            val sheet = it.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
            sheet?.let { s ->
                val behavior = BottomSheetBehavior.from(s)
                behavior.state = BottomSheetBehavior.STATE_EXPANDED
                behavior.skipCollapsed = true
                behavior.isDraggable = false
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val TAG = "NoNetworkBottomSheet"
    }
}