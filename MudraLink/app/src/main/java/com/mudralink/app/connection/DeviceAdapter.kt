package com.mudralink.app.connection

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.mudralink.app.databinding.ItemMudraDeviceBinding
import mudraAndroidSDK.model.MudraDevice

class DeviceAdapter(
    private val onDeviceClicked: (MudraDevice) -> Unit
) : RecyclerView.Adapter<DeviceAdapter.DeviceViewHolder>() {

    private val devices = mutableListOf<MudraDevice>()

    fun updateDevices(newDevices: ArrayList<MudraDevice>) {
        val startSize = devices.size
        for (device in newDevices) {
            val existing = devices.find { it.bleAddress == device.bleAddress }
            if (existing == null) {
                devices.add(device)
            }
        }
        if (devices.size > startSize) {
            notifyItemRangeInserted(startSize, devices.size - startSize)
        }
    }

    fun clearDevices() {
        val size = devices.size
        devices.clear()
        notifyItemRangeRemoved(0, size)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DeviceViewHolder {
        val binding = ItemMudraDeviceBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return DeviceViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DeviceViewHolder, position: Int) {
        holder.bind(devices[position])
    }

    override fun getItemCount() = devices.size

    inner class DeviceViewHolder(
        private val binding: ItemMudraDeviceBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(device: MudraDevice) {
            binding.tvDeviceName.text = device.bluetoothDeviceName ?: "Unknown Mudra"
            binding.tvDeviceAddress.text = device.shortAddress ?: device.bleAddress ?: "..."
            binding.tvSignalStrength.text = "Mudra Link"

            binding.root.setOnClickListener {
                onDeviceClicked(device)
            }
        }
    }
}
