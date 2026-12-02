package com.androcoder.di

import android.content.Context
import com.androcoder.core.network.HttpClientProvider
import com.androcoder.data.db.AccountDao
import com.androcoder.data.db.AndroCoderDatabase
import com.androcoder.data.db.ConversationDao
import com.androcoder.data.db.MessageDao
import com.androcoder.data.db.ProjectDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AndroCoderDatabase =
        AndroCoderDatabase.build(context)

    @Provides fun provideAccountDao(db: AndroCoderDatabase): AccountDao = db.accountDao()
    @Provides fun provideConversationDao(db: AndroCoderDatabase): ConversationDao = db.conversationDao()
    @Provides fun provideMessageDao(db: AndroCoderDatabase): MessageDao = db.messageDao()
    @Provides fun provideProjectDao(db: AndroCoderDatabase): ProjectDao = db.projectDao()

    @Provides
    @Singleton
    fun provideHttpClient(provider: HttpClientProvider): HttpClient = provider.create()
}