package com.yourapp.nimons360

import android.graphics.Color
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavOptions
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.yourapp.nimons360.databinding.ActivityMainBinding
import com.yourapp.nimons360.ui.NoNetworkBottomSheet
import com.yourapp.nimons360.utils.AuthEventBus
import com.yourapp.nimons360.utils.NetworkMonitor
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

        val noHeaderAndNav = setOf(R.id.loginFragment)
        val noBottomNav = setOf(R.id.familyDetailFragment, R.id.createFamilyFragment)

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

        lifecycleScope.launch {
            NetworkMonitor.observe(applicationContext).collect { isConnected ->
                val sheet = supportFragmentManager.findFragmentByTag(NoNetworkBottomSheet.TAG)
                if (!isConnected && sheet == null) {
                    NoNetworkBottomSheet().show(supportFragmentManager, NoNetworkBottomSheet.TAG)
                } else if (isConnected && sheet != null) {
                    (sheet as NoNetworkBottomSheet).dismiss()
                }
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
        binding.header.btnHeaderBack.visibility = if (showBack) View.VISIBLE else View.GONE
        if (showBack) {
            binding.header.btnHeaderBack.setOnClickListener { onBackClick?.invoke() }
        }
        binding.header.btnHeaderAction.visibility = if (showButton) View.VISIBLE else View.GONE
        if (showButton) {
            binding.header.btnHeaderAction.text = buttonText
            binding.header.btnHeaderAction.setOnClickListener { onButtonClick?.invoke() }
        }
    }

    fun setHeaderAvatar(initial: String, colorHex: String, onClick: () -> Unit) {
        binding.header.btnHeaderAction.apply {
            visibility = View.VISIBLE
            text = initial
            backgroundTintList = android.content.res.ColorStateList.valueOf(Color.parseColor(colorHex))
            setTextColor(Color.WHITE)
            stateListAnimator = null
            elevation = 0f
            setOnClickListener { onClick() }
        }
    }

    fun navigateToLogin() {
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHostFragment.navController
        val options = NavOptions.Builder()
            .setPopUpTo(navController.graph.id, true)
            .build()
        navController.navigate(resId = R.id.loginFragment, args = null, navOptions = options)
    }
}