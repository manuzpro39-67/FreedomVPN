package com.freedom.vpn.ui.home

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.net.VpnService
import android.os.Bundle
import android.os.IBinder
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.freedom.vpn.R
import com.freedom.vpn.data.model.ConnectionState
import com.freedom.vpn.databinding.FragmentHomeBinding
import com.freedom.vpn.service.FreedomVpnService
import com.freedom.vpn.util.TrafficFormatter
import com.freedom.vpn.util.showToast
import com.google.gson.Gson

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private val viewModel: HomeViewModel by activityViewModels()
    private var vpnService: FreedomVpnService? = null
    private var isBound = false
    private var pulseAnimator: ObjectAnimator? = null

    private val vpnPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            startVpnConnection()
        } else {
            showToast("VPN permission denied")
        }
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as FreedomVpnService.LocalBinder
            vpnService = binder.getService()
            isBound = true
            vpnService?.setConnectionListener { info ->
                viewModel.updateConnectionInfo(info)
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            vpnService = null
            isBound = false
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupViews()
        observeViewModel()
    }

    private fun setupViews() {
        binding.btnConnect.setOnClickListener {
            val currentState = viewModel.connectionInfo.value?.state ?: ConnectionState.DISCONNECTED
            when (currentState) {
                ConnectionState.DISCONNECTED, ConnectionState.ERROR -> requestVpnPermission()
                ConnectionState.CONNECTED -> disconnectVpn()
                else -> { /* Ignore while transitioning */ }
            }
        }

        binding.btnRefresh.setOnClickListener {
            viewModel.loadSubscription()
        }
    }

    private fun observeViewModel() {
        viewModel.connectionInfo.observe(viewLifecycleOwner) { info ->
            updateUI(info)
        }

        viewModel.selectedServer.observe(viewLifecycleOwner) { server ->
            binding.tvServerName.text = server?.name ?: "No server selected"
            binding.tvProtocol.text = server?.protocol?.displayName ?: ""
        }

        viewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        }

        viewModel.error.observe(viewLifecycleOwner) { error ->
            if (error != null) {
                binding.tvError.text = error
                binding.tvError.visibility = View.VISIBLE
            } else {
                binding.tvError.visibility = View.GONE
            }
        }

        viewModel.todayTrafficRecord.observe(viewLifecycleOwner) { record ->
            val todayBytes = record?.totalBytes ?: 0L
            binding.tvTodayTraffic.text = TrafficFormatter.formatBytes(todayBytes)

            val limitMb = viewModel.getTrafficLimit()
            if (limitMb > 0) {
                val limitBytes = limitMb * 1024 * 1024
                binding.tvTrafficLimit.text = "Limit: ${TrafficFormatter.formatBytes(limitBytes)}"
                binding.progressTraffic.max = 100
                binding.progressTraffic.progress =
                    ((todayBytes.toDouble() / limitBytes) * 100).toInt().coerceIn(0, 100)
                binding.progressTraffic.visibility = View.VISIBLE
                binding.tvTrafficLimit.visibility = View.VISIBLE
            } else {
                binding.progressTraffic.visibility = View.GONE
                binding.tvTrafficLimit.visibility = View.GONE
            }
        }

        viewModel.subscriptionData.observe(viewLifecycleOwner) { data ->
            if (data != null && data.totalTrafficBytes > 0) {
                val remaining = (data.totalTrafficBytes - data.usedTrafficBytes).coerceAtLeast(0)
                binding.tvRemainingTraffic.text = "Remaining: ${TrafficFormatter.formatBytes(remaining)}"
                binding.tvRemainingTraffic.visibility = View.VISIBLE
            } else {
                binding.tvRemainingTraffic.visibility = View.GONE
            }
        }
    }

    private fun updateUI(info: com.freedom.vpn.data.model.ConnectionInfo) {
        when (info.state) {
            ConnectionState.DISCONNECTED -> {
                binding.btnConnect.setBackgroundResource(R.drawable.bg_connect_button)
                binding.tvStatus.text = "Disconnected"
                binding.tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_disconnected))
                binding.tvTimer.text = "00:00:00"
                binding.tvDownloadSpeed.text = "0 B/s"
                binding.tvUploadSpeed.text = "0 B/s"
                binding.tvSessionTraffic.text = "0 B"
                binding.btnConnect.text = "CONNECT"
                binding.btnConnect.isEnabled = true
                stopPulseAnimation()
            }
            ConnectionState.CONNECTING -> {
                binding.tvStatus.text = "Connecting..."
                binding.tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_connecting))
                binding.btnConnect.text = "CONNECTING"
                binding.btnConnect.isEnabled = false
                startPulseAnimation()
            }
            ConnectionState.CONNECTED -> {
                binding.btnConnect.setBackgroundResource(R.drawable.bg_disconnect_button)
                binding.tvStatus.text = "Connected"
                binding.tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_connected))
                binding.tvTimer.text = TrafficFormatter.formatDuration(info.sessionDurationSeconds)
                binding.tvDownloadSpeed.text = TrafficFormatter.formatSpeed(info.downloadSpeed)
                binding.tvUploadSpeed.text = TrafficFormatter.formatSpeed(info.uploadSpeed)
                binding.tvSessionTraffic.text = TrafficFormatter.formatBytes(info.sessionTrafficBytes)
                binding.btnConnect.text = "DISCONNECT"
                binding.btnConnect.isEnabled = true
                stopPulseAnimation()
            }
            ConnectionState.DISCONNECTING -> {
                binding.tvStatus.text = "Disconnecting..."
                binding.btnConnect.isEnabled = false
            }
            ConnectionState.ERROR -> {
                binding.tvStatus.text = "Error"
                binding.tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_error))
                binding.btnConnect.text = "RECONNECT"
                binding.btnConnect.isEnabled = true
                stopPulseAnimation()
                info.errorMessage?.let { showToast(it) }
            }
        }
    }

    private fun requestVpnPermission() {
        val vpnIntent = VpnService.prepare(requireContext())
        if (vpnIntent != null) {
            vpnPermissionLauncher.launch(vpnIntent)
        } else {
            startVpnConnection()
        }
    }

    private fun startVpnConnection() {
        val server = viewModel.selectedServer.value
        if (server == null) {
            showToast("No server selected. Please refresh subscription.")
            return
        }

        val serverJson = Gson().toJson(server)

        val intent = Intent(requireContext(), FreedomVpnService::class.java).apply {
            action = FreedomVpnService.ACTION_CONNECT
            putExtra(FreedomVpnService.EXTRA_SERVER_CONFIG, serverJson)
        }

        ContextCompat.startForegroundService(requireContext(), intent)

        Intent(requireContext(), FreedomVpnService::class.java).also {
            requireContext().bindService(it, serviceConnection, Context.BIND_AUTO_CREATE)
        }
    }

    private fun disconnectVpn() {
        vpnService?.disconnect()
        viewModel.refreshTodayTraffic()
    }

    private fun startPulseAnimation() {
        pulseAnimator = ObjectAnimator.ofFloat(binding.btnConnect, "alpha", 1f, 0.5f).apply {
            duration = 800
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator()
            start()
        }
    }

    private fun stopPulseAnimation() {
        pulseAnimator?.cancel()
        binding.btnConnect.alpha = 1f
    }

    override fun onStart() {
        super.onStart()
        Intent(requireContext(), FreedomVpnService::class.java).also { intent ->
            try {
                requireContext().bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
            } catch (_: Exception) {
                // Service not started yet
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (isBound) {
            vpnService?.setConnectionListener(null)
            requireContext().unbindService(serviceConnection)
            isBound = false
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        stopPulseAnimation()
        _binding = null
    }
}
