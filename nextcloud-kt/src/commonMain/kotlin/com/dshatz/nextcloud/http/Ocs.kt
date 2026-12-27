package com.dshatz.nextcloud.http

import kotlinx.serialization.Serializable

/** Envelope of OCS API responses requested with `format=json`. */
@Serializable
internal data class OcsResponse<T>(val ocs: Ocs<T>) {
    @Serializable
    data class Ocs<T>(val data: T)
}
