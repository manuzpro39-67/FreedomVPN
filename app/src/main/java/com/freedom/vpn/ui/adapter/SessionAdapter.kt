package com.freedom.vpn.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.freedom.vpn.data.db.entities.VpnSession
import com.freedom.vpn.databinding.ItemSessionBinding
import com.freedom.vpn.util.TrafficFormatter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SessionAdapter : ListAdapter<VpnSession, SessionAdapter.SessionViewHolder>(SessionDiffCallback()) {

    private val timeFormat = SimpleDateFormat("HH:mm", Locale.US)
    private val dateTimeFormat = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.US)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SessionViewHolder {
        val binding = ItemSessionBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return SessionViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SessionViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class SessionViewHolder(
        private val binding: ItemSessionBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(session: VpnSession) {
            binding.tvServerName.text = session.serverName
            binding.tvProtocol.text = session.protocol
            binding.tvDate.text = dateTimeFormat.format(Date(session.startTime))
            binding.tvDuration.text = TrafficFormatter.formatDuration(session.durationSeconds)
            binding.tvTraffic.text = TrafficFormatter.formatBytes(session.totalBytes)

            val downloadText = TrafficFormatter.formatBytes(session.downloadBytes)
            val uploadText = TrafficFormatter.formatBytes(session.uploadBytes)
            binding.tvDetails.text = "↓ $downloadText  ↑ $uploadText"
        }
    }

    class SessionDiffCallback : DiffUtil.ItemCallback<VpnSession>() {
        override fun areItemsTheSame(oldItem: VpnSession, newItem: VpnSession): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: VpnSession, newItem: VpnSession): Boolean {
            return oldItem == newItem
        }
    }
}
