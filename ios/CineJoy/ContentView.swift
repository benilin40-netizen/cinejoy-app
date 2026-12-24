import SwiftUI

struct ContentView: View {
    private let startURL = URL(string: "https://cinejoy.benilin40.workers.dev/")!
    @State private var isOffline = false
    @State private var reloadToken = UUID()

    var body: some View {
        ZStack {
            Color(red: 11 / 255, green: 11 / 255, blue: 15 / 255)
                .ignoresSafeArea()

            CineJoyWebView(
                url: startURL,
                reloadToken: reloadToken,
                isOffline: $isOffline
            )
            .ignoresSafeArea(edges: .bottom)
            .opacity(isOffline ? 0 : 1)

            if isOffline {
                VStack(spacing: 16) {
                    Image("AppIconPreview")
                        .resizable()
                        .scaledToFit()
                        .frame(width: 84, height: 84)
                        .clipShape(RoundedRectangle(cornerRadius: 18, style: .continuous))
                        .opacity(0.95)

                    Text("Unable to reach CineJoy")
                        .font(.system(size: 21, weight: .bold))
                        .foregroundColor(.white)

                    Text("Check your internet connection and try again.")
                        .font(.system(size: 14))
                        .foregroundColor(Color(red: 161 / 255, green: 161 / 255, blue: 181 / 255))
                        .multilineTextAlignment(.center)

                    Button {
                        isOffline = false
                        reloadToken = UUID()
                    } label: {
                        Text("Retry")
                            .font(.system(size: 15, weight: .semibold))
                            .foregroundColor(.white)
                            .frame(minWidth: 148)
                            .padding(.vertical, 12)
                            .padding(.horizontal, 28)
                            .background(
                                LinearGradient(
                                    colors: [
                                        Color(red: 1.0, green: 45 / 255, blue: 111 / 255),
                                        Color(red: 1.0, green: 77 / 255, blue: 46 / 255),
                                    ],
                                    startPoint: .topLeading,
                                    endPoint: .bottomTrailing
                                )
                            )
                            .clipShape(RoundedRectangle(cornerRadius: 10, style: .continuous))
                    }
                    .padding(.top, 8)
                }
                .padding(32)
            }
        }
        .statusBar(hidden: false)
    }
}
