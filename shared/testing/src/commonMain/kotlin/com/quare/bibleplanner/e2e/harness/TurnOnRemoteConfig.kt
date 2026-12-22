package com.quare.bibleplanner.e2e.harness

import org.koin.core.Koin

/** For the `arrange` of a flow about something the remote config keeps off by default. */
fun Koin.turnOnRemoteConfig(key: String) {
    get<DefaultValuesRemoteConfigDataSource>().turnOn(key)
}
