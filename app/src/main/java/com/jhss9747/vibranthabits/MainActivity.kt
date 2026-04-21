package com.jhss9747.vibranthabits

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jhss9747.vibranthabits.data.AppDatabase
import com.jhss9747.vibranthabits.ui.MainScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        setContent {
            val dao = AppDatabase.getDatabase(applicationContext).habitDao()
            val viewModel: HabitViewModel = viewModel { HabitViewModel(dao, applicationContext) }
            MainScreen(viewModel = viewModel)
        }
    }
}
