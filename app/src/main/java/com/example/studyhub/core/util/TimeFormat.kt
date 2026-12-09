package com.example.studyhub.core.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Format epoch millis hiển thị UI. */
fun formatDateTime(epochMillis: Long): String =
    SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(epochMillis))