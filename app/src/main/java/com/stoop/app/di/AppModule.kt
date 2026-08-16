package com.stoop.app.di

import android.content.Context
import androidx.room.Room
import com.stoop.app.data.AppInitializer
import com.stoop.app.data.AuthRepository
import com.stoop.app.data.ChatRepository
import com.stoop.app.data.HiddenRepository
import com.stoop.app.data.ListingRepository
import com.stoop.app.data.NeighborRepository
import com.stoop.app.data.SavedRepository
import com.stoop.app.data.demo.DemoAuthRepository
import com.stoop.app.data.demo.DemoChatRepository
import com.stoop.app.data.demo.DemoHiddenRepository
import com.stoop.app.data.demo.DemoInitializer
import com.stoop.app.data.demo.DemoListingRepository
import com.stoop.app.data.demo.DemoNeighborRepository
import com.stoop.app.data.demo.DemoSavedRepository
import com.stoop.app.data.local.HiddenDao
import com.stoop.app.data.local.ListingDao
import com.stoop.app.data.local.NeighborDao
import com.stoop.app.data.local.SavedDao
import com.stoop.app.data.local.StoopDatabase
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppBindings {
    @Binds abstract fun auth(impl: DemoAuthRepository): AuthRepository
    @Binds abstract fun neighbors(impl: DemoNeighborRepository): NeighborRepository
    @Binds abstract fun listings(impl: DemoListingRepository): ListingRepository
    @Binds abstract fun saved(impl: DemoSavedRepository): SavedRepository
    @Binds abstract fun hidden(impl: DemoHiddenRepository): HiddenRepository
    @Binds abstract fun chat(impl: DemoChatRepository): ChatRepository
    @Binds abstract fun initializer(impl: DemoInitializer): AppInitializer
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): StoopDatabase =
        Room.databaseBuilder(context, StoopDatabase::class.java, "stoop-demo.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun neighbors(db: StoopDatabase): NeighborDao = db.neighbors()

    @Provides
    fun listings(db: StoopDatabase): ListingDao = db.listings()

    @Provides
    fun saved(db: StoopDatabase): SavedDao = db.saved()

    @Provides
    fun hidden(db: StoopDatabase): HiddenDao = db.hidden()
}
