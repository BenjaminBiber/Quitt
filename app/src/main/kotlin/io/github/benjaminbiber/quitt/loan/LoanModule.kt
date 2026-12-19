package io.github.benjaminbiber.quitt.loan

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers

@Module
@InstallIn(SingletonComponent::class)
object LoanModule {
    @Provides
    @Singleton
    fun loanPhotos(@ApplicationContext context: Context, clock: Clock): LoanPhotos =
        FileLoanPhotos(context, Dispatchers.IO, clock)
}
