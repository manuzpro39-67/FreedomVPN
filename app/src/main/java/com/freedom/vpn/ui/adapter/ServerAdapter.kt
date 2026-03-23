package com.freedom.vpn.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.freedom.vpn.data.model.ServerConfig
import com.freedom.vpn.databinding.ItemServerBinding

class ServerAdapter(
    private val onServerClick: (ServerConfig) -> Unit
) : ListAdapter<ServerConfig, ServerAdapter.ServerViewHolder>(ServerDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ServerViewHolder {
        val binding = ItemServerBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ServerViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ServerViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ServerViewHolder(
        private val binding: ItemServerBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(server: ServerConfig) {
            binding.tvServerName.text = server.name
            binding.tvServerAddress.text = "${server.address}:${server.port}"
            binding.tvProtocol.text = server.protocol.displayName
            binding.tvFlag.text = server.flagEmoji

            binding.root.setOnClickListener {
                onServerClick(server)
            }
        }
    }

    class ServerDiffCallback : DiffUtil.ItemCallback<ServerConfig>() {
        override fun areItemsTheSame(oldItem: ServerConfig, newItem: ServerConfig): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: ServerConfig, newItem: ServerConfig): Boolean {
            return oldItem == newItem
        }
    }
}
