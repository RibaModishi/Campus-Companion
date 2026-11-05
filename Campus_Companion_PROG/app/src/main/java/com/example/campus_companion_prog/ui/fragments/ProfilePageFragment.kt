package com.example.campus_companion_prog.ui.fragments

import android.content.Intent
import android.text.InputType
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.campus_companion_prog.R
import com.example.campus_companion_prog.data.AuthRepository
import com.example.campus_companion_prog.data.CampusRepository
import com.example.campus_companion_prog.databinding.FragmentProfilepageBinding
import com.example.campus_companion_prog.ui.activities.LaunchActivity
import com.example.campus_companion_prog.ui.activities.MainActivity
import com.example.campus_companion_prog.ui.activities.SettingsActivity
import kotlinx.coroutines.launch

class ProfilePageFragment : Fragment() {

    private var _binding: FragmentProfilepageBinding? = null
    private val binding get() = _binding!!
    private val authRepository = AuthRepository()
    private val campusRepository = CampusRepository()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfilepageBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnBack.setOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }

        binding.btnSettings.setOnClickListener {
            val intent = Intent(requireContext(), SettingsActivity::class.java)
            startActivity(intent)
        }

        binding.btnEditAvatar.setOnClickListener { showPhotoNotice() }
        binding.menuEditProfile.setOnClickListener { editDisplayName() }

        binding.menuSavedItems.setOnClickListener {
            (activity as? MainActivity)?.navigateToTab(R.id.nav_saved)
        }

        binding.menuNotifications.setOnClickListener {
            (activity as? MainActivity)?.navigateToTab(R.id.nav_alerts)
        }

        binding.menuChangePhoto.setOnClickListener { showPhotoNotice() }

        binding.menuLogout.setOnClickListener { logOut() }

        loadProfile()
    }

    private fun loadProfile() {
        binding.tvStatSavedCount.text = "0"
        binding.tvStatViewedCount.text = "0"
        binding.tvStatNotifsCount.text = "0"
        binding.tvUserName.text = authRepository.currentUser?.displayName
            ?.takeIf { it.isNotBlank() } ?: getString(R.string.student)
        binding.tvUserEmail.text = authRepository.currentUser?.email.orEmpty()
        binding.tvUserInitials.text = initialsFor(binding.tvUserName.text.toString())

        viewLifecycleOwner.lifecycleScope.launch {
            authRepository.getProfile().onSuccess { profile ->
                binding.tvUserName.text = profile.name
                binding.tvUserEmail.text = profile.email
                binding.tvUserInitials.text = initialsFor(profile.name)
            }
            campusRepository.getFavourites().onSuccess { favourites ->
                binding.tvStatSavedCount.text = favourites.orEmpty().size.toString()
            }
        }
    }

    private fun editDisplayName() {
        val input = EditText(requireContext()).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS
            setText(binding.tvUserName.text)
            setSelection(text.length)
            hint = getString(R.string.full_name)
        }
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.edit_profile_name)
            .setView(input)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.save) { _, _ ->
                val newName = input.text?.toString().orEmpty()
                viewLifecycleOwner.lifecycleScope.launch {
                    authRepository.updateDisplayName(newName)
                        .onSuccess { profile ->
                            binding.tvUserName.text = profile.name
                            binding.tvUserInitials.text = initialsFor(profile.name)
                            Toast.makeText(requireContext(), getString(R.string.profile_updated), Toast.LENGTH_SHORT).show()
                        }
                        .onFailure { error ->
                            Toast.makeText(requireContext(), error.message ?: getString(R.string.could_not_save), Toast.LENGTH_LONG).show()
                        }
                }
            }
            .show()
    }

    private fun showPhotoNotice() {
        Toast.makeText(requireContext(), getString(R.string.profile_photo_later), Toast.LENGTH_LONG).show()
    }

    private fun logOut() {
        authRepository.signOut()
        startActivity(Intent(requireContext(), LaunchActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        activity?.finish()
    }

    private fun initialsFor(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return when {
            parts.size > 1 -> "${parts.first().first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
            parts.isNotEmpty() -> parts.first().take(2).uppercase()
            else -> "?"
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
