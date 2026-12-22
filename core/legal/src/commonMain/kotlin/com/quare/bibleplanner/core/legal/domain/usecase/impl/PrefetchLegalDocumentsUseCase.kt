package com.quare.bibleplanner.core.legal.domain.usecase.impl

import com.quare.bibleplanner.core.legal.domain.repository.LegalRepository
import com.quare.bibleplanner.core.legal.domain.usecase.PrefetchLegalDocuments
import com.quare.bibleplanner.core.model.legal.LegalPage
import com.quare.bibleplanner.core.provider.language.domain.usecase.GetAppLanguageFlow
import com.quare.bibleplanner.core.provider.platform.Platform
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

internal class PrefetchLegalDocumentsUseCase(
    private val platform: Platform,
    private val getAppLanguageFlow: GetAppLanguageFlow,
    private val repository: LegalRepository,
) : PrefetchLegalDocuments {
    override suspend fun invoke() {
        // Why: the web opens the site's own pages and never draws the texts itself.
        if (platform == Platform.Web) return
        getAppLanguageFlow().distinctUntilChanged().collectLatest { language ->
            /*
             * Why: side by side, so a slow or failing page never holds the other one back, and the result is not
             * looked at.
             */
            coroutineScope {
                LegalPage.entries.forEach { page ->
                    launch {
                        repository.refreshDocument(
                            page = page,
                            language = language,
                        )
                    }
                }
            }
        }
    }
}
