package com.quare.bibleplanner.tools.agentcli.command

import com.quare.bibleplanner.core.devsignin.domain.model.TestAccount

internal fun getTestAccountNames(): String = TestAccount.entries.joinToString(separator = "|") { account ->
    account.name.lowercase()
}
