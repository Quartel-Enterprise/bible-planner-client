package com.quare.bibleplanner.core.provider.supabase.functions

import io.ktor.client.plugins.api.ClientPlugin
import io.ktor.client.plugins.api.createClientPlugin

private const val PLUGIN_NAME = "EdgeFunctionHeaders"

// Why: on the client every function call goes through (invoke and the SSE streams), so a new function gets them too.
internal fun createEdgeFunctionHeadersPlugin(edgeFunctionHeaders: EdgeFunctionHeaders): ClientPlugin<Unit> =
    createClientPlugin(PLUGIN_NAME) {
        onRequest { request, _ -> edgeFunctionHeaders.applyTo(request) }
    }
