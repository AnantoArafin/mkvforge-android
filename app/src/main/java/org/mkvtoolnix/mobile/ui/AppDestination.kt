package org.mkvtoolnix.mobile.ui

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
