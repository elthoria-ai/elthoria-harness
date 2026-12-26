import SwiftUI

@main
struct ElthoriaMobileApp: App {
    @StateObject private var store = ElthoriaMobileStore()

    var body: some Scene {
        WindowGroup {
            ContentView(store: store)
                .preferredColorScheme(.dark)
        }
    }
}
