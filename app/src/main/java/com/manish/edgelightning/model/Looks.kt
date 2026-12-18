package com.manish.edgelightning.model

/**
 * The lighting a notification plays is the lighting you set up in the Effects, Colours and Customize tabs.
 * Only the duration comes from [NotifLook]; here we just make sure the animation is running for it.
 */
@Suppress("UNUSED_PARAMETER")
fun LightConfig.withLook(look: NotifLook): LightConfig = copy(paused = false, loop = true)
