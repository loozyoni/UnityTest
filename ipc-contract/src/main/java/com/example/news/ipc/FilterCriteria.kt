package com.example.news.ipc

import android.os.Bundle
import android.os.Parcel
import android.os.Parcelable

/**
 * A request-side description of which articles a caller wants. Each field is
 * an independent, optional predicate; the backend AND-combines whichever
 * predicates are present.
 *
 * V1 fields cover the filters required by the exercise:
 *  - [titleQuery]: case-insensitive substring match on `Article.title`.
 *  - [ratings]:    keep articles whose `rating` appears in this set. `null`
 *                  or empty means "no rating filter". Modeling this as a set
 *                  of values rather than a single value naturally covers
 *                  "exact match", "at-least-X", and arbitrary multi-select
 *                  UIs without changing the wire shape.
 *
 * [extras] is a forward-compatibility slot. New filter types added by future
 * versions of the contract should be promoted to first-class fields on this
 * Parcelable; [extras] only exists so a UI built against contract version
 * N+1 can still interoperate (gracefully degrade) against a backend on
 * contract version N. It is nullable so default construction does not
 * allocate any Android framework types - relevant for pure-JVM unit tests.
 */
class FilterCriteria(
    val titleQuery: String? = null,
    val ratings: IntArray? = null,
    val extras: Bundle? = null,
) : Parcelable {

    val isEmpty: Boolean
        get() = titleQuery.isNullOrEmpty() &&
            (ratings == null || ratings.isEmpty()) &&
            (extras == null || extras.isEmpty)

    override fun describeContents(): Int = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeInt(WIRE_VERSION)
        dest.writeString(titleQuery)
        dest.writeIntArray(ratings)
        dest.writeBundle(extras)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is FilterCriteria) return false
        if (titleQuery != other.titleQuery) return false
        val theseRatings = ratings
        val otherRatings = other.ratings
        if (theseRatings == null) {
            if (otherRatings != null) return false
        } else {
            if (otherRatings == null) return false
            if (!theseRatings.contentEquals(otherRatings)) return false
        }
        return bundlesEqual(extras, other.extras)
    }

    override fun hashCode(): Int {
        var result = titleQuery?.hashCode() ?: 0
        result = 31 * result + (ratings?.contentHashCode() ?: 0)
        result = 31 * result + (extras?.keySet()?.sorted()?.hashCode() ?: 0)
        return result
    }

    override fun toString(): String =
        "FilterCriteria(titleQuery=$titleQuery, ratings=${ratings?.toList()}, extras=$extras)"

    companion object {
        private const val WIRE_VERSION = 1

        /** Empty criteria - matches every article in the dataset. */
        @JvmField
        val ALL: FilterCriteria = FilterCriteria()

        @JvmField
        val CREATOR: Parcelable.Creator<FilterCriteria> = object : Parcelable.Creator<FilterCriteria> {
            override fun createFromParcel(source: Parcel): FilterCriteria {
                val version = source.readInt()
                check(version == WIRE_VERSION) {
                    "Unsupported FilterCriteria wire version: $version (expected $WIRE_VERSION)"
                }
                val titleQuery = source.readString()
                val ratings = source.createIntArray()
                val extras = source.readBundle(FilterCriteria::class.java.classLoader)
                return FilterCriteria(titleQuery, ratings, extras)
            }

            override fun newArray(size: Int): Array<FilterCriteria?> = arrayOfNulls(size)
        }

        private fun bundlesEqual(a: Bundle?, b: Bundle?): Boolean {
            if (a == null && b == null) return true
            if (a == null) return b!!.isEmpty
            if (b == null) return a.isEmpty
            if (a.size() != b.size()) return false
            val keys = a.keySet()
            if (keys != b.keySet()) return false
            for (key in keys) {
                @Suppress("DEPRECATION")
                val av = a.get(key)
                @Suppress("DEPRECATION")
                val bv = b.get(key)
                if (av != bv) return false
            }
            return true
        }
    }
}
