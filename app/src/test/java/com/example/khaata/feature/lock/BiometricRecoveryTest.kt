package com.example.khaata.feature.lock

import com.example.khaata.data.repository.PinRepository
import com.example.khaata.data.repository.PinStatus
import com.example.khaata.data.repository.UnlockResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BiometricRecoveryTest {
    private val dispatcher = StandardTestDispatcher()
    private class FakeRepository : PinRepository {
        var resets = 0
        var enrollments = 0
        override suspend fun status(): PinStatus = PinStatus.Locked()
        override suspend fun enroll(pin: CharArray) { enrollments++; pin.fill('\u0000') }
        override suspend fun unlock(pin: CharArray): UnlockResult { pin.fill('\u0000'); return UnlockResult.Unlocked }
        override suspend fun resetAfterBiometric(pin: CharArray) { resets++; pin.fill('\u0000') }
    }
    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test fun staleAuthenticationCannotUnlockAfterRelock() = runTest(dispatcher) {
        val vm = LockViewModel(FakeRepository())
        advanceUntilIdle()
        val token = vm.sessionToken()
        vm.lock()
        advanceUntilIdle()
        vm.biometricAuthenticated(token, false)
        assertEquals(LockMode.Unlock, vm.state.value.mode)
    }

    @Test fun recoveryRequiresConfirmedNewPin() = runTest(dispatcher) {
        val repository = FakeRepository()
        val vm = LockViewModel(repository)
        advanceUntilIdle()
        vm.biometricAuthenticated(vm.sessionToken(), true)
        assertEquals(LockMode.Create, vm.state.value.mode)
        "123456".forEach(vm::digit)
        vm.submit()
        assertEquals(LockMode.Confirm, vm.state.value.mode)
        "654321".forEach(vm::digit)
        vm.submit()
        assertEquals(0, repository.resets)
        "123456".forEach(vm::digit)
        vm.submit()
        advanceUntilIdle()
        assertEquals(1, repository.resets)
        assertEquals(0, repository.enrollments)
        assertEquals(LockMode.Unlocked, vm.state.value.mode)
    }
    @Test fun changePinRequiresCurrentPinAndConfirmation() = runTest(dispatcher) {
        val repository = FakeRepository()
        val vm = LockViewModel(repository)
        advanceUntilIdle()
        vm.biometricAuthenticated(vm.sessionToken(), false)
        vm.beginPinChange()
        assertEquals(LockMode.Unlock, vm.state.value.mode)
        assertTrue(vm.state.value.changingPin)
        "123456".forEach(vm::digit); vm.submit(); advanceUntilIdle()
        assertEquals(LockMode.Create, vm.state.value.mode)
        assertEquals(0, repository.resets)
        "234567".forEach(vm::digit); vm.submit()
        "234567".forEach(vm::digit); vm.submit(); advanceUntilIdle()
        assertEquals(1, repository.resets)
        assertEquals(LockMode.Unlocked, vm.state.value.mode)
    }

}
