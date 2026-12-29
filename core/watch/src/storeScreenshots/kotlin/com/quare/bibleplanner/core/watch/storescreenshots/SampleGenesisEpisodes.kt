package com.quare.bibleplanner.core.watch.storescreenshots

/*
 * Why: Genesis' episodes with their real titles and lengths, the ones the phone's captures list
 * (StoreScreenshotsEpisodes in shared/src/storeScreenshots, EpisodesSampleData in :android:feature:episodes' tests):
 * keep the three in step.
 */
internal val sampleGenesisEpisodeSeconds =
    listOf(225, 751, 861, 865, 796, 771, 852, 833, 681, 743, 648, 658, 667, 701, 663, 701)

internal val sampleGenesisEpisodeTitles = mapOf(
    "en-US" to listOf(
        "Before We Begin",
        "In the Beginning",
        "The Fall",
        "The Flood",
        "Babel and the Nations",
        "Leave Your Country",
        "The Son of the Promise",
        "The Contested Blessing",
        "Jacob on the Run",
        "The Name Israel",
        "The Dreamer",
        "Two Paths",
        "From Prison to Palace",
        "The Brothers' Test",
        "I Am Joseph",
        "God Meant It for Good",
    ),
    "pt-BR" to listOf(
        "Antes de começar",
        "No princípio",
        "A queda",
        "O dilúvio",
        "Babel e as nações",
        "Sai da tua terra",
        "O filho da promessa",
        "A bênção disputada",
        "Jacó em fuga",
        "O nome Israel",
        "O sonhador",
        "Dois caminhos",
        "Da prisão ao palácio",
        "O teste dos irmãos",
        "Eu sou José",
        "Deus o tornou em bem",
    ),
    "es" to listOf(
        "Antes de empezar",
        "En el principio",
        "La caída",
        "El diluvio",
        "Babel y las naciones",
        "Vete de tu tierra",
        "El hijo de la promesa",
        "La bendición disputada",
        "Jacob en fuga",
        "El nombre Israel",
        "El soñador",
        "Dos caminos",
        "De la cárcel al palacio",
        "La prueba de los hermanos",
        "Yo soy José",
        "Dios lo encaminó a bien",
    ),
)
