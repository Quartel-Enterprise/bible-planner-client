package com.quare.bibleplanner.core.search.domain.usecase.impl

import com.quare.bibleplanner.core.search.domain.model.NameMatchCorrection
import com.quare.bibleplanner.core.search.domain.model.NameMatchResult
import com.quare.bibleplanner.core.search.domain.text.NameCloseness
import com.quare.bibleplanner.core.search.domain.text.countEdits
import com.quare.bibleplanner.core.search.domain.text.toSearchText
import com.quare.bibleplanner.core.search.domain.text.toSoundKey
import com.quare.bibleplanner.core.search.domain.usecase.MatchNames
import kotlin.math.abs

class MatchNamesUseCase : MatchNames {
    override fun <K : Any> invoke(
        query: String,
        names: Map<K, String>,
    ): NameMatchResult<K> {
        val searchNames = names.mapValues { (_, name) -> name.toSearchText() }
        val typed = query.toSearchText()
        // Why: text made only of punctuation searches for nothing, rather than for every name.
        if (typed.isEmpty() && query.isNotBlank()) {
            return NameMatchResult(
                ids = emptyList(),
                correction = null,
                searchedText = typed,
            )
        }
        val typedLetters = typed.replace(
            oldValue = " ",
            newValue = "",
        )
        // Why: "1john" is spelled right, just without the space, so it matches exactly rather than as a typo.
        val exactIds = searchNames.findIdsContaining(typed).ifEmpty {
            searchNames.findIdsContaining(
                text = typedLetters,
                ignoreSpaces = true,
            )
        }
        // Why: an exact match always wins, so a typo is only looked for when nothing matched as typed.
        if (exactIds.isNotEmpty()) {
            return NameMatchResult(
                ids = exactIds,
                correction = null,
                searchedText = typed,
            )
        }
        val allowedEdits = typedLetters.getAllowedEdits()
        if (allowedEdits == 0) {
            return NameMatchResult(
                ids = emptyList(),
                correction = null,
                searchedText = typed,
            )
        }
        val typedSoundKey = typedLetters.toSoundKey()
        val closestFirst = searchNames
            .mapNotNull { (id, name) ->
                typedLetters
                    .getClosenessTo(
                        typedSoundKey = typedSoundKey,
                        name = name,
                    ).takeIf { closeness -> closeness.edits <= allowedEdits }
                    ?.let { closeness -> id to closeness }
            }.sortedBy { (_, closeness) -> closeness }
        val (bestId, bestCloseness) = closestFirst.firstOrNull() ?: return NameMatchResult(
            ids = emptyList(),
            correction = null,
            searchedText = typed,
        )
        val ids = searchNames.findIdsNamed(searchNames.getValue(bestId))
        val alternatives = closestFirst
            .drop(1)
            .filter { (id, closeness) -> closeness.edits == bestCloseness.edits && id !in ids }
            .map { (id, _) -> id }
        return NameMatchResult(
            ids = ids,
            correction = NameMatchCorrection(
                id = bestId,
                alternatives = alternatives,
            ),
            searchedText = typed,
        )
    }

    private fun <K : Any> Map<K, String>.findIdsContaining(
        text: String,
        ignoreSpaces: Boolean = false,
    ): List<K> = filterValues { name ->
        val comparedName = if (ignoreSpaces) {
            name.replace(
                oldValue = " ",
                newValue = "",
            )
        } else {
            name
        }
        comparedName.contains(text)
    }.keys.toList()

    // Why: the corrected name brings its numbered names ("joao" → 1 João), not every name that merely contains it.
    private fun <K : Any> Map<K, String>.findIdsNamed(name: String): List<K> = filterValues { candidate ->
        candidate == name || candidate.endsWith(" $name")
    }.keys.toList()

    private fun String.getClosenessTo(
        typedSoundKey: String,
        name: String,
    ): NameCloseness {
        val nameLetters = name.replace(
            oldValue = " ",
            newValue = "",
        )
        val prefixLengths = (length - 1..length + 1).filter { prefixLength ->
            prefixLength in 1 until nameLetters.length
        }
        val wholeName = getClosenessTo(
            typedSoundKey = typedSoundKey,
            compared = nameLetters,
            isPrefix = false,
        )
        val prefixes = prefixLengths.map { prefixLength ->
            getClosenessTo(
                typedSoundKey = typedSoundKey,
                compared = nameLetters.take(prefixLength),
                isPrefix = true,
            )
        }
        return (prefixes + wholeName).min()
    }

    private fun String.getClosenessTo(
        typedSoundKey: String,
        compared: String,
        isPrefix: Boolean,
    ): NameCloseness = NameCloseness(
        edits = minOf(
            countEdits(
                first = this,
                second = compared,
            ),
            countEdits(
                first = typedSoundKey,
                second = compared.toSoundKey(),
            ),
        ),
        dropsTypedLetters = compared.length < length,
        isPrefix = isPrefix,
        lengthGap = abs(compared.length - length),
    )

    // Why: the longer the text, the more slips it can hold and still point at one name; two letters are too few.
    private fun String.getAllowedEdits(): Int = when {
        length < MIN_TYPO_LENGTH -> 0
        length <= SHORT_TEXT_LENGTH -> 1
        length <= MEDIUM_TEXT_LENGTH -> 2
        else -> 3
    }

    private companion object {
        const val MIN_TYPO_LENGTH = 3
        const val SHORT_TEXT_LENGTH = 4
        const val MEDIUM_TEXT_LENGTH = 7
    }
}
