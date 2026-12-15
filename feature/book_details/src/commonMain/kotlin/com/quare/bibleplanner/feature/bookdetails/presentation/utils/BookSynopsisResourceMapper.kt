package com.quare.bibleplanner.feature.bookdetails.presentation.utils

import bibleplanner.feature.book_details.generated.strings.BundledStrings
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.BundledString
import com.quare.bibleplanner.core.utils.locale.Language

// Why: the SwiftUI, React and native Android screens read the synopsis here, in the app's language.
fun BookId.readSynopsis(): String = toSynopsis().read()

// Why: React names the language itself, the one its cache keys the read by, so a read can't land in another one.
fun BookId.readSynopsis(language: Language): String = toSynopsis().get(language)

private fun BookId.toSynopsis(): BundledString = when (this) {
    BookId.GEN -> BundledStrings.bible_book_genesis_synopsis
    BookId.EXO -> BundledStrings.bible_book_exodus_synopsis
    BookId.LEV -> BundledStrings.bible_book_leviticus_synopsis
    BookId.NUM -> BundledStrings.bible_book_numbers_synopsis
    BookId.DEU -> BundledStrings.bible_book_deuteronomy_synopsis
    BookId.JOS -> BundledStrings.bible_book_joshua_synopsis
    BookId.JDG -> BundledStrings.bible_book_judges_synopsis
    BookId.RUT -> BundledStrings.bible_book_ruth_synopsis
    BookId.FIRST_SA -> BundledStrings.bible_book_1_samuel_synopsis
    BookId.SECOND_SA -> BundledStrings.bible_book_2_samuel_synopsis
    BookId.FIRST_KI -> BundledStrings.bible_book_1_kings_synopsis
    BookId.SECOND_KI -> BundledStrings.bible_book_2_kings_synopsis
    BookId.FIRST_CH -> BundledStrings.bible_book_1_chronicles_synopsis
    BookId.SECOND_CH -> BundledStrings.bible_book_2_chronicles_synopsis
    BookId.EZR -> BundledStrings.bible_book_ezra_synopsis
    BookId.NEH -> BundledStrings.bible_book_nehemiah_synopsis
    BookId.EST -> BundledStrings.bible_book_esther_synopsis
    BookId.JOB -> BundledStrings.bible_book_job_synopsis
    BookId.PSA -> BundledStrings.bible_book_psalms_synopsis
    BookId.PRO -> BundledStrings.bible_book_proverbs_synopsis
    BookId.ECC -> BundledStrings.bible_book_ecclesiastes_synopsis
    BookId.SNG -> BundledStrings.bible_book_song_of_songs_synopsis
    BookId.ISA -> BundledStrings.bible_book_isaiah_synopsis
    BookId.JER -> BundledStrings.bible_book_jeremiah_synopsis
    BookId.LAM -> BundledStrings.bible_book_lamentations_synopsis
    BookId.EZK -> BundledStrings.bible_book_ezekiel_synopsis
    BookId.DAN -> BundledStrings.bible_book_daniel_synopsis
    BookId.HOS -> BundledStrings.bible_book_hosea_synopsis
    BookId.JOL -> BundledStrings.bible_book_joel_synopsis
    BookId.AMO -> BundledStrings.bible_book_amos_synopsis
    BookId.OBA -> BundledStrings.bible_book_obadiah_synopsis
    BookId.JON -> BundledStrings.bible_book_jonah_synopsis
    BookId.MIC -> BundledStrings.bible_book_micah_synopsis
    BookId.NAM -> BundledStrings.bible_book_nahum_synopsis
    BookId.HAB -> BundledStrings.bible_book_habakkuk_synopsis
    BookId.ZEP -> BundledStrings.bible_book_zephaniah_synopsis
    BookId.HAG -> BundledStrings.bible_book_haggai_synopsis
    BookId.ZEC -> BundledStrings.bible_book_zechariah_synopsis
    BookId.MAL -> BundledStrings.bible_book_malachi_synopsis
    BookId.MAT -> BundledStrings.bible_book_matthew_synopsis
    BookId.MRK -> BundledStrings.bible_book_mark_synopsis
    BookId.LUK -> BundledStrings.bible_book_luke_synopsis
    BookId.JHN -> BundledStrings.bible_book_john_synopsis
    BookId.ACT -> BundledStrings.bible_book_acts_synopsis
    BookId.ROM -> BundledStrings.bible_book_romans_synopsis
    BookId.FIRST_CO -> BundledStrings.bible_book_1_corinthians_synopsis
    BookId.SECOND_CO -> BundledStrings.bible_book_2_corinthians_synopsis
    BookId.GAL -> BundledStrings.bible_book_galatians_synopsis
    BookId.EPH -> BundledStrings.bible_book_ephesians_synopsis
    BookId.PHP -> BundledStrings.bible_book_philippians_synopsis
    BookId.COL -> BundledStrings.bible_book_colossians_synopsis
    BookId.FIRST_TH -> BundledStrings.bible_book_1_thessalonians_synopsis
    BookId.SECOND_TH -> BundledStrings.bible_book_2_thessalonians_synopsis
    BookId.FIRST_TI -> BundledStrings.bible_book_1_timothy_synopsis
    BookId.SECOND_TI -> BundledStrings.bible_book_2_timothy_synopsis
    BookId.TIT -> BundledStrings.bible_book_titus_synopsis
    BookId.PHM -> BundledStrings.bible_book_philemon_synopsis
    BookId.HEB -> BundledStrings.bible_book_hebrews_synopsis
    BookId.JAS -> BundledStrings.bible_book_james_synopsis
    BookId.FIRST_PE -> BundledStrings.bible_book_1_peter_synopsis
    BookId.SECOND_PE -> BundledStrings.bible_book_2_peter_synopsis
    BookId.FIRST_JN -> BundledStrings.bible_book_1_john_synopsis
    BookId.SECOND_JN -> BundledStrings.bible_book_2_john_synopsis
    BookId.THIRD_JN -> BundledStrings.bible_book_3_john_synopsis
    BookId.JUD -> BundledStrings.bible_book_jude_synopsis
    BookId.REV -> BundledStrings.bible_book_revelation_synopsis
}
