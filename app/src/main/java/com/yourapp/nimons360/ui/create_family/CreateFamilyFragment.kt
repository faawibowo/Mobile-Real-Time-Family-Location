package com.yourapp.nimons360.ui.create_family

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.yourapp.nimons360.MainActivity
import com.yourapp.nimons360.databinding.FragmentCreateFamilyBinding

class CreateFamilyFragment : Fragment() {

    private var _binding: FragmentCreateFamilyBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCreateFamilyBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        (requireActivity() as MainActivity).setHeader(title = "Create Family", isBold = true)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}