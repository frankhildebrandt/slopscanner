import Foundation
import ScannerCore

extension ScannerCore.route.MapArea {
    var label: LocalizedStringResource {
        switch self {
        case .AUSTRIA: .areaAustria
        case .BELGIUM: .areaBelgium
        case .LUXEMBOURG: .areaLuxembourg
        case .NETHERLANDS: .areaNetherlands
        case .SWITZERLAND: .areaSwitzerland
        case .BADEN_WUERTTEMBERG: .areaBadenWuerttemberg
        case .BAVARIA: .areaBavaria
        case .BERLIN: .areaBerlin
        case .BRANDENBURG: .areaBrandenburg
        case .BREMEN: .areaBremen
        case .HAMBURG: .areaHamburg
        case .HESSE: .areaHesse
        case .LOWER_SAXONY: .areaLowerSaxony
        case .MECKLENBURG_WESTERN_POMERANIA: .areaMecklenburgWesternPomerania
        case .NORTH_RHINE_WESTPHALIA: .areaNorthRhineWestphalia
        case .RHINELAND_PALATINATE: .areaRhinelandPalatinate
        case .SAARLAND: .areaSaarland
        case .SAXONY: .areaSaxony
        case .SAXONY_ANHALT: .areaSaxonyAnhalt
        case .SCHLESWIG_HOLSTEIN: .areaSchleswigHolstein
        case .THURINGIA: .areaThuringia
        }
    }
}
