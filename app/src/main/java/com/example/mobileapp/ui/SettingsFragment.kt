package com.example.mobileapp.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.mobileapp.R
import android.widget.Button
import android.widget.SeekBar
import android.widget.Toast
import android.widget.TextView

private const val PREFS = "game_settings"
private const val KEY_SPEED = "speed"
private const val KEY_MAX_COCKROACHES = "max_cockroaches"
private const val KEY_BONUS_INTERVAL = "bonus_interval"
private const val KEY_ROUND_DURATION = "round_duration"

class SettingsFragment : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_settings, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val seekSpeed: SeekBar = view.findViewById(R.id.seekSpeed)
        val seekMaxCockroaches: SeekBar = view.findViewById(R.id.seekMaxCockroaches)
        val seekBonusInterval: SeekBar = view.findViewById(R.id.seekBonusInterval)
        val seekRoundDuration: SeekBar = view.findViewById(R.id.seekRoundDuration)
        val btnSave: Button = view.findViewById(R.id.btnSaveSettings)
        val textSpeed: TextView = view.findViewById(R.id.textSpeedValue)
        val textMaxCockroaches: TextView = view.findViewById(R.id.textMaxCockroachesValue)
        val textBonusInterval: TextView = view.findViewById(R.id.textBonusIntervalValue)
        val textRoundDuration: TextView = view.findViewById(R.id.textRoundDurationValue)

        val prefs = requireContext().getSharedPreferences(PREFS, 0)
        seekSpeed.progress = prefs.getInt(KEY_SPEED, 50)
        seekMaxCockroaches.progress = prefs.getInt(KEY_MAX_COCKROACHES, 10)
        seekBonusInterval.progress = prefs.getInt(KEY_BONUS_INTERVAL, 30)
        seekRoundDuration.progress = prefs.getInt(KEY_ROUND_DURATION, 180)
        textSpeed.text = seekSpeed.progress.toString()
        textMaxCockroaches.text = seekMaxCockroaches.progress.toString()
        textBonusInterval.text = seekBonusInterval.progress.toString()
        textRoundDuration.text = seekRoundDuration.progress.toString()

        fun bind(seek: SeekBar, label: TextView) {
            seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    label.text = progress.toString()
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }

        bind(seekSpeed, textSpeed)
        bind(seekMaxCockroaches, textMaxCockroaches)
        bind(seekBonusInterval, textBonusInterval)
        bind(seekRoundDuration, textRoundDuration)

        btnSave.setOnClickListener {
            prefs.edit()
                .putInt(KEY_SPEED, seekSpeed.progress)
                .putInt(KEY_MAX_COCKROACHES, seekMaxCockroaches.progress)
                .putInt(KEY_BONUS_INTERVAL, seekBonusInterval.progress)
                .putInt(KEY_ROUND_DURATION, seekRoundDuration.progress)
                .apply()
            Toast.makeText(requireContext(), "Сохранено", Toast.LENGTH_SHORT).show()
        }
    }
}


