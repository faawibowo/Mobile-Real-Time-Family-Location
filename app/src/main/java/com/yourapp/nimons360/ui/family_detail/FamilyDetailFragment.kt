package com.yourapp.nimons360.ui.family_detail

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.yourapp.nimons360.MainActivity
import com.yourapp.nimons360.databinding.FragmentFamilyDetailBinding

class FamilyDetailFragment : Fragment() {

    private var _binding: FragmentFamilyDetailBinding? = null
    private val binding get() = _binding!!

    private val familyId: Int by lazy {
        requireArguments().getInt("familyId")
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
        (requireActivity() as MainActivity).setHeader(title = "Family Detail", isBold = true)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
