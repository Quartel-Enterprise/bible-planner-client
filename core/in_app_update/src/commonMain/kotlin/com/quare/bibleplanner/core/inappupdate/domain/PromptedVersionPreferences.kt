package com.quare.bibleplanner.core.inappupdate.domain

import com.quare.bibleplanner.core.inappupdate.domain.model.PromptedVersionModel

interface PromptedVersionPreferences {
    suspend fun getPromptedVersion(): PromptedVersionModel?

    suspend fun setPromptedVersion(promptedVersion: PromptedVersionModel)
}
