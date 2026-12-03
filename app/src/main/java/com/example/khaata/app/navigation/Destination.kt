package com.example.khaata.app.navigation

import androidx.annotation.StringRes
import com.example.khaata.R

enum class Destination(val route: String, @param:StringRes val title: Int, @param:StringRes val description: Int) {
    Home("home", R.string.home, R.string.home_intro),
    Projects("projects", R.string.projects, R.string.projects_placeholder),
    Workers("workers", R.string.workers, R.string.workers_placeholder),
    Reports("reports", R.string.reports, R.string.reports_placeholder),
    Attendance("attendance", R.string.attendance, R.string.attendance_placeholder),
    Wages("wages", R.string.weekly_wages, R.string.wages_placeholder),
    Finance("finance", R.string.finance, R.string.finance_placeholder),
    Backup("backup", R.string.backup, R.string.backup_placeholder),
    Settings("settings", R.string.settings, R.string.settings);

    companion object {
        val primary = listOf(Home, Projects, Workers, Reports)
    }
}
