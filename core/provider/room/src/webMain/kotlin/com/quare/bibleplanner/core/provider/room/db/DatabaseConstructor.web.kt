package com.quare.bibleplanner.core.provider.room.db

import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.web.WebWorkerSQLiteDriver
import com.quare.bibleplanner.core.provider.room.utils.DatabaseUtils
import org.w3c.dom.Worker

fun getDatabaseBuilder(): RoomDatabase.Builder<AppDatabase> = Room
    .databaseBuilder<AppDatabase>(name = DatabaseUtils.PATH)
    .setDriver(WebWorkerSQLiteDriver(createSqliteWorker()))

/*
 * Why: a page the browser keeps for back/forward (the one that left for the sign-in provider) would keep its worker,
 * and with it the exclusive handles of the database, so the page that comes back from the sign-in couldn't open it.
 * The worker is ended when the page is kept, and a page shown again from that cache reloads to get a new one.
 */
@OptIn(ExperimentalWasmJsInterop::class)
private fun createSqliteWorker(): Worker = js(
    """(() => {
        const worker = new Worker(new URL("bibleplanner-sqlite-worker/worker.js", import.meta.url), { type: "module" });
        addEventListener("pagehide", (event) => { if (event.persisted) worker.terminate(); });
        addEventListener("pageshow", (event) => { if (event.persisted) location.reload(); });
        return worker;
    })()""",
)
