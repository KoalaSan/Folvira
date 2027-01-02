/* SPDX-License-Identifier: Apache-2.0 */
package es.koalasan.suite.report

/** Legacy captures have generation zero; an initial -1 acknowledgement makes those eligible once. */
internal object CrashOfferPolicy {
    fun pending(hasCrashes: Boolean, generation: Long, offeredGeneration: Long): Boolean =
        hasCrashes && generation > offeredGeneration
}
