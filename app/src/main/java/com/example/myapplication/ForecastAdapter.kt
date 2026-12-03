package com.example.myapplication

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication.api.DailyForecastItem
import com.example.myapplication.databinding.ItemForecastDayBinding

class ForecastAdapter : ListAdapter<DailyForecastItem, ForecastAdapter.ForecastViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ForecastViewHolder {
        val binding = ItemForecastDayBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ForecastViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ForecastViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class ForecastViewHolder(
        private val binding: ItemForecastDayBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: DailyForecastItem) {
            val context = binding.root.context
            binding.tvForecastDate.text = item.date
            binding.tvForecastWeatherDesc.text = item.getWeatherDescription()
            binding.tvForecastTemp.text = context.getString(
                R.string.temp_range_format,
                item.maxTemp,
                item.minTemp
            )
        }
    }

    companion object {
        private val DiffCallback = object : DiffUtil.ItemCallback<DailyForecastItem>() {
            override fun areItemsTheSame(oldItem: DailyForecastItem, newItem: DailyForecastItem): Boolean {
                return oldItem.date == newItem.date
            }

            override fun areContentsTheSame(oldItem: DailyForecastItem, newItem: DailyForecastItem): Boolean {
                return oldItem == newItem
            }
        }
    }
}
