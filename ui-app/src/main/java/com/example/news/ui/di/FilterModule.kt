package com.example.news.ui.di

import com.example.news.ui.presentation.filters.FilterControl
import com.example.news.ui.presentation.filters.RatingFilterControl
import com.example.news.ui.presentation.filters.TitleQueryFilterControl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
abstract class FilterModule {

    @Binds
    @IntoSet
    abstract fun bindTitleQueryFilter(impl: TitleQueryFilterControl): FilterControl

    @Binds
    @IntoSet
    abstract fun bindRatingFilter(impl: RatingFilterControl): FilterControl
}
