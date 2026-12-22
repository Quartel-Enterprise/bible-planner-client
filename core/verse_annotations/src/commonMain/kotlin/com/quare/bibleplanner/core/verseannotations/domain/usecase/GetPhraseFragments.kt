package com.quare.bibleplanner.core.verseannotations.domain.usecase

import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseSelection

fun interface GetPhraseFragments {
    /*
     * Why: takes the texts the screen shows, so following a dragged handle never waits on the database. Empty when the
     * selection reaches no word, such as a press between two spaces.
     */
    operator fun invoke(
        selection: PhraseSelection,
        textByVerse: Map<Int, String>,
    ): List<PhraseFragment>
}
