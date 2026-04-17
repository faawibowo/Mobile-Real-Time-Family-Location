package com.yourapp.nimons360

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavOptions
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.yourapp.nimons360.databinding.ActivityMainBinding
import com.yourapp.nimons360.utils.AuthEventBus
import com.yourapp.nimons360.utils.TokenManager
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val tokenManager = TokenManager(this)
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHostFragment.navController

        binding.bottomNav.setupWithNavController(navController)

        val noHeaderAndNav = setOf(R.id.loginFragment, R.id.createFamilyFragment)
        val noBottomNav    = setOf(R.id.familyDetailFragment)

        navController.addOnDestinationChangedListener { _, destination, _ ->
            when (destination.id) {
                in noHeaderAndNav -> {
                    binding.header.root.visibility = View.GONE
                    binding.bottomNav.visibility = View.GONE
                }
                in noBottomNav -> {
                    binding.header.root.visibility = View.VISIBLE
                    binding.bottomNav.visibility = View.GONE
                }
                else -> {
                    binding.header.root.visibility = View.VISIBLE
                    binding.bottomNav.visibility = View.VISIBLE
                }
            }
        }

        lifecycleScope.launch {
            AuthEventBus.onUnauthorized.collect {
                navigateToLogin()
            }
        }

        if (!tokenManager.isLoggedIn()) {
            navigateToLogin()
        }
    }

    fun setHeader(
        title: String,
        isBold: Boolean = false,
        showBack: Boolean = false,
        onBackClick: (() -> Unit)? = null,
        showButton: Boolean = false,
        buttonText: String = "",
        onButtonClick: (() -> Unit)? = null
    ) {
        binding.header.tvHeaderTitle.text = title
        binding.header.tvHeaderTitle.setTypeface(
            null,
            if (isBold) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL
        )

        if (showBack) {
            binding.header.btnBack.visibility = View.VISIBLE
            binding.header.btnBack.setOnClickListener { onBackClick?.invoke() }
        } else {
            binding.header.btnBack.visibility = View.GONE
        }

        binding.header.btnHeaderAction.visibility = if (showButton) View.VISIBLE else View.GONE
        if (showButton) {
            binding.header.btnHeaderAction.text = buttonText
            binding.header.btnHeaderAction.setOnClickListener { onButtonClick?.invoke() }
        }
}

    private fun navigateToLogin() {
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHostFragment.navController
        val options = NavOptions.Builder()
            .setPopUpTo(navController.graph.id, true)
            .build()
        navController.navigate(resId = R.id.loginFragment, args = null, navOptions = options)
    }
}