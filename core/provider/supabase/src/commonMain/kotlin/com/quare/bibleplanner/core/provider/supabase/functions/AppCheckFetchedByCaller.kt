package com.quare.bibleplanner.core.provider.supabase.functions

import io.ktor.util.AttributeKey

/*
 * Why: a caller that already asked App Check for a token (the episode function, with its longer wait) marks the
 * request, so a token that didn't come isn't asked for a second time.
 */
val AppCheckFetchedByCaller: AttributeKey<Unit> = AttributeKey(name = "AppCheckFetchedByCaller")
