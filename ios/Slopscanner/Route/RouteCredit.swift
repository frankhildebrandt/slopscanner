import ScannerCore
import SwiftUI

/// Where the trails come from and under which license, which has to be visible wherever they are shown.
struct RouteCredit: View {
    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(.routeCredit).foregroundStyle(Color.muted)
            Text(
                link("© OpenStreetMap contributors", to: ScannerCore.route.CREDIT_URL) + AttributedString(" · ")
                    + link("ODbL 1.0", to: ScannerCore.route.LICENSE_URL)
            )
        }
        .font(.footnote)
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private func link(_ text: String, to address: String) -> AttributedString {
        var link = AttributedString(text)
        link.link = URL(string: address)
        link.underlineStyle = .single
        return link
    }
}
