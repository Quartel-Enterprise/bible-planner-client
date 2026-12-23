package com.quare.bibleplanner.core.books.util

import bibleplanner.core.books.generated.strings.BundledStrings
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.BundledString
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.locale.readAppLanguage

// Why: the shared code and every native screen read the name here, in the app's language, with no Compose resource.
fun BookId.getBookName(): String = toBookName().read()

// Why: a notification planned ahead is written in the language it is planned for, which may still be on its way here.
fun BookId.getBookName(language: Language): String = toBookName().get(language)

// Why: the SwiftUI and React screens read every book name from here, all 66 in the one language read up front.
fun getBookNames(): Map<BookId, String> = getBookNames(readAppLanguage())

// Why: React names the language itself, the one its cache keys the read by, so a read can't land in another one.
fun getBookNames(language: Language): Map<BookId, String> = BookId.entries.associateWith { bookId ->
    bookId.toBookName().get(language)
}

private fun BookId.toBookName(): BundledString = when (this) {
    BookId.GEN -> BundledStrings.book_gen
    BookId.EXO -> BundledStrings.book_exo
    BookId.LEV -> BundledStrings.book_lev
    BookId.NUM -> BundledStrings.book_num
    BookId.DEU -> BundledStrings.book_deu
    BookId.JOS -> BundledStrings.book_jos
    BookId.JDG -> BundledStrings.book_jdg
    BookId.RUT -> BundledStrings.book_rut
    BookId.FIRST_SA -> BundledStrings.book_first_sa
    BookId.SECOND_SA -> BundledStrings.book_second_sa
    BookId.FIRST_KI -> BundledStrings.book_first_ki
    BookId.SECOND_KI -> BundledStrings.book_second_ki
    BookId.FIRST_CH -> BundledStrings.book_first_ch
    BookId.SECOND_CH -> BundledStrings.book_second_ch
    BookId.EZR -> BundledStrings.book_ezr
    BookId.NEH -> BundledStrings.book_neh
    BookId.EST -> BundledStrings.book_est
    BookId.JOB -> BundledStrings.book_job
    BookId.PSA -> BundledStrings.book_psa
    BookId.PRO -> BundledStrings.book_pro
    BookId.ECC -> BundledStrings.book_ecc
    BookId.SNG -> BundledStrings.book_sng
    BookId.ISA -> BundledStrings.book_isa
    BookId.JER -> BundledStrings.book_jer
    BookId.LAM -> BundledStrings.book_lam
    BookId.EZK -> BundledStrings.book_ezk
    BookId.DAN -> BundledStrings.book_dan
    BookId.HOS -> BundledStrings.book_hos
    BookId.JOL -> BundledStrings.book_jol
    BookId.AMO -> BundledStrings.book_amo
    BookId.OBA -> BundledStrings.book_oba
    BookId.JON -> BundledStrings.book_jon
    BookId.MIC -> BundledStrings.book_mic
    BookId.NAM -> BundledStrings.book_nam
    BookId.HAB -> BundledStrings.book_hab
    BookId.ZEP -> BundledStrings.book_zep
    BookId.HAG -> BundledStrings.book_hag
    BookId.ZEC -> BundledStrings.book_zec
    BookId.MAL -> BundledStrings.book_mal
    BookId.MAT -> BundledStrings.book_mat
    BookId.MRK -> BundledStrings.book_mrk
    BookId.LUK -> BundledStrings.book_luk
    BookId.JHN -> BundledStrings.book_jhn
    BookId.ACT -> BundledStrings.book_act
    BookId.ROM -> BundledStrings.book_rom
    BookId.FIRST_CO -> BundledStrings.book_first_co
    BookId.SECOND_CO -> BundledStrings.book_second_co
    BookId.GAL -> BundledStrings.book_gal
    BookId.EPH -> BundledStrings.book_eph
    BookId.PHP -> BundledStrings.book_php
    BookId.COL -> BundledStrings.book_col
    BookId.FIRST_TH -> BundledStrings.book_first_th
    BookId.SECOND_TH -> BundledStrings.book_second_th
    BookId.FIRST_TI -> BundledStrings.book_first_ti
    BookId.SECOND_TI -> BundledStrings.book_second_ti
    BookId.TIT -> BundledStrings.book_tit
    BookId.PHM -> BundledStrings.book_phm
    BookId.HEB -> BundledStrings.book_heb
    BookId.JAS -> BundledStrings.book_jas
    BookId.FIRST_PE -> BundledStrings.book_first_pe
    BookId.SECOND_PE -> BundledStrings.book_second_pe
    BookId.FIRST_JN -> BundledStrings.book_first_jn
    BookId.SECOND_JN -> BundledStrings.book_second_jn
    BookId.THIRD_JN -> BundledStrings.book_third_jn
    BookId.JUD -> BundledStrings.book_jud
    BookId.REV -> BundledStrings.book_rev
}
