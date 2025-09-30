package com.example.mobileapp

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.CalendarView
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.Toast
import androidx.activity.ComponentActivity
import com.example.mobileapp.models.Difficulty
import com.example.mobileapp.models.Gender
import com.example.mobileapp.models.RegistrationInfo
import java.util.Calendar
import java.util.Date

class RegistrationActivity : ComponentActivity() {
    private lateinit var firstNameEditText: EditText
    private lateinit var middleNameEditText: EditText
    private lateinit var lastNameEditText: EditText
    private lateinit var genderRadioGroup: RadioGroup
    private lateinit var courseSpinner: Spinner
    private lateinit var difficultySeekBar: SeekBar
    private lateinit var birthdayCalendar: CalendarView
    private lateinit var registerButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_registration)

        firstNameEditText = findViewById(R.id.FirstNameEditText)
        middleNameEditText = findViewById(R.id.MiddleNameEditText)
        lastNameEditText = findViewById(R.id.LastNameEditText)
        genderRadioGroup = findViewById(R.id.GenderRBGroup)
        difficultySeekBar = findViewById(R.id.difficultySeekBar)
        courseSpinner = findViewById(R.id.courseSpinner)
        birthdayCalendar = findViewById(R.id.calendarView)
        registerButton = findViewById(R.id.btnSubmitRegistration)

        registerButton.setOnClickListener {
            registerUser()
        }

        birthdayCalendar.setOnDateChangeListener { _, year, month, dayOfMonth ->
            birthdayCalendar.date = Calendar.getInstance()
                .apply { set(year, month, dayOfMonth) }
                .timeInMillis
        }
    }

    private fun registerUser() {
        val firstName = firstNameEditText.text.toString().trim()
        val middleName = middleNameEditText.text.toString().trim()
        val lastName = lastNameEditText.text.toString().trim()
        val gender = when (genderRadioGroup.checkedRadioButtonId) {
            R.id.GenderMaleRB -> Gender.Male
            R.id.GenderFemaleRB -> Gender.Female
            else -> Gender.NotSpecified
        }
        val course = courseSpinner.selectedItem.toString()
        val difficulty = Difficulty.entries.toTypedArray()[difficultySeekBar.progress]
        val birthday = Date(birthdayCalendar.date)

        if (firstName.isEmpty() || lastName.isEmpty() || course.isEmpty()) {
            Toast.makeText(this, "Заполните имя и курс", Toast.LENGTH_SHORT).show()
            return
        }

        val registrationInfo = RegistrationInfo(
            firstName,
            middleName,
            lastName,
            gender,
            course,
            difficulty,
            birthday)

        val intent = Intent(this, RegisteredActivity::class.java)
        Toast.makeText(this, "Регистрация успешна", Toast.LENGTH_SHORT).show()

        intent.putExtra("REGISTRATION_INFO", registrationInfo)

        startActivity(intent)
    }

}
