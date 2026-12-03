package com.example.khaata.data.repository

import com.example.khaata.core.database.StaffAccessDao
import com.example.khaata.core.database.StaffAccessEntity
import com.example.khaata.core.security.PinHasher
import com.example.khaata.core.security.PinPolicy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class StaffAccessRepository(private val dao: StaffAccessDao, private val hasher: PinHasher, private val pinInUse: suspend (CharArray) -> Boolean) {
    fun observe() = dao.observe()
    suspend fun add(name: String, pin: CharArray) {
        try {
            require(name.isNotBlank() && PinPolicy.isValid(pin))
            withContext(Dispatchers.IO) {
                if (pinInUse(pin)) throw PinAlreadyUsedException()
                val verifier = hasher.create(pin)
                dao.insert(StaffAccessEntity(name = name.trim(), salt = verifier.salt, digest = verifier.digest))
            }
        } finally { pin.fill('\u0000') }
    }
    suspend fun remove(id: Long) = dao.remove(id)
}
