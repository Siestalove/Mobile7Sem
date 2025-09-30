package com.example.mobileapp

import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.example.mobileapp.data.AppDatabase
import com.example.mobileapp.models.Difficulty
import com.example.mobileapp.models.Gender
import com.example.mobileapp.models.RegistrationInfo
import com.example.mobileapp.models.ZodiacSigns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date

class RegisteredActivity : ComponentActivity() {
    private lateinit var mainTextView: TextView
    private lateinit var image: ImageView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_registered)

        mainTextView = findViewById(R.id.textView)
        image = findViewById(R.id.imageView)
        val registrationInfo = intent.getSerializableExtra("REGISTRATION_INFO") as RegistrationInfo
        // Persist simple registration state for game access and leaderboard name
        val fullName = listOfNotNull(
            registrationInfo.FirstName.takeIf { it.isNotBlank() },
            registrationInfo.MiddleName?.takeIf { it.isNotBlank() },
            registrationInfo.LastName.takeIf { it.isNotBlank() }
        ).joinToString(" ")
        
        // Save user to database
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                val db = AppDatabase.get(this@RegisteredActivity)
                val userDao = db.userDao()
                // Check if user already exists
                val existingUser = userDao.findByName(fullName.ifEmpty { registrationInfo.FirstName })
                if (existingUser == null) {
                    // Insert new user
                    userDao.insert(com.example.mobileapp.data.UserEntity(name = fullName.ifEmpty { registrationInfo.FirstName }))
                }
            }
        }
        
        getSharedPreferences("game_settings", 0)
            .edit()
            .putBoolean("registered", true)
            .putString("user_name", fullName.ifEmpty { registrationInfo.FirstName })
            // Apply difficulty presets to settings
            .putInt("speed", when (registrationInfo.Difficulty) {
                Difficulty.Easy -> 40
                Difficulty.Medium -> 65
                Difficulty.Hard -> 85
            })
            .putInt("max_cockroaches", when (registrationInfo.Difficulty) {
                Difficulty.Easy -> 6
                Difficulty.Medium -> 10
                Difficulty.Hard -> 16
            })
            .putInt("bonus_interval", when (registrationInfo.Difficulty) {
                Difficulty.Easy -> 45
                Difficulty.Medium -> 30
                Difficulty.Hard -> 20
            })
            .putInt("round_duration", when (registrationInfo.Difficulty) {
                Difficulty.Easy -> 120
                Difficulty.Medium -> 150
                Difficulty.Hard -> 180
            })
            .apply()
        showMessage(registrationInfo)
    }

    private fun showMessage(registrationInfo: RegistrationInfo) {
        val zodiac = zodiacSign(registrationInfo.Birthday)

        val str = "Здравствуй, " +
                "${
                    when (registrationInfo.Gender) {
                        Gender.Male -> "Мистер"
                        Gender.Female -> "Миссис"
                        else -> ""
                    }
                } ${registrationInfo.LastName} ${registrationInfo.FirstName} ${registrationInfo.MiddleName}," +
                " так же известный как главный чел ${registrationInfo.Course} СибГУТИ, рожденный ${SimpleDateFormat("dd-MM-yyyy").format(registrationInfo.Birthday)}, " +
                "зодиак сверху, будем играть на сложности ${registrationInfo.Difficulty}? Ну и " +
                when (registrationInfo.Difficulty) {
                    Difficulty.Easy -> "дно."
                    Difficulty.Medium -> "скукотень."
                    Difficulty.Hard -> "задрот."
                }
        mainTextView.text = str

        val imageResource = when (zodiac) {
            ZodiacSigns.vodoley -> R.drawable.vodoley
            ZodiacSigns.ribi -> R.drawable.ribi
            ZodiacSigns.oven -> R.drawable.oven
            ZodiacSigns.telec -> R.drawable.telec
            ZodiacSigns.bliznetsi -> R.drawable.bliznetsi
            ZodiacSigns.rak -> R.drawable.rak
            ZodiacSigns.lev -> R.drawable.lev
            ZodiacSigns.deva -> R.drawable.deva
            ZodiacSigns.vesi -> R.drawable.vesi
            ZodiacSigns.skorpion -> R.drawable.skorpion
            ZodiacSigns.strelec -> R.drawable.strelec
            ZodiacSigns.kozerog -> R.drawable.kozerog
        }

        image.setImageResource(imageResource)
    }

    private fun zodiacSign(date: Date) : ZodiacSigns {
        val calendar = Calendar.getInstance()
        calendar.time = date
        val month = calendar.get(Calendar.MONTH) + 1
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        return when {
            (month == 1 && day >= 20) || (month == 2 && day <= 18) -> ZodiacSigns.vodoley
            (month == 2 && day >= 19) || (month == 3 && day <= 20) -> ZodiacSigns.ribi
            (month == 3 && day >= 21) || (month == 4 && day <= 19) -> ZodiacSigns.oven
            (month == 4 && day >= 20) || (month == 5 && day <= 20) -> ZodiacSigns.telec
            (month == 5 && day >= 21) || (month == 6 && day <= 20) -> ZodiacSigns.bliznetsi
            (month == 6 && day >= 21) || (month == 7 && day <= 22) -> ZodiacSigns.rak
            (month == 7 && day >= 23) || (month == 8 && day <= 22) -> ZodiacSigns.lev
            (month == 8 && day >= 23) || (month == 9 && day <= 22) -> ZodiacSigns.deva
            (month == 9 && day >= 23) || (month == 10 && day <= 22) -> ZodiacSigns.vesi
            (month == 10 && day >= 23) || (month == 11 && day <= 21) -> ZodiacSigns.skorpion
            (month == 11 && day >= 22) || (month == 12 && day <= 21) -> ZodiacSigns.strelec
            (month == 12 && day >= 22) || (month == 1 && day <= 19) -> ZodiacSigns.kozerog
            else -> throw IllegalArgumentException("Неправильная дата")
        }
    }

}
