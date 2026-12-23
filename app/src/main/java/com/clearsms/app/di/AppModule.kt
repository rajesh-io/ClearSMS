package com.clearsms.app.di

import android.content.Context
import androidx.room.Room
import com.clearsms.app.data.local.db.BlockedSenderDao
import com.clearsms.app.data.local.db.CategoryOverrideDao
import com.clearsms.app.data.local.db.ClearSmsDatabase
import com.clearsms.app.data.local.db.ConversationDao
import com.clearsms.app.data.local.db.MessageDao
import com.clearsms.app.data.local.db.ReminderDao
import com.clearsms.app.data.local.db.SearchHistoryDao
import com.clearsms.app.data.local.db.TransactionRecordDao
import com.clearsms.app.data.local.db.TravelBookingDao
import com.clearsms.app.data.repository.SmsRepositoryImpl
import com.clearsms.app.domain.intelligence.ClassificationEngine
import com.clearsms.app.domain.intelligence.RuleBasedClassificationEngine
import com.clearsms.app.domain.repository.SmsRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): ClearSmsDatabase {
        return Room.databaseBuilder(
            context,
            ClearSmsDatabase::class.java,
            "clearsms.db"
        ).fallbackToDestructiveMigration().build()
    }

    @Provides fun provideMessageDao(db: ClearSmsDatabase): MessageDao = db.messageDao()
    @Provides fun provideConversationDao(db: ClearSmsDatabase): ConversationDao = db.conversationDao()
    @Provides fun provideReminderDao(db: ClearSmsDatabase): ReminderDao = db.reminderDao()
    @Provides fun provideTravelBookingDao(db: ClearSmsDatabase): TravelBookingDao = db.travelBookingDao()
    @Provides fun provideTransactionDao(db: ClearSmsDatabase): TransactionRecordDao = db.transactionRecordDao()
    @Provides fun provideBlockedSenderDao(db: ClearSmsDatabase): BlockedSenderDao = db.blockedSenderDao()
    @Provides fun provideCategoryOverrideDao(db: ClearSmsDatabase): CategoryOverrideDao = db.categoryOverrideDao()
    @Provides fun provideSearchHistoryDao(db: ClearSmsDatabase): SearchHistoryDao = db.searchHistoryDao()

    @Provides
    @Singleton
    fun provideClassificationEngine(): ClassificationEngine = RuleBasedClassificationEngine()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindSmsRepository(impl: SmsRepositoryImpl): SmsRepository
}
