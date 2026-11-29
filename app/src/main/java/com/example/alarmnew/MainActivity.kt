package com.example.alarmnew

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.alarmnew.alarm.AlarmRepository
import com.example.alarmnew.ui.AlarmApp
import com.example.alarmnew.ui.theme.AlarmNewTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = AlarmRepository(applicationContext)
        setContent {
            AlarmNewTheme {
                AlarmApp(repository)
            }
        }
    }
}
