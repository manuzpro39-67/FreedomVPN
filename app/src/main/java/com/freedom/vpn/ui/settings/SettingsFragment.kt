package com.freedom.vpn.ui.settings

import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.freedom.vpn.R
import com.freedom.vpn.data.model.VpnProtocol
import com.freedom.vpn.databinding.FragmentSettingsBinding
import com.freedom.vpn.ui.adapter.AppAdapter
import com.freedom.vpn.ui.adapter.ServerAdapter
import com.freedom.vpn.util.TrafficFormatter
import com.freedom.vpn.util.showToast

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: SettingsViewModel by viewModels()
    private lateinit var serverAdapter: ServerAdapter
    private lateinit var appAdapter: AppAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupViews()
        observeViewModel()
        viewModel.loadServers()
        viewModel.loadInstalledApps()
    }

    private fun setupViews() {
        serverAdapter = ServerAdapter { server ->
            viewModel.selectServer(server)
        }

        binding.rvServers.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = serverAdapter
        }

        appAdapter = AppAdapter { packageName ->
            viewModel.toggleAppExclusion(packageName)
        }

        binding.rvApps.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = appAdapter
        }

        binding.btnSetLimit.setOnClickListener {
            showTrafficLimitDialog()
        }

        binding.btnChangeSubscription.setOnClickListener {
            showSubscriptionDialog()
        }

        binding.rgProtocol.setOnCheckedChangeListener { _, checkedId ->
            val protocol = when (checkedId) {
                R.id.rbShadowsocks -> VpnProtocol.SHADOWSOCKS
                R.id.rbWireguard -> VpnProtocol.WIREGUARD
                R.id.rbCustomTls -> VpnProtocol.CUSTOM_TLS
                else -> VpnProtocol.SHADOWSOCKS
            }
            viewModel.setProtocol(protocol)
        }

        binding.switchAutoDisconnect.isChecked = viewModel.isAutoDisconnectEnabled()
        binding.switchAutoDisconnect.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setAutoDisconnect(isChecked)
        }

        binding.btnRefreshServers.setOnClickListener {
            viewModel.loadServers()
        }
    }

    private fun observeViewModel() {
        viewModel.servers.observe(viewLifecycleOwner) { servers ->
            serverAdapter.submitList(servers)
            if (servers.isEmpty()) {
                binding.tvNoServers.visibility = View.VISIBLE
                binding.rvServers.visibility = View.GONE
            } else {
                binding.tvNoServers.visibility = View.GONE
                binding.rvServers.visibility = View.VISIBLE
            }
        }

        viewModel.installedApps.observe(viewLifecycleOwner) { apps ->
            appAdapter.submitList(apps)
        }

        viewModel.excludedApps.observe(viewLifecycleOwner) { excluded ->
            appAdapter.setExcludedApps(excluded)
        }

        viewModel.dailyLimit.observe(viewLifecycleOwner) { limitMb ->
            if (limitMb > 0) {
                binding.tvCurrentLimit.text = "Current limit: ${TrafficFormatter.formatBytes(limitMb * 1024 * 1024)}/day"
            } else {
                binding.tvCurrentLimit.text = "No daily limit set"
            }
        }

        viewModel.selectedProtocol.observe(viewLifecycleOwner) { protocol ->
            when (protocol) {
                VpnProtocol.SHADOWSOCKS -> binding.rbShadowsocks.isChecked = true
                VpnProtocol.WIREGUARD -> binding.rbWireguard.isChecked = true
                VpnProtocol.CUSTOM_TLS -> binding.rbCustomTls.isChecked = true
            }
        }

        viewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        }

        viewModel.message.observe(viewLifecycleOwner) { message ->
            message?.let {
                showToast(it)
                viewModel.clearMessage()
            }
        }
    }

    private fun showTrafficLimitDialog() {
        val editText = EditText(requireContext()).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            hint = "Enter daily limit in MB (0 = no limit)"
            val current = viewModel.dailyLimit.value ?: 0
            if (current > 0) setText(current.toString())
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Daily Traffic Limit")
            .setView(editText)
            .setPositiveButton("Set") { _, _ ->
                val limitMb = editText.text.toString().toLongOrNull() ?: 0L
                viewModel.setDailyLimit(limitMb)
            }
            .setNegativeButton("Cancel", null)
            .setNeutralButton("Remove Limit") { _, _ ->
                viewModel.setDailyLimit(0L)
            }
            .show()
    }

    private fun showSubscriptionDialog() {
        val editText = EditText(requireContext()).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            hint = "Enter subscription URL"
            setText(viewModel.subscriptionUrl.value)
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Subscription URL")
            .setView(editText)
            .setPositiveButton("Save") { _, _ ->
                val url = editText.text.toString().trim()
                if (url.isNotEmpty()) {
                    viewModel.setSubscriptionUrl(url)
                    viewModel.loadServers()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
