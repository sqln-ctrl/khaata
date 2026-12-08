package com.example.khaata.feature.lock

import com.example.khaata.data.repository.PinRepository
import com.example.khaata.data.repository.PinStatus
import com.example.khaata.data.repository.UnlockResult
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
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

    @Test fun sessionSurvivesOwnerReuseButNotExplicitLockOrNewProcess() = runTest(dispatcher) {
        val repository = FakeRepository()
        val owner = object : ViewModelStoreOwner { override val viewModelStore = ViewModelStore() }
        val factory = viewModelFactory { initializer { LockViewModel(repository) } }
        val first = ViewModelProvider(owner, factory)[LockViewModel::class.java]
        advanceUntilIdle()
        first.biometricAuthenticated(first.sessionToken(), false)
        val recreated = ViewModelProvider(owner, factory)[LockViewModel::class.java]
        assertSame(first, recreated)
        assertEquals(LockMode.Unlocked, recreated.state.value.mode)
        recreated.lock()
        advanceUntilIdle()
        assertEquals(LockMode.Unlock, first.state.value.mode)
        val newOwner = object : ViewModelStoreOwner { override val viewModelStore = ViewModelStore() }
        val newProcess = ViewModelProvider(newOwner, factory)[LockViewModel::class.java]
        advanceUntilIdle()
        assertEquals(LockMode.Unlock, newProcess.state.value.mode)
        owner.viewModelStore.clear()
        newOwner.viewModelStore.clear()
    }

    @Test fun recoveryRequiresConfirmedNewPin() = runTest(dispatcher) {
        val repository = FakeRepository()
        val vm = LockViewModel(repository)
        advanceUntilIdle()
        vm.biometricAuthenticated(vm.sessionToken(), true)
        assertEquals(LockMode.Create, vm.state.value.mode)
        "1234".forEach(vm::digit)
        vm.submit()
        assertEquals(LockMode.Confirm, vm.state.value.mode)
        "4321".forEach(vm::digit)
        vm.submit()
        assertEquals(0, repository.resets)
        "1234".forEach(vm::digit)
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
        "2345".forEach(vm::digit); vm.submit()
        "2345".forEach(vm::digit); vm.submit(); advanceUntilIdle()
        assertEquals(1, repository.resets)
        assertEquals(LockMode.Unlocked, vm.state.value.mode)
    }

}
