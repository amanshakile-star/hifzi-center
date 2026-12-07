package com.example.myapplication.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myapplication.ui.admin.AdminViewModel
import com.example.myapplication.ui.student.AnalyticsViewModel
import com.example.myapplication.ui.student.StudentViewModel
import com.example.myapplication.ui.teacher.TeacherViewModel

@Composable
fun MainAppContainer() {
    MainAppShell()
}
