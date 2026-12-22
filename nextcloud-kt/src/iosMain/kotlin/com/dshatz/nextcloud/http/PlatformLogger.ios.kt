package com.dshatz.nextcloud.http

import io.ktor.client.plugins.logging.DEFAULT
import io.ktor.client.plugins.logging.Logger

internal actual fun platformLogger(): Logger = Logger.DEFAULT
