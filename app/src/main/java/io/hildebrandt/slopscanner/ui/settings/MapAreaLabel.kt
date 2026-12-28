package io.hildebrandt.slopscanner.ui.settings

import androidx.annotation.StringRes
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.route.MapArea

@get:StringRes
val MapArea.label: Int
    get() = when (this) {
        MapArea.AUSTRIA -> R.string.area_austria
        MapArea.BELGIUM -> R.string.area_belgium
        MapArea.LUXEMBOURG -> R.string.area_luxembourg
        MapArea.NETHERLANDS -> R.string.area_netherlands
        MapArea.SWITZERLAND -> R.string.area_switzerland
        MapArea.BADEN_WUERTTEMBERG -> R.string.area_baden_wuerttemberg
        MapArea.BAVARIA -> R.string.area_bavaria
        MapArea.BERLIN -> R.string.area_berlin
        MapArea.BRANDENBURG -> R.string.area_brandenburg
        MapArea.BREMEN -> R.string.area_bremen
        MapArea.HAMBURG -> R.string.area_hamburg
        MapArea.HESSE -> R.string.area_hesse
        MapArea.LOWER_SAXONY -> R.string.area_lower_saxony
        MapArea.MECKLENBURG_WESTERN_POMERANIA -> R.string.area_mecklenburg_western_pomerania
        MapArea.NORTH_RHINE_WESTPHALIA -> R.string.area_north_rhine_westphalia
        MapArea.RHINELAND_PALATINATE -> R.string.area_rhineland_palatinate
        MapArea.SAARLAND -> R.string.area_saarland
        MapArea.SAXONY -> R.string.area_saxony
        MapArea.SAXONY_ANHALT -> R.string.area_saxony_anhalt
        MapArea.SCHLESWIG_HOLSTEIN -> R.string.area_schleswig_holstein
        MapArea.THURINGIA -> R.string.area_thuringia
    }
