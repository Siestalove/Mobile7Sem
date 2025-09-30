package com.example.mobileapp.models

import java.io.Serializable
import java.util.Date

data class RegistrationInfo(
    val FirstName: String,
    val MiddleName: String?,
    val LastName: String,
    val Gender: Gender,
    val Course: String,
    val Difficulty: Difficulty,
    val Birthday: Date
) : Serializable
