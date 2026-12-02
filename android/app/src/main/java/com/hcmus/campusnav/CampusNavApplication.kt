package com.hcmus.campusnav

import android.app.Application
import android.util.Log
import java.util.concurrent.CancellationException
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import com.hcmus.campusnav.data.SurveyedCampusDataSource
import com.hcmus.campusnav.data.SyntheticCampusDataSource
import com.hcmus.campusnav.navigation.PythonNavigationEngine

class CampusNavApplication : Application() {

    lateinit var container: AppContainer
        private set

    private val pythonStartupGate by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        PythonStartupGate(
            isStarted = { Python.isStarted() },
            start = { Python.start(AndroidPlatform(this)) },
            onFailure = { error -> Log.e(TAG, "Python core startup failed", error) },
        )
    }

    override fun onCreate() {
        super.onCreate()

        // Start eagerly for the normal path. Keep the same retryable gate for
        // user-initiated campus-data recovery if this first attempt fails.
        pythonStartupGate.ensureStarted()

        val surveyedDataSource = SurveyedCampusDataSource(this)
        val syntheticDataSource = SyntheticCampusDataSource(this)
        val surveyedEngine = PythonNavigationEngine(
            dataSource = surveyedDataSource,
            pythonStartupGate = pythonStartupGate,
        )
        val syntheticEngine = PythonNavigationEngine(
            dataSource = syntheticDataSource,
            pythonStartupGate = pythonStartupGate,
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

internal class PythonStartupGate(
    private val isStarted: () -> Boolean,
    private val start: () -> Unit,
    private val onFailure: (Throwable) -> Unit,
) {
    private var started = false

    @Synchronized
    fun ensureStarted(): Boolean {
        if (started) return true
        try {
            if (!isStarted()) start()
            // A successful start() returns only after the runtime is initialized.
            started = true
        } catch (error: CancellationException) {
            throw error
        } catch (error: RuntimeException) {
            onFailure(error)
        } catch (error: LinkageError) {
            onFailure(error)
        }
        return started
    }
}
