package com.yourapp.nimons360.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.yourapp.nimons360.MainActivity
import com.yourapp.nimons360.R
import com.yourapp.nimons360.databinding.FragmentHomeBinding
import com.yourapp.nimons360.ui.ViewModelFactory
import com.yourapp.nimons360.utils.TokenManager

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private val viewModel: HomeViewModel by viewModels {
        ViewModelFactory(TokenManager(requireContext()))
    }

    private lateinit var myFamiliesAdapter: HomeFamilyCardAdapter
    private lateinit var discoverFamiliesAdapter: DiscoverFamilyAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val mainActivity = requireActivity() as MainActivity
        mainActivity.setHeader(title = "Nimons360", isBold = true)

        viewModel.initials.observe(viewLifecycleOwner) { initial ->
            val color = viewModel.avatarColor.value ?: "#9E9E9E"
            mainActivity.setHeaderAvatar(initial, color) {
                findNavController().navigate(R.id.profileFragment)
            }
        }
        viewModel.avatarColor.observe(viewLifecycleOwner) { color ->
            val initial = viewModel.initials.value ?: ""
            mainActivity.setHeaderAvatar(initial, color) {
                findNavController().navigate(R.id.profileFragment)
            }
        }

        discoverFamiliesAdapter = DiscoverFamilyAdapter { family ->
            findNavController().navigate(
                R.id.familyDetailFragment,
                Bundle().apply { putInt("familyId", family.id)
                }
            )
        }

        binding.rvDiscover.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = discoverFamiliesAdapter
            isNestedScrollingEnabled = false
        }

        viewModel.discoverFamilies.observe(viewLifecycleOwner) { families ->
            discoverFamiliesAdapter.submitList(families)
        }

        myFamiliesAdapter = HomeFamilyCardAdapter { family ->
            findNavController().navigate(
                R.id.familyDetailFragment,
                Bundle().apply { putInt("familyId", family.id) }
            )
        }
        binding.rvMyFamilies.apply {
            layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
            adapter = myFamiliesAdapter
        }


        viewModel.myFamilies.observe(viewLifecycleOwner) { families ->
            myFamiliesAdapter.submitList(families)
            if (families.isEmpty()) {
                binding.rvMyFamilies.visibility = View.GONE
                binding.tvEmptyFamilies.visibility = View.VISIBLE
            } else {
                binding.rvMyFamilies.visibility = View.VISIBLE
                binding.tvEmptyFamilies.visibility = View.GONE
            }
        }

        viewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            if (isLoading) {
                binding.pbMyFamilies.visibility = View.VISIBLE
                binding.rvMyFamilies.visibility = View.GONE
                binding.tvEmptyFamilies.visibility = View.GONE
                binding.pbDiscover.visibility = View.VISIBLE
                binding.cardDiscover.visibility = View.GONE
            } else {
                binding.pbMyFamilies.visibility = View.GONE
                binding.pbDiscover.visibility = View.GONE
                binding.cardDiscover.visibility = View.VISIBLE
            }
        }

        viewModel.fetchMyFamilies()
        viewModel.fetchUserProfile()
        viewModel.fetchDiscoverFamilies()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }


}