package com.example.campus_companion_prog.ui.activities

import android.os.Bundle
import com.example.campus_companion_prog.databinding.ActivityDashboardBinding

class DashboardActivity : LocalizedActivity() {

    private lateinit var binding: ActivityDashboardBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ensureSystemNavigationVisible()
    }
}