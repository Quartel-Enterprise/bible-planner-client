package com.quare.bibleplanner.core.books.domain.reference

import com.quare.bibleplanner.core.model.book.BookId

/*
 * Why: every language's names and abbreviations count whatever the app language, so "John 3:16" works in Portuguese
 * too. A key may name several books ("jn" is Jonas in Portuguese and John in English); the passages that don't exist
 * drop out later.
 */
internal object ScriptureBookAliases {
    private val samuel: List<String> = listOf("Samuel", "Sm", "Sam", "Sa", "S")

    private val kings: List<String> = listOf("Kings", "Reis", "Reyes", "Rs", "Re", "Ki", "Kgs", "Kg", "R")

    private val chronicles: List<String> =
        listOf("Chronicles", "Crônicas", "Crónicas", "Cr", "Cro", "Cron", "Ch", "Chr", "Chron")

    private val corinthians: List<String> = listOf("Corinthians", "Coríntios", "Corintios", "Co", "Cor")

    private val thessalonians: List<String> =
        listOf("Thessalonians", "Tessalonicenses", "Tesalonicenses", "Ts", "Tes", "Th", "Thess")

    private val timothy: List<String> = listOf("Timothy", "Timóteo", "Timoteo", "Tm", "Tim", "Ti")

    private val peter: List<String> = listOf("Peter", "Pedro", "Pe", "Pd", "Pet", "P")

    private val johnLetters: List<String> = listOf("John", "João", "Juan", "Jo", "Jn", "Joh", "Jua")

    private val aliases: Map<BookId, List<String>> = mapOf(
        BookId.GEN to listOf("Genesis", "Gênesis", "Génesis", "Gn", "Gen", "Ge"),
        BookId.EXO to listOf("Exodus", "Êxodo", "Éxodo", "Ex", "Exo", "Exod"),
        BookId.LEV to listOf("Leviticus", "Levítico", "Lv", "Lev", "Le"),
        BookId.NUM to listOf("Numbers", "Números", "Nm", "Num", "Nu"),
        BookId.DEU to listOf("Deuteronomy", "Deuteronômio", "Deuteronomio", "Dt", "Deu", "Deut"),
        BookId.JOS to listOf("Joshua", "Josué", "Js", "Jos", "Josh"),
        BookId.JDG to listOf("Judges", "Juízes", "Jueces", "Jz", "Jdg", "Judg", "Jue", "Jc"),
        BookId.RUT to listOf("Ruth", "Rute", "Rut", "Rt", "Ru"),
        BookId.FIRST_SA to samuel,
        BookId.SECOND_SA to samuel,
        BookId.FIRST_KI to kings,
        BookId.SECOND_KI to kings,
        BookId.FIRST_CH to chronicles,
        BookId.SECOND_CH to chronicles,
        BookId.EZR to listOf("Ezra", "Esdras", "Ed", "Esd", "Ezr"),
        BookId.NEH to listOf("Nehemiah", "Neemias", "Nehemías", "Ne", "Neh"),
        BookId.EST to listOf("Esther", "Ester", "Et", "Est", "Esth"),
        BookId.JOB to listOf("Job", "Jó", "Jb"),
        BookId.PSA to listOf("Psalms", "Psalm", "Salmos", "Salmo", "Sl", "Sal", "Ps", "Psa", "Pss"),
        BookId.PRO to listOf("Proverbs", "Provérbios", "Proverbios", "Pv", "Pr", "Pro", "Prov", "Prv"),
        BookId.ECC to listOf("Ecclesiastes", "Eclesiastes", "Eclesiastés", "Ec", "Ecl", "Ecc", "Eccl", "Qo"),
        BookId.SNG to listOf(
            "Song of Songs",
            "Song of Solomon",
            "Cantares",
            "Cântico dos Cânticos",
            "Cânticos",
            "Cantar de los Cantares",
            "Ct",
            "Cnt",
            "Cant",
            "Song",
            "Sng",
            "Sos",
        ),
        BookId.ISA to listOf("Isaiah", "Isaías", "Is", "Isa"),
        BookId.JER to listOf("Jeremiah", "Jeremias", "Jeremías", "Jr", "Jer"),
        BookId.LAM to listOf("Lamentations", "Lamentações", "Lamentaciones", "Lm", "Lam"),
        BookId.EZK to listOf("Ezekiel", "Ezequiel", "Ez", "Eze", "Ezk", "Ezek"),
        BookId.DAN to listOf("Daniel", "Dn", "Dan", "Da"),
        BookId.HOS to listOf("Hosea", "Oseias", "Oséias", "Oseas", "Os", "Hos", "Ho"),
        BookId.JOL to listOf("Joel", "Jl", "Joe"),
        BookId.AMO to listOf("Amos", "Amós", "Am", "Amo"),
        BookId.OBA to listOf("Obadiah", "Obadias", "Abdías", "Ob", "Oba", "Obad", "Abd"),
        BookId.JON to listOf("Jonah", "Jonas", "Jonás", "Jn", "Jon", "Jnh"),
        BookId.MIC to listOf("Micah", "Miqueias", "Miquéias", "Miqueas", "Mq", "Mic", "Mi", "Miq"),
        BookId.NAM to listOf("Nahum", "Naum", "Na", "Nah", "Nam"),
        BookId.HAB to listOf("Habakkuk", "Habacuque", "Habacuc", "Hc", "Hab"),
        BookId.ZEP to listOf("Zephaniah", "Sofonias", "Sofonías", "Sf", "Sof", "Zep", "Zeph"),
        BookId.HAG to listOf("Haggai", "Ageu", "Hageo", "Ag", "Hag", "Hg"),
        BookId.ZEC to listOf("Zechariah", "Zacarias", "Zacarías", "Zc", "Zac", "Zec", "Zech"),
        BookId.MAL to listOf("Malachi", "Malaquias", "Malaquías", "Ml", "Mal"),
        BookId.MAT to listOf("Matthew", "Mateus", "Mateo", "Mt", "Mat", "Matt"),
        BookId.MRK to listOf("Mark", "Marcos", "Mc", "Mr", "Mk", "Mrk", "Mar"),
        BookId.LUK to listOf("Luke", "Lucas", "Lc", "Lk", "Luk", "Lu"),
        BookId.JHN to listOf("John", "João", "Juan", "Jo", "Jn", "Jhn", "Joh", "Jua"),
        BookId.ACT to listOf("Acts", "Atos", "Hechos", "At", "Act", "Ac", "Hch", "Hech"),
        BookId.ROM to listOf("Romans", "Romanos", "Rm", "Rom", "Ro"),
        BookId.FIRST_CO to corinthians,
        BookId.SECOND_CO to corinthians,
        BookId.GAL to listOf("Galatians", "Gálatas", "Gl", "Gal", "Ga"),
        BookId.EPH to listOf("Ephesians", "Efésios", "Efesios", "Ef", "Efe", "Eph"),
        BookId.PHP to listOf("Philippians", "Filipenses", "Fp", "Fl", "Fil", "Php", "Phil"),
        BookId.COL to listOf("Colossians", "Colossenses", "Colosenses", "Cl", "Col"),
        BookId.FIRST_TH to thessalonians,
        BookId.SECOND_TH to thessalonians,
        BookId.FIRST_TI to timothy,
        BookId.SECOND_TI to timothy,
        BookId.TIT to listOf("Titus", "Tito", "Tt", "Tit"),
        BookId.PHM to listOf("Philemon", "Filemom", "Filémon", "Filemón", "Fm", "Flm", "Phm", "Philem"),
        BookId.HEB to listOf("Hebrews", "Hebreus", "Hebreos", "Hb", "Heb"),
        BookId.JAS to listOf("James", "Tiago", "Santiago", "Tg", "Jas", "Jm", "Stg", "Sant"),
        BookId.FIRST_PE to peter,
        BookId.SECOND_PE to peter,
        BookId.FIRST_JN to johnLetters,
        BookId.SECOND_JN to johnLetters,
        BookId.THIRD_JN to johnLetters,
        BookId.JUD to listOf("Jude", "Judas", "Jd", "Jud"),
        BookId.REV to listOf("Revelation", "Apocalipse", "Apocalipsis", "Ap", "Apoc", "Rev", "Re", "Rv"),
    )

    val byKey: Map<String, Set<BookId>> by lazy {
        buildMap<String, MutableSet<BookId>> {
            aliases.forEach { (bookId, names) ->
                val ordinal = bookId.toOrdinalPrefix()
                names.forEach { name ->
                    val key = ordinal + ScriptureReferenceNormalizer.toBookKey(name)
                    getOrPut(key) { mutableSetOf() }.add(bookId)
                }
            }
        }
    }

    private fun BookId.toOrdinalPrefix(): String = when {
        name.startsWith("FIRST_") -> "1"
        name.startsWith("SECOND_") -> "2"
        name.startsWith("THIRD_") -> "3"
        else -> ""
    }
}
