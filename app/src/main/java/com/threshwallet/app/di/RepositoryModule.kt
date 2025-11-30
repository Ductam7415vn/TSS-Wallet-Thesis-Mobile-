package com.threshwallet.app.di

import com.threshwallet.app.data.repository.UserRepositoryImpl
import com.threshwallet.app.data.repository.ethereum.EthereumRepositoryImpl
import com.threshwallet.app.data.repository.tss.KeyGenRepositoryImpl
import com.threshwallet.app.data.repository.tss.SigningRepositoryImpl
import com.threshwallet.app.domain.repository.UserRepository
import com.threshwallet.app.domain.repository.ethereum.EthereumRepository
import com.threshwallet.app.domain.repository.tss.KeyGenRepository
import com.threshwallet.app.domain.repository.tss.SigningRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Module for binding Repository interfaces to their implementations
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindUserRepository(
        impl: UserRepositoryImpl
    ): UserRepository

    @Binds
    @Singleton
    abstract fun bindKeyGenRepository(
        impl: KeyGenRepositoryImpl
    ): KeyGenRepository

    @Binds
    @Singleton
    abstract fun bindSigningRepository(
        impl: SigningRepositoryImpl
    ): SigningRepository

    @Binds
    @Singleton
    abstract fun bindEthereumRepository(
        impl: EthereumRepositoryImpl
    ): EthereumRepository
}
