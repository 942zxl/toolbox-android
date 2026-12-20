package com.toolbox.app.tools.astronomy

import kotlin.math.floor

enum class CompassDirection { N, NE, E, SE, S, SW, W, NW }

fun compassDirection(azimuthDegrees: Double): CompassDirection {
    val normalized = ((azimuthDegrees % 360.0) + 360.0) % 360.0
    val index = (floor((normalized + 22.5) / 45.0).toInt() % 8 + 8) % 8
    return CompassDirection.entries[index]
}
