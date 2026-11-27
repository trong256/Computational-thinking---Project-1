package com.hcmus.campusnav

import android.app.Application
import android.util.Log
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import com.hcmus.campusnav.data.SurveyedCampusDataSource
import com.hcmus.campusnav.data.SyntheticCampusDataSource
import com.hcmus.campusnav.navigation.PythonNavigationEngine

class CampusNavApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()

        val pythonAvailable = runCatching {
            if (!Python.isStarted()) {
                Python.start(AndroidPlatform(this))
            }
        }.onFailure { error ->
            Log.e(TAG, "Python core startup failed", error)
        }.isSuccess

        val surveyedDataSource = SurveyedCampusDataSource(this)
        val syntheticDataSource = SyntheticCampusDataSource(this)
        val surveyedEngine = PythonNavigationEngine(
            dataSource = surveyedDataSource,
            pythonAvailable = pythonAvailable,
        )
        val syntheticEngine = PythonNavigationEngine(
            dataSource = syntheticDataSource,
            pythonAvailable = pythonAvailable,
        )

        container = AppContainer(
            dataSource = surveyedDataSource,
            navigationEngine = surveyedEngine,
            syntheticDataSource = syntheticDataSource,
            syntheticNavigationEngine = syntheticEngine,
        )
    }

    companion object {
        private const val TAG = "CampusNavApplication"
    }
}
