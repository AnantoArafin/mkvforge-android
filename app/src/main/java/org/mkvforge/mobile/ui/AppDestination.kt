// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.ui

enum class AppDestination(val label: String) {
    Home("Home"),
    Mux("Mux"),
    Inspect("Inspect"),
    Extract("Extract"),
    Edit("Edit"),

    ;

    val eyebrow: String
        get() = when (this) {
            Home -> "Matroska workbench"
            Mux -> "Multiplexer"
            Inspect -> "File inspector"
            Extract -> "Lossless demuxer"
            Edit -> "Header & chapters"
        }
}
