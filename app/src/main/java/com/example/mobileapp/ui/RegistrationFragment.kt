package com.example.mobileapp.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CalendarView
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AlertDialog as AppAlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.mobileapp.R
import com.example.mobileapp.RegisteredActivity
import com.example.mobileapp.data.AppDatabase
import com.example.mobileapp.models.Difficulty
import com.example.mobileapp.models.Gender
import com.example.mobileapp.models.RegistrationInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    private lateinit var submitRegistrationButton: Button
    private lateinit var loginButton: Button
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
        submitRegistrationButton = view.findViewById(R.id.btnSubmitRegistration)
        loginButton = view.findViewById(R.id.btnLogin)
        registerButton = view.findViewById(R.id.btnRegister)

        // Initially hide registration form
        hideRegistrationForm()

        loginButton.setOnClickListener {
            showLoginDialog()
        }

        registerButton.setOnClickListener {
            showRegistrationForm()
        }

        submitRegistrationButton.setOnClickListener {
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

    private fun hideRegistrationForm() {
        firstNameEditText.visibility = View.GONE
        middleNameEditText.visibility = View.GONE
        lastNameEditText.visibility = View.GONE
        genderRadioGroup.visibility = View.GONE
        courseSpinner.visibility = View.GONE
        difficultySeekBar.visibility = View.GONE
        birthdayCalendar.visibility = View.GONE
        submitRegistrationButton.visibility = View.GONE
    }

    private fun showRegistrationForm() {
        firstNameEditText.visibility = View.VISIBLE
        middleNameEditText.visibility = View.VISIBLE
        lastNameEditText.visibility = View.VISIBLE
        genderRadioGroup.visibility = View.VISIBLE
        courseSpinner.visibility = View.VISIBLE
        difficultySeekBar.visibility = View.VISIBLE
        birthdayCalendar.visibility = View.VISIBLE
        submitRegistrationButton.visibility = View.VISIBLE
    }

    private fun showLoginDialog() {
        val ctx = context ?: return
        lifecycleScope.launch {
            val users = withContext(Dispatchers.IO) {
                AppDatabase.get(ctx).userDao().getAll()
            }
            val names = users.map { it.name }
            if (!isAdded) return@launch
            if (names.isEmpty()) {
                AppAlertDialog.Builder(requireContext())
                    .setTitle("Вход")
                    .setMessage("Пока нет сохранённых пользователей. Зарегистрируйтесь сначала.")
                    .setPositiveButton("OK", null)
                    .show()
            } else {
                val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, names)
                AppAlertDialog.Builder(requireContext())
                    .setTitle("Выберите пользователя")
                    .setAdapter(adapter) { dialog, which ->
                        val name = names[which]
                        requireContext().getSharedPreferences("game_settings", 0).edit()
                            .putString("user_name", name)
                            .putBoolean("registered", true)
                            .apply()
                        Toast.makeText(requireContext(), "Добро пожаловать, $name!", Toast.LENGTH_SHORT).show()
                        dialog.dismiss()
                    }
                    .setNegativeButton("Отмена", null)
                    .show()
            }
        }
    }
}


