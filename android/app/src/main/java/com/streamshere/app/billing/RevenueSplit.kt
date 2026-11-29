package com.streamshere.app.billing

/**
 * Répartition 85 / 15 calculée sur le prix de référence (avant remise).
 * La commission est obtenue par soustraction : un seul arrondi, donc
 * `creatorShare + platformFee == reference` est toujours vrai au centime.
 */
object RevenueSplit {

    const val CREATOR_PERCENT = 85L
    const val PLATFORM_PERCENT = 15L

    fun creatorShare(reference: Money): Money =
        Rounding.percentOf(reference, CREATOR_PERCENT)

    fun platformFee(reference: Money): Money =
        reference - creatorShare(reference)
}
