package com.example.khaata.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [AppMetadataEntity::class, ProjectEntity::class, ProjectPhotoEntity::class, WorkerEntity::class, WorkerAssignmentEntity::class, WorkerRateEntity::class, AttendanceEntity::class, WorkerCashEntity::class, WagePaymentAllocationEntity::class, WageSettlementEntity::class, AdvanceAllocationEntity::class, WageAdjustmentEntity::class, FinanceTransactionEntity::class, FinancePhotoEntity::class, LaborPostingEntity::class, StaffAccessEntity::class], version = 11, exportSchema = true)
abstract class KhaataDatabase : RoomDatabase() {
    abstract fun appMetadataDao(): AppMetadataDao
    abstract fun projectDao(): ProjectDao
    abstract fun workerDao(): WorkerDao
    abstract fun attendanceDao(): AttendanceDao
    abstract fun workerCashDao(): WorkerCashDao
    abstract fun wagePaymentAllocationDao(): WagePaymentAllocationDao
    abstract fun wageSettlementDao(): WageSettlementDao
    abstract fun financeDao(): FinanceDao
    abstract fun staffAccessDao(): StaffAccessDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `projects` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `location` TEXT NOT NULL, `clientName` TEXT NOT NULL, `clientContact` TEXT NOT NULL, `budgetMinor` INTEGER, `contractMinor` INTEGER, `startDate` TEXT NOT NULL, `endDate` TEXT NOT NULL, `description` TEXT NOT NULL, `notes` TEXT NOT NULL, `status` TEXT NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `project_photos` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `projectId` INTEGER NOT NULL, `fileName` TEXT NOT NULL, FOREIGN KEY(`projectId`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_project_photos_projectId` ON `project_photos` (`projectId`)")
            }
        }
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `workers` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `phone` TEXT NOT NULL, `trade` TEXT NOT NULL, `dailyRateMinor` INTEGER NOT NULL, `archived` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `worker_assignments` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `workerId` INTEGER NOT NULL, `projectId` INTEGER NOT NULL, `startedAt` INTEGER NOT NULL, `endedAt` INTEGER, FOREIGN KEY(`workerId`) REFERENCES `workers`(`id`) ON UPDATE NO ACTION ON DELETE NO ACTION, FOREIGN KEY(`projectId`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE NO ACTION)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_worker_assignments_workerId` ON `worker_assignments` (`workerId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_worker_assignments_projectId` ON `worker_assignments` (`projectId`)")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS `one_active_assignment_per_worker` BEFORE INSERT ON `worker_assignments` WHEN NEW.`endedAt` IS NULL AND EXISTS (SELECT 1 FROM `worker_assignments` WHERE `workerId` = NEW.`workerId` AND `endedAt` IS NULL) BEGIN SELECT RAISE(ABORT, 'worker already assigned'); END")
                db.execSQL("CREATE TABLE IF NOT EXISTS `worker_rates` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `workerId` INTEGER NOT NULL, `rateMinor` INTEGER NOT NULL, `effectiveAt` INTEGER NOT NULL, FOREIGN KEY(`workerId`) REFERENCES `workers`(`id`) ON UPDATE NO ACTION ON DELETE NO ACTION)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_worker_rates_workerId` ON `worker_rates` (`workerId`)")
            }
        }
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `attendance` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `workerId` INTEGER NOT NULL, `projectId` INTEGER NOT NULL, `date` TEXT NOT NULL, `status` TEXT NOT NULL, `dailyRateMinor` INTEGER NOT NULL, `halfDayMinor` INTEGER, FOREIGN KEY(`workerId`) REFERENCES `workers`(`id`) ON UPDATE NO ACTION ON DELETE NO ACTION, FOREIGN KEY(`projectId`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE NO ACTION)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_attendance_workerId_projectId_date` ON `attendance` (`workerId`, `projectId`, `date`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_attendance_projectId` ON `attendance` (`projectId`)")
            }
        }
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `worker_cash` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `workerId` INTEGER NOT NULL, `projectId` INTEGER NOT NULL, `date` TEXT NOT NULL, `kind` TEXT NOT NULL, `amountMinor` INTEGER NOT NULL, FOREIGN KEY(`workerId`) REFERENCES `workers`(`id`) ON UPDATE NO ACTION ON DELETE NO ACTION, FOREIGN KEY(`projectId`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE NO ACTION)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_worker_cash_workerId` ON `worker_cash` (`workerId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_worker_cash_projectId` ON `worker_cash` (`projectId`)")
            }
        }
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `wage_payment_allocations` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `paymentId` INTEGER NOT NULL, `periodStart` TEXT NOT NULL, `amountMinor` INTEGER NOT NULL, FOREIGN KEY(`paymentId`) REFERENCES `worker_cash`(`id`) ON UPDATE NO ACTION ON DELETE NO ACTION)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_wage_payment_allocations_paymentId` ON `wage_payment_allocations` (`paymentId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_wage_payment_allocations_periodStart` ON `wage_payment_allocations` (`periodStart`)")
            }
        }
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `wage_settlements` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `workerId` INTEGER NOT NULL, `projectId` INTEGER NOT NULL, `periodStart` TEXT NOT NULL, `periodEndExclusive` TEXT NOT NULL, `settledDate` TEXT NOT NULL, `grossMinor` INTEGER NOT NULL, FOREIGN KEY(`workerId`) REFERENCES `workers`(`id`) ON UPDATE NO ACTION ON DELETE NO ACTION, FOREIGN KEY(`projectId`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE NO ACTION)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_wage_settlements_workerId_projectId_periodStart` ON `wage_settlements` (`workerId`, `projectId`, `periodStart`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_wage_settlements_projectId` ON `wage_settlements` (`projectId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `advance_allocations` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `advanceId` INTEGER NOT NULL, `settlementId` INTEGER NOT NULL, `amountMinor` INTEGER NOT NULL, FOREIGN KEY(`advanceId`) REFERENCES `worker_cash`(`id`) ON UPDATE NO ACTION ON DELETE NO ACTION, FOREIGN KEY(`settlementId`) REFERENCES `wage_settlements`(`id`) ON UPDATE NO ACTION ON DELETE NO ACTION)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_advance_allocations_advanceId` ON `advance_allocations` (`advanceId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_advance_allocations_settlementId` ON `advance_allocations` (`settlementId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `wage_adjustments` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `settlementId` INTEGER NOT NULL, `date` TEXT NOT NULL, `previousStatus` TEXT, `previousHalfDayMinor` INTEGER, `newStatus` TEXT NOT NULL, `newHalfDayMinor` INTEGER, `rateMinor` INTEGER NOT NULL, `deltaMinor` INTEGER NOT NULL, `reviewedAt` INTEGER NOT NULL, FOREIGN KEY(`settlementId`) REFERENCES `wage_settlements`(`id`) ON UPDATE NO ACTION ON DELETE NO ACTION)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_wage_adjustments_settlementId` ON `wage_adjustments` (`settlementId`)")
            }
        }
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `finance_transactions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `projectId` INTEGER NOT NULL, `kind` TEXT NOT NULL, `amountMinor` INTEGER NOT NULL, `date` TEXT NOT NULL, `category` TEXT NOT NULL, `reference` TEXT NOT NULL, `notes` TEXT NOT NULL, FOREIGN KEY(`projectId`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE NO ACTION)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_finance_transactions_projectId` ON `finance_transactions` (`projectId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `finance_photos` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `transactionId` INTEGER NOT NULL, `fileName` TEXT NOT NULL, FOREIGN KEY(`transactionId`) REFERENCES `finance_transactions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_finance_photos_transactionId` ON `finance_photos` (`transactionId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `labor_postings` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `projectId` INTEGER NOT NULL, `workerId` INTEGER NOT NULL, `periodStart` TEXT NOT NULL, `postedDate` TEXT NOT NULL, `amountMinor` INTEGER NOT NULL, FOREIGN KEY(`projectId`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE NO ACTION, FOREIGN KEY(`workerId`) REFERENCES `workers`(`id`) ON UPDATE NO ACTION ON DELETE NO ACTION)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_labor_postings_projectId` ON `labor_postings` (`projectId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_labor_postings_workerId` ON `labor_postings` (`workerId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_labor_postings_projectId_workerId_periodStart` ON `labor_postings` (`projectId`, `workerId`, `periodStart`)")
            }
        }
        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `projects` ADD COLUMN `progressPercent` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `projects` ADD COLUMN `currentStage` TEXT NOT NULL DEFAULT ''")
            }
        }
        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `app_metadata` ADD COLUMN `ownerName` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `app_metadata` ADD COLUMN `businessName` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `app_metadata` ADD COLUMN `ownerPhone` TEXT NOT NULL DEFAULT ''")
            }
        }
        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `staff_access` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `salt` BLOB NOT NULL, `digest` BLOB NOT NULL)")
            }
        }
        fun create(context: Context): KhaataDatabase = Room.databaseBuilder(
            context.applicationContext,
            KhaataDatabase::class.java,
            "khaata.db",
        ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11).addCallback(object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TRIGGER IF NOT EXISTS `one_active_assignment_per_worker` BEFORE INSERT ON `worker_assignments` WHEN NEW.`endedAt` IS NULL AND EXISTS (SELECT 1 FROM `worker_assignments` WHERE `workerId` = NEW.`workerId` AND `endedAt` IS NULL) BEGIN SELECT RAISE(ABORT, 'worker already assigned'); END")
            }
        }).build() // Future schema changes require explicit, tested migrations.
    }
}
