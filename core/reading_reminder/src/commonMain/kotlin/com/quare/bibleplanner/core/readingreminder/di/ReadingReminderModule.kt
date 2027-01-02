package com.quare.bibleplanner.core.readingreminder.di

import com.quare.bibleplanner.core.readingreminder.data.repository.ReadingReminderOfferRepositoryImpl
import com.quare.bibleplanner.core.readingreminder.data.repository.ReadingReminderRepositoryImpl
import com.quare.bibleplanner.core.readingreminder.domain.mapper.UnreadReadingRemindersMapper
import com.quare.bibleplanner.core.readingreminder.domain.repository.ReadingReminderOfferRepository
import com.quare.bibleplanner.core.readingreminder.domain.repository.ReadingReminderRepository
import com.quare.bibleplanner.core.readingreminder.domain.scheduler.ReadingReminderScheduler
import com.quare.bibleplanner.core.readingreminder.domain.scheduler.SilentReadingReminderScheduler
import com.quare.bibleplanner.core.readingreminder.domain.usecase.GetTodayReadingReminder
import com.quare.bibleplanner.core.readingreminder.domain.usecase.MarkReminderDayRead
import com.quare.bibleplanner.core.readingreminder.domain.usecase.ObserveActiveReadingReminder
import com.quare.bibleplanner.core.readingreminder.domain.usecase.ObserveReadingReminderSettings
import com.quare.bibleplanner.core.readingreminder.domain.usecase.ObserveUnreadReadingReminders
import com.quare.bibleplanner.core.readingreminder.domain.usecase.OpenReminderDay
import com.quare.bibleplanner.core.readingreminder.domain.usecase.SetReadingReminderEnabled
import com.quare.bibleplanner.core.readingreminder.domain.usecase.SetReadingReminderTime
import com.quare.bibleplanner.core.readingreminder.domain.usecase.SettleReadingReminderOffer
import com.quare.bibleplanner.core.readingreminder.domain.usecase.ShouldOfferReadingReminder
import com.quare.bibleplanner.core.readingreminder.domain.usecase.SnoozeReadingReminder
import com.quare.bibleplanner.core.readingreminder.domain.usecase.impl.GetTodayReadingReminderUseCase
import com.quare.bibleplanner.core.readingreminder.domain.usecase.impl.MarkReminderDayReadUseCase
import com.quare.bibleplanner.core.readingreminder.domain.usecase.impl.ObserveActiveReadingReminderUseCase
import com.quare.bibleplanner.core.readingreminder.domain.usecase.impl.ObserveReadingReminderSettingsUseCase
import com.quare.bibleplanner.core.readingreminder.domain.usecase.impl.ObserveUnreadReadingRemindersUseCase
import com.quare.bibleplanner.core.readingreminder.domain.usecase.impl.OpenReminderDayUseCase
import com.quare.bibleplanner.core.readingreminder.domain.usecase.impl.SetReadingReminderEnabledUseCase
import com.quare.bibleplanner.core.readingreminder.domain.usecase.impl.SetReadingReminderTimeUseCase
import com.quare.bibleplanner.core.readingreminder.domain.usecase.impl.SettleReadingReminderOfferUseCase
import com.quare.bibleplanner.core.readingreminder.domain.usecase.impl.ShouldOfferReadingReminderUseCase
import com.quare.bibleplanner.core.readingreminder.domain.usecase.impl.SnoozeReadingReminderUseCase
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val readingReminderModule = module {
    singleOf(::ReadingReminderRepositoryImpl).bind<ReadingReminderRepository>()
    singleOf(::ReadingReminderOfferRepositoryImpl).bind<ReadingReminderOfferRepository>()
    singleOf(::SilentReadingReminderScheduler).bind<ReadingReminderScheduler>()

    factoryOf(::ObserveReadingReminderSettingsUseCase).bind<ObserveReadingReminderSettings>()
    factoryOf(::ObserveActiveReadingReminderUseCase).bind<ObserveActiveReadingReminder>()
    factoryOf(::SetReadingReminderEnabledUseCase).bind<SetReadingReminderEnabled>()
    factoryOf(::SetReadingReminderTimeUseCase).bind<SetReadingReminderTime>()
    factoryOf(::UnreadReadingRemindersMapper)
    factoryOf(::ShouldOfferReadingReminderUseCase).bind<ShouldOfferReadingReminder>()
    factoryOf(::SettleReadingReminderOfferUseCase).bind<SettleReadingReminderOffer>()
    factoryOf(::GetTodayReadingReminderUseCase).bind<GetTodayReadingReminder>()
    factory<ObserveUnreadReadingReminders> {
        ObserveUnreadReadingRemindersUseCase(
            planRepository = get(),
            booksRepository = get(),
            getPlansByWeek = get(),
            unreadReadingRemindersMapper = get(),
        )
    }
    factoryOf(::MarkReminderDayReadUseCase).bind<MarkReminderDayRead>()
    factoryOf(::OpenReminderDayUseCase).bind<OpenReminderDay>()
    factoryOf(::SnoozeReadingReminderUseCase).bind<SnoozeReadingReminder>()
}
