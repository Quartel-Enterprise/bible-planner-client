package com.quare.bibleplanner.wear.nowplaying

import android.content.Context
import android.content.Intent
import com.quare.bibleplanner.wear.WearActivity

private const val OPEN_PLAYER_ACTION = "com.quare.bibleplanner.wear.OPEN_PLAYER"

// Why: it doesn't say which player, since the app only finds out what is playing when the person taps.
internal fun createOpenPlayerIntent(context: Context): Intent = Intent(
    context,
    WearActivity::class.java,
).setAction(OPEN_PLAYER_ACTION)

internal fun Intent.isOpenPlayer(): Boolean = action == OPEN_PLAYER_ACTION
