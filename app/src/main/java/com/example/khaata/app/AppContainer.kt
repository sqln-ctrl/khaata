package com.example.khaata.app

import android.content.Context
import com.example.khaata.core.database.KhaataDatabase
import com.example.khaata.core.security.KeystorePinStore
import com.example.khaata.core.security.Pbkdf2PinHasher
import com.example.khaata.data.repository.FoundationRepository
import com.example.khaata.data.repository.OfflineFoundationRepository
import com.example.khaata.data.repository.OfflinePinRepository
import com.example.khaata.data.repository.PinRepository
import com.example.khaata.data.repository.OfflineProjectRepository
import com.example.khaata.data.repository.ProjectRepository

/** Application-scoped dependencies. Constructor injection keeps ViewModels independently testable. */
class AppContainer(context: Context) {
    private val database by lazy { KhaataDatabase.create(context) }
    val foundationRepository: FoundationRepository by lazy {
        OfflineFoundationRepository(database.appMetadataDao())
    }
    val projectRepository: ProjectRepository by lazy { OfflineProjectRepository(database.projectDao(), context.applicationContext) }
    val workerRepository by lazy { com.example.khaata.data.repository.WorkerRepository(database.workerDao()) }
    val attendanceRepository by lazy { com.example.khaata.data.repository.AttendanceRepository(database.attendanceDao()) }
    val workerCashRepository by lazy { com.example.khaata.data.repository.WorkerCashRepository(database.workerCashDao()) }
    val wagePaymentAllocationRepository by lazy { com.example.khaata.data.repository.WagePaymentAllocationRepository(database.wagePaymentAllocationDao()) }
    val wageSettlementRepository by lazy { com.example.khaata.data.repository.WageSettlementRepository(database.wageSettlementDao()) }
    val backupRepository by lazy { com.example.khaata.data.repository.BackupRepository(context.applicationContext, database) }
    val financeRepository by lazy { com.example.khaata.data.repository.FinanceRepository(context.applicationContext, database.financeDao()) }
    val staffAccessRepository by lazy { com.example.khaata.data.repository.StaffAccessRepository(database.staffAccessDao(), Pbkdf2PinHasher(), { pinRepository.pinInUse(it) }) }
    val pinRepository: PinRepository by lazy { OfflinePinRepository(KeystorePinStore(context), Pbkdf2PinHasher(), staffCredentials = { database.staffAccessDao().credentials() }) }
}
