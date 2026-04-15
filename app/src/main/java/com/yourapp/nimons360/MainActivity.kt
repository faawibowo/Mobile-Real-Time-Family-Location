package com.yourapp.nimons360

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavOptions
import androidx.navigation.fragment.NavHostFragment
import com.yourapp.nimons360.utils.AuthEventBus
import com.yourapp.nimons360.utils.TokenManager
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val tokenManager = TokenManager(this)

        lifecycleScope.launch {
            AuthEventBus.onUnauthorized.collect {
                navigateToLogin()
            }
        }

        if (!tokenManager.isLoggedIn()) {
            navigateToLogin()
        }
    }

    private fun navigateToLogin() {
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHostFragment.navController
        val options = NavOptions.Builder()
            .setPopUpTo(navController.graph.id, true)
            .build()
        navController.navigate(R.id.loginFragment, null, options)
    }
}