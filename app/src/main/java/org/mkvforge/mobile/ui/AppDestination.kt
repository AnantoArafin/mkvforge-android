// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.ui

enum class AppDestination(val label: String) {
    Home("Home"),
    Lab("Lab"),
    Inspect("Inspect"),
    Settings("Settings"),

    ;

    val eyebrow: String
        get() = when (this) {
            Home -> "Matroska workbench"
            Lab -> "Mux · edit · extract"
            Inspect -> "File inspector"
            Settings -> "App settings"
        }
}
