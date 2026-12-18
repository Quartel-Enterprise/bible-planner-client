package com.quare.bibleplanner.storescreenshots

import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyModel
import com.quare.bibleplanner.core.chapterstudy.domain.model.KeyVerseModel
import com.quare.bibleplanner.core.chapterstudy.domain.model.OutlineSectionModel
import com.quare.bibleplanner.core.utils.locale.Language

/*
 * Why: the study of Genesis 1 that a wide reader shows beside the chapter, written by hand as the day's study is
 * (StoreScreenshotsStudy). Without it half of those captures is an empty panel offering to generate one.
 */
internal object StoreScreenshotsChapterStudy {
    fun createStudy(language: Language): ChapterStudyModel = when (language) {
        Language.ENGLISH -> createStudy(
            summary = "God speaks and the world takes shape day by day. Each day ends with the same verdict, that it " +
                "is good, and the sixth adds humanity, made in God's image and handed the world to look after.",
            context = "Israel told this story among peoples whose sun, moon and sea were gods. Here they are things " +
                "that were made, and they answer when they are spoken to.",
            outlineTitles = listOf("Light, sky and land", "Lights, birds and fish", "Animals and humanity"),
            peopleAndPlaces = listOf("God", "Humanity", "The waters"),
            keyVerseNote = "The first thing God says in the Bible, and the light comes before the sun.",
            reflectionQuestions = listOf(
                "What does it change that the world began with a word and not with a struggle?",
                "Where do you see today what this chapter calls good?",
            ),
        )

        Language.PORTUGUESE_BRAZIL -> createStudy(
            summary =
                "Deus fala e o mundo toma forma dia a dia. Cada dia termina com o mesmo veredito, de que é bom, " +
                    "e o sexto acrescenta a humanidade, feita à imagem de Deus e encarregada de cuidar do mundo.",
            context =
                "Israel contava esta história entre povos para quem o sol, a lua e o mar eram deuses. Aqui eles " +
                    "são coisas criadas, e respondem quando alguém lhes fala.",
            outlineTitles = listOf("Luz, céu e terra", "Luminares, aves e peixes", "Animais e humanidade"),
            peopleAndPlaces = listOf("Deus", "A humanidade", "As águas"),
            keyVerseNote = "A primeira coisa que Deus diz na Bíblia, e a luz vem antes do sol.",
            reflectionQuestions = listOf(
                "O que muda saber que o mundo começou com uma palavra, e não com uma luta?",
                "Onde você vê hoje o que este capítulo chama de bom?",
            ),
        )

        Language.SPANISH -> createStudy(
            summary = "Dios habla y el mundo toma forma día a día. Cada día termina con el mismo veredicto, que es " +
                "bueno, y el sexto añade a la humanidad, hecha a imagen de Dios y encargada de cuidar el mundo.",
            context = "Israel contaba esta historia entre pueblos para los que el sol, la luna y el mar eran dioses. " +
                "Aquí son cosas creadas, y responden cuando alguien les habla.",
            outlineTitles = listOf("Luz, cielo y tierra", "Lumbreras, aves y peces", "Animales y humanidad"),
            peopleAndPlaces = listOf("Dios", "La humanidad", "Las aguas"),
            keyVerseNote = "Lo primero que Dios dice en la Biblia, y la luz llega antes que el sol.",
            reflectionQuestions = listOf(
                "¿Qué cambia saber que el mundo empezó con una palabra y no con una lucha?",
                "¿Dónde ves hoy lo que este capítulo llama bueno?",
            ),
        )
    }

    private fun createStudy(
        summary: String,
        context: String,
        outlineTitles: List<String>,
        peopleAndPlaces: List<String>,
        keyVerseNote: String,
        reflectionQuestions: List<String>,
    ): ChapterStudyModel = ChapterStudyModel(
        summary = summary,
        context = context,
        outline = outlineTitles.zip(listOf(1..13, 14..23, 24..31)) { title, verses ->
            OutlineSectionModel(
                startVerse = verses.first,
                endVerse = verses.last,
                title = title,
            )
        },
        peopleAndPlaces = peopleAndPlaces,
        keyVerse = KeyVerseModel(
            startVerse = 3,
            endVerse = 3,
            note = keyVerseNote,
        ),
        crossReferences = emptyList(),
        reflectionQuestions = reflectionQuestions,
    )
}
