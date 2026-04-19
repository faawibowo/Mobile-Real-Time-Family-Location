package com.yourapp.nimons360.ui.families

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.yourapp.nimons360.R
import com.yourapp.nimons360.databinding.FragmentFamiliesBinding
import com.yourapp.nimons360.ui.families.FamiliesViewModel.Filter
import com.yourapp.nimons360.MainActivity

class FamiliesFragment : Fragment() {

    private var _binding: FragmentFamiliesBinding? = null
    private val binding get() = _binding!!

    private val viewModel: FamiliesViewModel by viewModels()
    private lateinit var pinnedAdapter: FamilyAdapter
    private lateinit var allAdapter: FamilyAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFamiliesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        (requireActivity() as MainActivity).setHeader(
            title = "Families",
            isBold = true,
            showButton = false,
            buttonText = "Profile"
        )
        setupAdapters()
        setupFilter()
        setupSearch()
        setupFab()
        observeViewModel()
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadData()
    }

    private fun setupAdapters() {
        val onItemClick: (Int) -> Unit = { familyId ->
            val bundle = bundleOf("familyId" to familyId)
            findNavController().navigate(R.id.familyDetailFragment, bundle)
        }
        val onPinToggle: (FamilyDisplayItem) -> Unit = { item ->
            viewModel.togglePin(item)
        }

        pinnedAdapter = FamilyAdapter(onItemClick, onPinToggle)
        allAdapter = FamilyAdapter(onItemClick, onPinToggle)

        binding.rvPinned.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = pinnedAdapter
            isNestedScrollingEnabled = false
        }
        binding.rvAll.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = allAdapter
            isNestedScrollingEnabled = false
        }
    }

    private fun setupFilter() {
        setFilterUI(Filter.ALL)

        binding.btnFilterAll.setOnClickListener {
            viewModel.setFilter(Filter.ALL)
            setFilterUI(Filter.ALL)
        }
        binding.btnFilterMyFamilies.setOnClickListener {
            viewModel.setFilter(Filter.MY_FAMILIES)
            setFilterUI(Filter.MY_FAMILIES)
        }
    }

    private fun setFilterUI(active: Filter) {
        val blue = resources.getColor(R.color.fab_blue, null)
        val white = resources.getColor(R.color.white, null)
        val grey = resources.getColor(R.color.pin_inactive, null)
        val textDark = resources.getColor(R.color.text_primary, null)

        if (active == Filter.ALL) {
            binding.btnFilterAll.setBackgroundColor(blue)
            binding.btnFilterAll.setTextColor(white)
            binding.btnFilterMyFamilies.setBackgroundColor(white)
            binding.btnFilterMyFamilies.setTextColor(textDark)
            binding.tvAllSectionLabel.text = "ALL FAMILIES"
        } else {
            binding.btnFilterMyFamilies.setBackgroundColor(blue)
            binding.btnFilterMyFamilies.setTextColor(white)
            binding.btnFilterAll.setBackgroundColor(white)
            binding.btnFilterAll.setTextColor(textDark)
            binding.tvAllSectionLabel.text = "MY FAMILIES"
        }
    }

    private fun setupSearch() {
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                viewModel.setSearchQuery(s?.toString() ?: "")
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun setupFab() {
        binding.fabCreateFamily.setOnClickListener {
            findNavController().navigate(R.id.createFamilyFragment)
        }
    }

    private fun observeViewModel() {
        viewModel.pinnedItems.observe(viewLifecycleOwner) { items ->
            pinnedAdapter.submitList(items)
            binding.sectionPinned.visibility = if (items.isEmpty()) View.GONE else View.VISIBLE
        }

        viewModel.unpinnedItems.observe(viewLifecycleOwner) { items ->
            allAdapter.submitList(items)
            binding.sectionAll.visibility = if (items.isEmpty()) View.GONE else View.VISIBLE
        }

        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        }

        viewModel.errorMessage.observe(viewLifecycleOwner) { msg ->
            binding.tvError.visibility = if (msg != null) View.VISIBLE else View.GONE
            binding.tvError.text = msg
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}