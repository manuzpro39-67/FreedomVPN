package com.freedom.vpn.ui.stats

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.freedom.vpn.databinding.FragmentStatsBinding
import com.freedom.vpn.ui.adapter.SessionAdapter
import com.freedom.vpn.util.TrafficFormatter

class StatsFragment : Fragment() {

    private var _binding: FragmentStatsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: StatsViewModel by viewModels()
    private lateinit var sessionAdapter: SessionAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentStatsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        observeViewModel()
    }

    private fun setupRecyclerView() {
        sessionAdapter = SessionAdapter()
        binding.rvSessions.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = sessionAdapter
        }
    }

    private fun observeViewModel() {
        viewModel.todayTraffic.observe(viewLifecycleOwner) { bytes ->
            binding.tvTodayTraffic.text = TrafficFormatter.formatBytes(bytes)
        }

        viewModel.weekTraffic.observe(viewLifecycleOwner) { bytes ->
            binding.tvWeekTraffic.text = TrafficFormatter.formatBytes(bytes)
        }

        viewModel.allTimeTraffic.observe(viewLifecycleOwner) { bytes ->
            binding.tvAllTimeTraffic.text = TrafficFormatter.formatBytes(bytes)
        }

        viewModel.allSessions.observe(viewLifecycleOwner) { sessions ->
            sessionAdapter.submitList(sessions)

            if (sessions.isEmpty()) {
                binding.tvNoSessions.visibility = View.VISIBLE
                binding.rvSessions.visibility = View.GONE
            } else {
                binding.tvNoSessions.visibility = View.GONE
                binding.rvSessions.visibility = View.VISIBLE
            }
        }

        viewModel.weekTrafficRecords.observe(viewLifecycleOwner) { records ->
            if (records.isNotEmpty()) {
                binding.tvChartPlaceholder.visibility = View.GONE
                binding.chartTraffic.visibility = View.VISIBLE
                updateChart(records)
            } else {
                binding.tvChartPlaceholder.visibility = View.VISIBLE
                binding.chartTraffic.visibility = View.GONE
            }
        }
    }

    private fun updateChart(records: List<com.freedom.vpn.data.db.entities.TrafficRecord>) {
        val entries = records.mapIndexed { index, record ->
            com.github.mikephil.charting.data.BarEntry(
                index.toFloat(),
                (record.totalBytes / (1024f * 1024f))
            )
        }

        val dataSet = com.github.mikephil.charting.data.BarDataSet(entries, "Traffic (MB)").apply {
            color = resources.getColor(com.freedom.vpn.R.color.accent, null)
            valueTextSize = 10f
        }

        binding.chartTraffic.apply {
            data = com.github.mikephil.charting.data.BarData(dataSet)
            description.isEnabled = false
            setFitBars(true)
            animateY(500)
            invalidate()
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadStats()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
