package com.quare.bibleplanner.core.books.util

import bibleplanner.core.books.generated.resources.Res
import bibleplanner.core.books.generated.resources.book_act
import bibleplanner.core.books.generated.resources.book_amo
import bibleplanner.core.books.generated.resources.book_col
import bibleplanner.core.books.generated.resources.book_dan
import bibleplanner.core.books.generated.resources.book_deu
import bibleplanner.core.books.generated.resources.book_ecc
import bibleplanner.core.books.generated.resources.book_eph
import bibleplanner.core.books.generated.resources.book_est
import bibleplanner.core.books.generated.resources.book_exo
import bibleplanner.core.books.generated.resources.book_ezk
import bibleplanner.core.books.generated.resources.book_ezr
import bibleplanner.core.books.generated.resources.book_first_ch
import bibleplanner.core.books.generated.resources.book_first_co
import bibleplanner.core.books.generated.resources.book_first_jn
import bibleplanner.core.books.generated.resources.book_first_ki
import bibleplanner.core.books.generated.resources.book_first_pe
import bibleplanner.core.books.generated.resources.book_first_sa
import bibleplanner.core.books.generated.resources.book_first_th
import bibleplanner.core.books.generated.resources.book_first_ti
import bibleplanner.core.books.generated.resources.book_gal
import bibleplanner.core.books.generated.resources.book_gen
import bibleplanner.core.books.generated.resources.book_hab
import bibleplanner.core.books.generated.resources.book_hag
import bibleplanner.core.books.generated.resources.book_heb
import bibleplanner.core.books.generated.resources.book_hos
import bibleplanner.core.books.generated.resources.book_isa
import bibleplanner.core.books.generated.resources.book_jas
import bibleplanner.core.books.generated.resources.book_jdg
import bibleplanner.core.books.generated.resources.book_jer
import bibleplanner.core.books.generated.resources.book_jhn
import bibleplanner.core.books.generated.resources.book_job
import bibleplanner.core.books.generated.resources.book_jol
import bibleplanner.core.books.generated.resources.book_jon
import bibleplanner.core.books.generated.resources.book_jos
import bibleplanner.core.books.generated.resources.book_jud
import bibleplanner.core.books.generated.resources.book_lam
import bibleplanner.core.books.generated.resources.book_lev
import bibleplanner.core.books.generated.resources.book_luk
import bibleplanner.core.books.generated.resources.book_mal
import bibleplanner.core.books.generated.resources.book_mat
import bibleplanner.core.books.generated.resources.book_mic
import bibleplanner.core.books.generated.resources.book_mrk
import bibleplanner.core.books.generated.resources.book_nam
import bibleplanner.core.books.generated.resources.book_neh
import bibleplanner.core.books.generated.resources.book_num
import bibleplanner.core.books.generated.resources.book_oba
import bibleplanner.core.books.generated.resources.book_phm
import bibleplanner.core.books.generated.resources.book_php
import bibleplanner.core.books.generated.resources.book_pro
import bibleplanner.core.books.generated.resources.book_psa
import bibleplanner.core.books.generated.resources.book_rev
import bibleplanner.core.books.generated.resources.book_rom
import bibleplanner.core.books.generated.resources.book_rut
import bibleplanner.core.books.generated.resources.book_second_ch
import bibleplanner.core.books.generated.resources.book_second_co
import bibleplanner.core.books.generated.resources.book_second_jn
import bibleplanner.core.books.generated.resources.book_second_ki
import bibleplanner.core.books.generated.resources.book_second_pe
import bibleplanner.core.books.generated.resources.book_second_sa
import bibleplanner.core.books.generated.resources.book_second_th
import bibleplanner.core.books.generated.resources.book_second_ti
import bibleplanner.core.books.generated.resources.book_sng
import bibleplanner.core.books.generated.resources.book_third_jn
import bibleplanner.core.books.generated.resources.book_tit
import bibleplanner.core.books.generated.resources.book_zec
import bibleplanner.core.books.generated.resources.book_zep
import bibleplanner.core.books.generated.strings.BundledStrings
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.BundledString
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.locale.readAppLanguage
import org.jetbrains.compose.resources.StringResource

fun BookId.toBookNameResource(): StringResource = when (this) {
    BookId.GEN -> Res.string.book_gen
    BookId.EXO -> Res.string.book_exo
    BookId.LEV -> Res.string.book_lev
    BookId.NUM -> Res.string.book_num
    BookId.DEU -> Res.string.book_deu
    BookId.JOS -> Res.string.book_jos
    BookId.JDG -> Res.string.book_jdg
    BookId.RUT -> Res.string.book_rut
    BookId.FIRST_SA -> Res.string.book_first_sa
    BookId.SECOND_SA -> Res.string.book_second_sa
    BookId.FIRST_KI -> Res.string.book_first_ki
    BookId.SECOND_KI -> Res.string.book_second_ki
    BookId.FIRST_CH -> Res.string.book_first_ch
    BookId.SECOND_CH -> Res.string.book_second_ch
    BookId.EZR -> Res.string.book_ezr
    BookId.NEH -> Res.string.book_neh
    BookId.EST -> Res.string.book_est
    BookId.JOB -> Res.string.book_job
    BookId.PSA -> Res.string.book_psa
    BookId.PRO -> Res.string.book_pro
    BookId.ECC -> Res.string.book_ecc
    BookId.SNG -> Res.string.book_sng
    BookId.ISA -> Res.string.book_isa
    BookId.JER -> Res.string.book_jer
    BookId.LAM -> Res.string.book_lam
    BookId.EZK -> Res.string.book_ezk
    BookId.DAN -> Res.string.book_dan
    BookId.HOS -> Res.string.book_hos
    BookId.JOL -> Res.string.book_jol
    BookId.AMO -> Res.string.book_amo
    BookId.OBA -> Res.string.book_oba
    BookId.JON -> Res.string.book_jon
    BookId.MIC -> Res.string.book_mic
    BookId.NAM -> Res.string.book_nam
    BookId.HAB -> Res.string.book_hab
    BookId.ZEP -> Res.string.book_zep
    BookId.HAG -> Res.string.book_hag
    BookId.ZEC -> Res.string.book_zec
    BookId.MAL -> Res.string.book_mal
    BookId.MAT -> Res.string.book_mat
    BookId.MRK -> Res.string.book_mrk
    BookId.LUK -> Res.string.book_luk
    BookId.JHN -> Res.string.book_jhn
    BookId.ACT -> Res.string.book_act
    BookId.ROM -> Res.string.book_rom
    BookId.FIRST_CO -> Res.string.book_first_co
    BookId.SECOND_CO -> Res.string.book_second_co
    BookId.GAL -> Res.string.book_gal
    BookId.EPH -> Res.string.book_eph
    BookId.PHP -> Res.string.book_php
    BookId.COL -> Res.string.book_col
    BookId.FIRST_TH -> Res.string.book_first_th
    BookId.SECOND_TH -> Res.string.book_second_th
    BookId.FIRST_TI -> Res.string.book_first_ti
    BookId.SECOND_TI -> Res.string.book_second_ti
    BookId.TIT -> Res.string.book_tit
    BookId.PHM -> Res.string.book_phm
    BookId.HEB -> Res.string.book_heb
    BookId.JAS -> Res.string.book_jas
    BookId.FIRST_PE -> Res.string.book_first_pe
    BookId.SECOND_PE -> Res.string.book_second_pe
    BookId.FIRST_JN -> Res.string.book_first_jn
    BookId.SECOND_JN -> Res.string.book_second_jn
    BookId.THIRD_JN -> Res.string.book_third_jn
    BookId.JUD -> Res.string.book_jud
    BookId.REV -> Res.string.book_rev
}

// Why: the shared code and every native screen read the name here, in the app's language, with no Compose resource.
fun BookId.getBookName(): String = toBookName().read()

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
