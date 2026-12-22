package com.dshatz.nextcloud.http

import io.ktor.client.plugins.logging.Logger

internal expect fun platformLogger(): Logger
