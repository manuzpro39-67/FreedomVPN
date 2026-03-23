package com.freedom.vpn.ui.about

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.freedom.vpn.databinding.FragmentAboutBinding

class AboutFragment : Fragment() {

    private var _binding: FragmentAboutBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAboutBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.tvVersion.text = "Version ${getAppVersion()}"

        binding.tvDisclaimer.text = buildString {
            appendLine("All data is encrypted locally, logs are not transmitted to third parties.")
            appendLine()
            appendLine("Servers are used exclusively for optimizing data transfer speed.")
            appendLine()
            appendLine("This application is designed for accelerating file downloads (photos/videos) ")
            appendLine("and does not violate legislation, as it uses officially permitted encryption ")
            appendLine("methods for bypassing network technical restrictions (whitelists).")
        }

        binding.tvDisclaimerRu.text = buildString {
            appendLine("Все данные шифруются локально, логи не передаются третьим лицам.")
            appendLine()
            appendLine("Сервера используются исключительно для оптимизации скорости передачи данных.")
            appendLine()
            appendLine("Данное приложение предназначено для ускорения загрузки файлов (фото/видео) ")
            appendLine("и не нарушает законодательство, так как использует официально разрешённые ")
            appendLine("методы шифрования для обхода технических ограничений сетей (белых списков).")
        }
    }

    private fun getAppVersion(): String {
        return try {
            val pInfo = requireContext().packageManager.getPackageInfo(requireContext().packageName, 0)
            pInfo.versionName ?: "1.0.0"
        } catch (_: Exception) {
            "1.0.0"
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
