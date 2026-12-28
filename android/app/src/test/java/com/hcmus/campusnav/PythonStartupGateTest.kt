package com.hcmus.campusnav

import com.hcmus.campusnav.data.CampusDataSource
import com.hcmus.campusnav.navigation.EngineUnavailableException
import com.hcmus.campusnav.navigation.PythonNavigationEngine
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PythonStartupGateTest {

    @Test
    fun `starts a cold runtime and reuses it without another probe`() {
        var probes = 0
        var starts = 0
        val gate = PythonStartupGate(
            isStarted = { probes++; false },
            start = { starts++ },
            onFailure = { throw AssertionError(it) },
        )

        assertTrue(gate.ensureStarted())
        assertTrue(gate.ensureStarted())
        assertEquals(1, probes)
        assertEquals(1, starts)
    }

    @Test
    fun `already running runtime is not restarted`() {
        val gate = PythonStartupGate(
            isStarted = { true },
            start = { error("Unexpected start") },
            onFailure = { throw AssertionError(it) },
        )
        assertTrue(gate.ensureStarted())
    }

    @Test
    fun `probe failure is logged and a later attempt can succeed`() {
        val failure = UnsatisfiedLinkError("probe failed")
        var probes = 0
        val failures = mutableListOf<Throwable>()
        val gate = PythonStartupGate(
            isStarted = {
                if (++probes == 1) throw failure
                false
            },
            start = {},
            onFailure = failures::add,
        )

        assertFalse(gate.ensureStarted())
        assertTrue(gate.ensureStarted())
        assertSame(failure, failures.single())
    }

    @Test
    fun `concurrent callers share one startup`() {
        val callers = Executors.newFixedThreadPool(4)
        val ready = CountDownLatch(4)
        val release = CountDownLatch(1)
        val starts = AtomicInteger()
        val gate = PythonStartupGate(
            isStarted = { false },
            start = { starts.incrementAndGet() },
            onFailure = { throw AssertionError(it) },
        )
        try {
            val attempts = List(4) {
                callers.submit<Boolean> {
                    ready.countDown()
                    check(release.await(5, TimeUnit.SECONDS))
                    gate.ensureStarted()
                }
            }
            assertTrue(ready.await(5, TimeUnit.SECONDS))
            release.countDown()
            attempts.forEach { assertTrue(it.get(5, TimeUnit.SECONDS)) }
            assertEquals(1, starts.get())
        } finally {
            callers.shutdownNow()
        }
    }

    @Test
    fun `repeated startup failures map to unavailable before dataset IO`() {
        val failures = mutableListOf<Throwable>()
        val gate = PythonStartupGate(
            isStarted = { false },
            start = { error("Python unavailable") },
            onFailure = failures::add,
        )
        val source = object : CampusDataSource {
            override suspend fun prepare(): Nothing = error("Dataset prepared before startup")
        }
        val engine = PythonNavigationEngine(source, gate)

        repeat(2) {
            assertThrows(EngineUnavailableException::class.java) {
                runBlocking { engine.loadCampus() }
            }
        }
        assertEquals(2, failures.size)
    }

    @Test
    fun `failed initial startup can be retried and successful runtime is reused`() {
        var attempts = 0
        var started = false
        val failures = mutableListOf<Throwable>()
        val gate = PythonStartupGate(
            isStarted = { started },
            start = {
                attempts++
                if (attempts == 1) {
                    error("temporary Chaquopy startup failure")
                }
                started = true
            },
            onFailure = failures::add,
        )

        assertFalse(gate.ensureStarted())
        assertEquals(1, attempts)
        assertEquals(1, failures.size)

        assertTrue(gate.ensureStarted())
        assertTrue(gate.ensureStarted())
        assertEquals(2, attempts)
        assertTrue(started)
    }
}
