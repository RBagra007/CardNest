package com.cardnest.vault.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.cardnest.vault.data.dao.BankDao
import com.cardnest.vault.data.dao.CreditCardDao
import com.cardnest.vault.data.dao.EmiReminderDao
import com.cardnest.vault.data.dao.LoanDao
import com.cardnest.vault.data.dao.PaymentHistoryDao
import com.cardnest.vault.data.dao.SubscriptionDao
import com.cardnest.vault.data.entity.BankEntity
import com.cardnest.vault.data.entity.BankVariantEntity
import com.cardnest.vault.data.entity.CreditCardEntity
import com.cardnest.vault.data.entity.EmiReminderEntity
import com.cardnest.vault.data.entity.LoanEntity
import com.cardnest.vault.data.entity.PaymentHistoryEntity
import com.cardnest.vault.data.entity.SubscriptionEntity
import com.cardnest.vault.security.KeystoreManager
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

/**
 * Encrypted local Room database backed by SQLCipher (AES-256).
 *
 * Schema v6 adds:
 * - `subscriptions` table for recurring subscriptions tracker.
 * - Per-card forex markup %, monthly spending cap, and annual ROI fields.
 * - EMI/Loan foreclosure charge % and per-installment paid state CSV.
 */
@Database(
    entities = [
        CreditCardEntity::class,
        EmiReminderEntity::class,
        BankEntity::class,
        BankVariantEntity::class,
        LoanEntity::class,
        PaymentHistoryEntity::class,
        SubscriptionEntity::class
    ],
    version = 6,
    exportSchema = true
)
abstract class CardNestDatabase : RoomDatabase() {

    abstract fun creditCardDao(): CreditCardDao
    abstract fun emiReminderDao(): EmiReminderDao
    abstract fun bankDao(): BankDao
    abstract fun loanDao(): LoanDao
    abstract fun paymentHistoryDao(): PaymentHistoryDao
    abstract fun subscriptionDao(): SubscriptionDao

    companion object {
        const val DATABASE_NAME = "cardnest_vault.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE credit_cards ADD COLUMN variant_name TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE credit_cards ADD COLUMN grace_days_after_statement INTEGER NOT NULL DEFAULT 20")
                db.execSQL("ALTER TABLE credit_cards ADD COLUMN auto_calc_due_date INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE credit_cards ADD COLUMN is_lifetime_free INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE credit_cards ADD COLUMN is_active INTEGER NOT NULL DEFAULT 1")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS banks (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        default_grace_days INTEGER NOT NULL,
                        color_preset_key TEXT NOT NULL,
                        customer_care_number TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_banks_name ON banks (name)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS bank_variants (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        bank_id INTEGER NOT NULL,
                        variant_name TEXT NOT NULL,
                        default_network TEXT NOT NULL,
                        default_is_lifetime_free INTEGER NOT NULL,
                        default_annual_fee REAL NOT NULL,
                        default_waiver_target REAL NOT NULL,
                        FOREIGN KEY(bank_id) REFERENCES banks(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_bank_variants_bank_id ON bank_variants (bank_id)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_bank_variants_bank_id_variant_name ON bank_variants (bank_id, variant_name)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE credit_cards ADD COLUMN cvv TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE credit_cards ADD COLUMN previous_due_epoch_day INTEGER")
                db.execSQL("ALTER TABLE credit_cards ADD COLUMN previous_billed_balance REAL")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS loans (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        lender_name TEXT NOT NULL,
                        loan_type TEXT NOT NULL,
                        linked_card_id INTEGER,
                        principal_amount REAL NOT NULL,
                        interest_rate_percent REAL NOT NULL,
                        monthly_emi REAL NOT NULL,
                        due_day INTEGER NOT NULL,
                        total_months INTEGER NOT NULL,
                        remaining_months INTEGER NOT NULL,
                        outstanding_balance REAL NOT NULL,
                        last_paid_year_month TEXT,
                        notes TEXT NOT NULL,
                        created_at_epoch_ms INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE credit_cards ADD COLUMN best_category TEXT NOT NULL DEFAULT 'General'")
                db.execSQL("ALTER TABLE credit_cards ADD COLUMN reward_points INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE credit_cards ADD COLUMN point_value_inr REAL NOT NULL DEFAULT 0.25")
                db.execSQL("ALTER TABLE credit_cards ADD COLUMN reward_expiry_epoch_day INTEGER")
                db.execSQL("ALTER TABLE credit_cards ADD COLUMN domestic_lounge_total INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE credit_cards ADD COLUMN domestic_lounge_used INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE credit_cards ADD COLUMN intl_lounge_total INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE credit_cards ADD COLUMN intl_lounge_used INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE credit_cards ADD COLUMN lounge_reset_period TEXT NOT NULL DEFAULT 'Quarterly'")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS payment_history (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        item_type TEXT NOT NULL,
                        ref_id INTEGER NOT NULL,
                        title TEXT NOT NULL,
                        subtitle TEXT NOT NULL,
                        amount REAL NOT NULL,
                        paid_epoch_day INTEGER NOT NULL,
                        due_epoch_day INTEGER,
                        was_on_time INTEGER NOT NULL,
                        recorded_at_epoch_ms INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE emi_reminders ADD COLUMN principal_amount REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE emi_reminders ADD COLUMN interest_rate_percent REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE emi_reminders ADD COLUMN processing_fee REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE emi_reminders ADD COLUMN first_emi_epoch_day INTEGER")
                db.execSQL("ALTER TABLE emi_reminders ADD COLUMN total_months INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE emi_reminders ADD COLUMN paid_months INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE emi_reminders ADD COLUMN notes TEXT NOT NULL DEFAULT ''")
                db.execSQL("UPDATE emi_reminders SET total_months = MAX(1, remaining_months)")

                db.execSQL("ALTER TABLE loans ADD COLUMN processing_fee REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE loans ADD COLUMN first_emi_epoch_day INTEGER")
                db.execSQL("ALTER TABLE loans ADD COLUMN paid_months INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE loans SET paid_months = MAX(0, total_months - remaining_months)")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE credit_cards ADD COLUMN forex_markup_percent REAL NOT NULL DEFAULT 3.5")
                db.execSQL("ALTER TABLE credit_cards ADD COLUMN monthly_spend_cap REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE credit_cards ADD COLUMN current_month_spend REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE credit_cards ADD COLUMN spend_cap_year_month TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE credit_cards ADD COLUMN annual_cashback_earned REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE credit_cards ADD COLUMN domestic_lounge_value_inr REAL NOT NULL DEFAULT 1000.0")
                db.execSQL("ALTER TABLE credit_cards ADD COLUMN intl_lounge_value_inr REAL NOT NULL DEFAULT 2500.0")

                db.execSQL("ALTER TABLE emi_reminders ADD COLUMN foreclosure_charge_percent REAL NOT NULL DEFAULT 3.0")
                db.execSQL("ALTER TABLE emi_reminders ADD COLUMN paid_installments_csv TEXT NOT NULL DEFAULT ''")

                db.execSQL("ALTER TABLE loans ADD COLUMN foreclosure_charge_percent REAL NOT NULL DEFAULT 2.0")
                db.execSQL("ALTER TABLE loans ADD COLUMN paid_installments_csv TEXT NOT NULL DEFAULT ''")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS subscriptions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        amount REAL NOT NULL,
                        billing_cycle TEXT NOT NULL DEFAULT 'MONTHLY',
                        linked_card_id INTEGER,
                        next_renewal_epoch_day INTEGER NOT NULL,
                        category TEXT NOT NULL DEFAULT 'Entertainment',
                        is_active INTEGER NOT NULL DEFAULT 1,
                        auto_pay INTEGER NOT NULL DEFAULT 1,
                        notes TEXT NOT NULL DEFAULT ''
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var instance: CardNestDatabase? = null

        @Volatile
        private var nativeLibLoaded = false

        private fun ensureSqlCipherLoaded() {
            if (!nativeLibLoaded) {
                synchronized(this) {
                    if (!nativeLibLoaded) {
                        System.loadLibrary("sqlcipher")
                        nativeLibLoaded = true
                    }
                }
            }
        }

        fun getInstance(context: Context, keystoreManager: KeystoreManager): CardNestDatabase {
            return instance ?: synchronized(this) {
                instance ?: buildDatabase(context.applicationContext, keystoreManager).also {
                    instance = it
                }
            }
        }

        private fun buildDatabase(
            context: Context,
            keystoreManager: KeystoreManager
        ): CardNestDatabase {
            ensureSqlCipherLoaded()

            val passphraseBytes = keystoreManager.getOrCreateDatabasePassphrase()
            val factory = SupportOpenHelperFactory(passphraseBytes)

            return try {
                Room.databaseBuilder(
                    context,
                    CardNestDatabase::class.java,
                    DATABASE_NAME
                )
                    .openHelperFactory(factory)
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .build()
            } finally {
                KeystoreManager.wipe(passphraseBytes)
            }
        }

        @Synchronized
        fun destroyVault(context: Context, keystoreManager: KeystoreManager) {
            instance?.close()
            instance = null
            context.deleteDatabase(DATABASE_NAME)
            context.deleteDatabase("$DATABASE_NAME-wal")
            context.deleteDatabase("$DATABASE_NAME-shm")
            keystoreManager.clearDatabasePassphrase()
        }
    }
}
