package com.kidsschedule.tracker

import android.app.Application
import com.kidsschedule.tracker.data.AppDatabase
import com.kidsschedule.tracker.data.ScheduleRepository

class KidsScheduleApplication : Application() {
    val database: AppDatabase by lazy { AppDatabase.getDatabase(this) }
    val repository: ScheduleRepository by lazy { ScheduleRepository(database.scheduleDao()) }

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        lateinit var instance: KidsScheduleApplication
            private set
    }
}
