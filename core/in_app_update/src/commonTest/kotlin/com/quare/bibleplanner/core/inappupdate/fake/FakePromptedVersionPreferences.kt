package com.quare.bibleplanner.core.inappupdate.fake

import com.quare.bibleplanner.core.inappupdate.domain.PromptedVersionPreferences
import com.quare.bibleplanner.core.inappupdate.domain.model.PromptedVersionModel

internal class FakePromptedVersionPreferences(
    private var promptedVersion: PromptedVersionModel?,
) : PromptedVersionPreferences {
    override suspend fun getPromptedVersion(): PromptedVersionModel? = promptedVersion

    override suspend fun setPromptedVersion(promptedVersion: PromptedVersionModel) {
        this.promptedVersion = promptedVersion
    }
}
