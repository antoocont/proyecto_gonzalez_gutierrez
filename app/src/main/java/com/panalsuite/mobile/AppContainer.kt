package com.panalsuite.mobile

import android.content.Context
import androidx.room.withTransaction
import com.panalsuite.mobile.data.local.DatabaseSeeder
import com.panalsuite.mobile.data.local.PanalSuiteDatabase
import com.panalsuite.mobile.data.local.SessionManager
import com.panalsuite.mobile.data.remote.RetrofitFactory
import com.panalsuite.mobile.data.remote.holiday.HolidayApi
import com.panalsuite.mobile.data.remote.ticket.TicketApi
import com.panalsuite.mobile.data.remote.user.UserApi
import com.panalsuite.mobile.data.repository.AuthRepository
import com.panalsuite.mobile.data.repository.HolidayRepository
import com.panalsuite.mobile.data.repository.TicketRepository
import com.panalsuite.mobile.notifications.AndroidTicketNotifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async

class AppContainer(context: Context) {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val database = PanalSuiteDatabase.getInstance(context)
    private val seedJob = applicationScope.async { DatabaseSeeder(database).seedIfEmpty() }

    private val ticketApi: TicketApi =
        RetrofitFactory.create(BuildConfig.TICKET_SERVICE_URL).create(TicketApi::class.java)

    private val userApi: UserApi =
        RetrofitFactory.create(BuildConfig.USER_SERVICE_URL).create(UserApi::class.java)

    private val holidayApi: HolidayApi =
        RetrofitFactory.create(HolidayApi.BASE_URL).create(HolidayApi::class.java)

    val sessionManager = SessionManager(context)

    val ticketNotifier = AndroidTicketNotifier(context)

    val authRepository = AuthRepository(
        userDao = database.userDao(),
        sessionManager = sessionManager,
        userApi = userApi,
        awaitDatabaseReady = { seedJob.await() }
    )

    val ticketRepository = TicketRepository(
        ticketDao = database.ticketDao(),
        commentDao = database.commentDao(),
        historyDao = database.historyDao(),
        userDao = database.userDao(),
        ticketApi = ticketApi,
        runInTransaction = { block -> database.withTransaction { block() } }
    )

    val holidayRepository = HolidayRepository(holidayApi)
}