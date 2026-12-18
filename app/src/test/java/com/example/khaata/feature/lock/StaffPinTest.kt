package com.example.khaata.feature.lock

import com.example.khaata.core.database.StaffAccessEntity
import com.example.khaata.core.security.*
import com.example.khaata.data.repository.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class StaffPinTest {
    private class Store(var value: PinRecord?) : PinStore {
        override fun read() = value
        override fun write(record: PinRecord) { value = record }
    }
    private class Hasher : PinHasher {
        override fun create(pin: CharArray) = PinVerifier(byteArrayOf(1), String(pin).toByteArray())
        override fun matches(pin: CharArray, verifier: PinVerifier) = String(pin).toByteArray().contentEquals(verifier.digest)
    }
    @Test fun staffPinUnlocksAndRemovedStaffPinFails() = runBlocking {
        val hasher = Hasher()
        val store = Store(PinRecord(hasher.create("123456".toCharArray())))
        var staff = listOf(StaffAccessEntity(1, "Staff", byteArrayOf(1), "654321".toByteArray()))
        val repository = OfflinePinRepository(store, hasher, Dispatchers.Unconfined, staffCredentials = { staff })
        assertEquals(UnlockResult.Unlocked, repository.unlock("654321".toCharArray()))
        assertTrue(repository.pinInUse("654321".toCharArray()))
        staff = emptyList()
        assertTrue(repository.unlock("654321".toCharArray()) is UnlockResult.Rejected)
        assertFalse(repository.pinInUse("654321".toCharArray()))
    }
    @Test fun ownerLengthIsLearnedWithoutBreakingLegacyStaffAccess() = runBlocking {
        val hasher = Hasher()
        val store = Store(PinRecord(hasher.create("123456".toCharArray())))
        var staff = listOf(StaffAccessEntity(1, "Staff", byteArrayOf(1), "654321".toByteArray()))
        val repository = OfflinePinRepository(store, hasher, Dispatchers.Unconfined, staffCredentials = { staff })
        assertEquals(12, (repository.status() as PinStatus.Locked).maxPinLength)
        assertEquals(UnlockResult.Unlocked, repository.unlock("123456".toCharArray()))
        assertEquals(6, store.value?.pinLength)
        assertEquals(12, (repository.status() as PinStatus.Locked).maxPinLength)
        staff = emptyList()
        assertEquals(6, (repository.status() as PinStatus.Locked).maxPinLength)
        repository.resetAfterBiometric("4321".toCharArray())
        assertEquals(4, (repository.status() as PinStatus.Locked).maxPinLength)
    }
    @Test fun ownerPinCannotBeChangedToStaffPin() = runBlocking {
        val hasher = Hasher()
        val store = Store(PinRecord(hasher.create("123456".toCharArray())))
        val staff = listOf(StaffAccessEntity(1, "Staff", byteArrayOf(1), "4321".toByteArray()))
        val repository = OfflinePinRepository(store, hasher, Dispatchers.Unconfined, staffCredentials = { staff })
        try { repository.resetAfterBiometric("4321".toCharArray()); fail("Expected duplicate PIN to be rejected") }
        catch (_: PinAlreadyUsedException) { }
        assertEquals(UnlockResult.Unlocked, repository.unlock("123456".toCharArray()))
    }
    @Test fun newPinsRequireFourDigitsWhileLegacyPinsCanUnlock() = runBlocking {
        val hasher = Hasher()
        val store = Store(PinRecord(hasher.create("123456".toCharArray())))
        val repository = OfflinePinRepository(store, hasher, Dispatchers.Unconfined)
        assertTrue(PinPolicy.isValid("1234".toCharArray()))
        assertFalse(PinPolicy.isValid("123456".toCharArray()))
        assertFalse(PinPolicy.isValid("12a4".toCharArray()))
        assertEquals(UnlockResult.Unlocked, repository.unlock("123456".toCharArray()))
        try { repository.resetAfterBiometric("123456".toCharArray()); fail("Long new PIN must fail") } catch (_: IllegalArgumentException) { }
        repository.resetAfterBiometric("4321".toCharArray())
        assertEquals(UnlockResult.Unlocked, repository.unlock("4321".toCharArray()))
    }
}
