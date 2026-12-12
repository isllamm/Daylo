import SwiftUI
import UIKit
import Shared

/// Hosts the Compose UI from the shared Kotlin module.
struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        #if DEBUG
        let isDebug = true
        #else
        let isDebug = false
        #endif
        return MainViewControllerKt.MainViewController(isDebug: isDebug)
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

struct ContentView: View {
    @Environment(\.scenePhase) private var scenePhase

    var body: some View {
        // Compose draws edge to edge and handles the safe areas itself.
        ComposeView()
            .ignoresSafeArea()
            .overlay {
                // With App lock on, the app switcher shows a plain screen instead of your data.
                if scenePhase != .active && DayloIos.shared.hidesPreviews() {
                    Color(uiColor: .systemBackground).ignoresSafeArea()
                }
            }
    }
}
