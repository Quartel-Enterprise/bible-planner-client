package com.quare.bibleplanner.android.designsystem.cover

import com.airbnb.lottie.LottieComposition
import com.airbnb.lottie.LottieCompositionFactory
import com.quare.bibleplanner.core.covers.domain.model.CoverAnimation

// An invented cover, a plain rectangle: red through the loop, green through the finale and blue once finished.
internal val sampleCoverAnimation = CoverAnimation(
    coloredJson = createCoverJson(
        loop = "1,0,0,1",
        finale = "0,1,0,1",
        finished = "0,0,1,1",
    ),
    greyJson = createCoverJson(
        loop = "0.5,0.5,0.5,1",
        finale = "0.5,0.5,0.5,1",
        finished = "0.5,0.5,0.5,1",
    ),
)

internal fun createSampleCompositions(): CoverCompositions = CoverCompositions(
    colored = parseSample(sampleCoverAnimation.coloredJson),
    grey = parseSample(checkNotNull(sampleCoverAnimation.greyJson)),
)

private fun parseSample(json: String): LottieComposition = checkNotNull(
    LottieCompositionFactory
        .fromJsonStringSync(
            json,
            null,
        ).value,
)

private fun createCoverJson(
    loop: String,
    finale: String,
    finished: String,
): String =
    """
    {"v":"5.7.0","fr":30,"ip":0,"op":600,"w":400,"h":600,"nm":"sample","ddd":0,"assets":[],
     "markers":[{"cm":"loop","tm":0,"dr":240},{"cm":"finale","tm":240,"dr":120},{"cm":"finished","tm":360,"dr":240}],
     "layers":[{"ddd":0,"ind":1,"ty":4,"nm":"ground","sr":1,"ip":0,"op":600,"st":0,"bm":0,
       "ks":{"o":{"a":0,"k":100},"r":{"a":0,"k":0},"p":{"a":0,"k":[200,300,0]},"a":{"a":0,"k":[0,0,0]},"s":{"a":0,"k":[100,100,100]}},
       "shapes":[{"ty":"gr","nm":"g","it":[
         {"ty":"rc","nm":"r","d":1,"s":{"a":0,"k":[400,600]},"p":{"a":0,"k":[0,0]},"r":{"a":0,"k":0}},
         {"ty":"fl","nm":"f","o":{"a":0,"k":100},"r":1,"c":{"a":1,"k":[
           {"t":0,"s":[$loop],"h":1},{"t":240,"s":[$finale],"h":1},{"t":360,"s":[$finished],"h":1}]}},
         {"ty":"tr","p":{"a":0,"k":[0,0]},"a":{"a":0,"k":[0,0]},"s":{"a":0,"k":[100,100]},"r":{"a":0,"k":0},"o":{"a":0,"k":100}}
       ]}]}]}
    """.trimIndent()
