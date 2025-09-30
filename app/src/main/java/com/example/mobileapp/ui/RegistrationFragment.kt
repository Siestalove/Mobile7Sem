package com.example.mobileapp.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CalendarView
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.mobileapp.R
import com.example.mobileapp.RegisteredActivity
import com.example.mobileapp.models.Difficulty
import com.example.mobileapp.models.Gender
import com.example.mobileapp.models.RegistrationInfo
import java.util.Calendar
import java.util.Date

class RegistrationFragment : Fragment() {
    private lateinit var firstNameEditText: EditText
    private lateinit var middleNameEditText: EditText
    private lateinit var lastNameEditText: EditText
    private lateinit var genderRadioGroup: RadioGroup
    private lateinit var courseSpinner: Spinner
    private lateinit var difficultySeekBar: SeekBar
    private lateinit var birthdayCalendar: CalendarView
    private lateinit var registerButton: Button

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.activity_registration, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        firstNameEditText = view.findViewById(R.id.FirstNameEditText)
        middleNameEditText = view.findViewById(R.id.MiddleNameEditText)
        lastNameEditText = view.findViewById(R.id.LastNameEditText)
        genderRadioGroup = view.findViewById(R.id.GenderRBGroup)
        difficultySeekBar = view.findViewById(R.id.difficultySeekBar)
        courseSpinner = view.findViewById(R.id.courseSpinner)
        birthdayCalendar = view.findViewById(R.id.calendarView)
        registerButton = view.findViewById(R.id.registerButton)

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
            Toast.makeText(requireContext(), "Заполните имя и курс", Toast.LENGTH_SHORT).show()
            return
        }

        val registrationInfo = RegistrationInfo(
            firstName,
            middleName,
            lastName,
            gender,
            course,
            difficulty,
            birthday
        )

        val intent = Intent(requireContext(), RegisteredActivity::class.java)
        Toast.makeText(requireContext(), "Регистрация успешна", Toast.LENGTH_SHORT).show()

        intent.putExtra("REGISTRATION_INFO", registrationInfo)

        startActivity(intent)
    }
}


