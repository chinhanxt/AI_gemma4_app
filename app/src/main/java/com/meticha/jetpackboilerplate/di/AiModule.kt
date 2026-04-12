package com.meticha.jetpackboilerplate.di

import com.meticha.jetpackboilerplate.ai.GemmaInferenceService
import com.meticha.jetpackboilerplate.ai.GemmaModelManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AiModule {

    @Provides
    @Singleton
    fun provideGemmaInferenceService(
        modelManager: GemmaModelManager
    ): GemmaInferenceService = GemmaInferenceService(modelManager)
}
