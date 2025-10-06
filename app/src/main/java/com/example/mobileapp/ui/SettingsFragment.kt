package com.example.mobileapp.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.mobileapp.R

private const val PREFS = "game_settings"
private const val KEY_SPEED = "speed"
private const val KEY_MAX_COCKROACHES = "max_cockroaches"
private const val KEY_BONUS_INTERVAL = "bonus_interval"
private const val KEY_ROUND_DURATION = "round_duration"

class SettingsFragment : Fragment() {
    private var seekSpeed: SeekBar? = null
    private var seekMaxCockroaches: SeekBar? = null
    private var seekBonusInterval: SeekBar? = null
    private var seekRoundDuration: SeekBar? = null
    private var textSpeed: TextView? = null
    private var textMaxCockroaches: TextView? = null
    private var textBonusInterval: TextView? = null
    private var textRoundDuration: TextView? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_settings, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        seekSpeed = view.findViewById(R.id.seekSpeed)
        seekMaxCockroaches = view.findViewById(R.id.seekMaxCockroaches)
        seekBonusInterval = view.findViewById(R.id.seekBonusInterval)
        seekRoundDuration = view.findViewById(R.id.seekRoundDuration)
        val btnSave: Button = view.findViewById(R.id.btnSaveSettings)
        textSpeed = view.findViewById(R.id.textSpeedValue)
        textMaxCockroaches = view.findViewById(R.id.textMaxCockroachesValue)
        textBonusInterval = view.findViewById(R.id.textBonusIntervalValue)
        textRoundDuration = view.findViewById(R.id.textRoundDurationValue)

        bindSeek(seekSpeed, textSpeed)
        bindSeek(seekMaxCockroaches, textMaxCockroaches)
        bindSeek(seekBonusInterval, textBonusInterval)
        bindSeek(seekRoundDuration, textRoundDuration)

        applyPrefsToUi()

        btnSave.setOnClickListener {
            val prefs = requireContext().getSharedPreferences(PREFS, 0)
            prefs.edit()
                .putInt(KEY_SPEED, seekSpeed?.progress ?: 50)
                .putInt(KEY_MAX_COCKROACHES, seekMaxCockroaches?.progress ?: 10)
                .putInt(KEY_BONUS_INTERVAL, seekBonusInterval?.progress ?: 15)
                .putInt(KEY_ROUND_DURATION, seekRoundDuration?.progress ?: 180)
                .apply()
            Toast.makeText(requireContext(), "Сохранено", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onResume() {
        super.onResume()
        applyPrefsToUi()
    }

    private fun applyPrefsToUi() {
        val prefs = requireContext().getSharedPreferences(PREFS, 0)
        seekSpeed?.progress = prefs.getInt(KEY_SPEED, 50)
        seekMaxCockroaches?.progress = prefs.getInt(KEY_MAX_COCKROACHES, 10)
        seekBonusInterval?.progress = prefs.getInt(KEY_BONUS_INTERVAL, 15)
        seekRoundDuration?.progress = prefs.getInt(KEY_ROUND_DURATION, 180)
        textSpeed?.text = seekSpeed?.progress?.toString()
        textMaxCockroaches?.text = seekMaxCockroaches?.progress?.toString()
        textBonusInterval?.text = seekBonusInterval?.progress?.toString()
        textRoundDuration?.text = seekRoundDuration?.progress?.toString()
    }

    private fun bindSeek(seek: SeekBar?, label: TextView?) {
        seek?.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                label?.text = progress.toString()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
    }
}


