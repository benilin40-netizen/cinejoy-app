import SwiftUI
import WebKit

struct CineJoyWebView: UIViewRepresentable {
    let url: URL
    let reloadToken: UUID
    @Binding var isOffline: Bool

    func makeCoordinator() -> Coordinator {
        Coordinator(appHost: url.host ?? "", isOffline: $isOffline)
    }

    func makeUIView(context: Context) -> WKWebView {
        let config = WKWebViewConfiguration()
        config.allowsInlineMediaPlayback = true
        config.allowsPictureInPictureMediaPlayback = true
        config.mediaTypesRequiringUserActionForPlayback = []
        config.preferences.isElementFullscreenEnabled = true
        config.preferences.javaScriptCanOpenWindowsAutomatically = false
        config.applicationNameForUserAgent = "CineJoyApp/1.0 iOS"

        let webView = WKWebView(frame: .zero, configuration: config)
        webView.navigationDelegate = context.coordinator
        webView.uiDelegate = context.coordinator
        webView.allowsBackForwardNavigationGestures = true
        webView.isOpaque = false
        let bg = UIColor(red: 11 / 255, green: 11 / 255, blue: 15 / 255, alpha: 1)
        webView.backgroundColor = bg
        webView.scrollView.backgroundColor = bg
        webView.scrollView.contentInsetAdjustmentBehavior = .never

        context.coordinator.lastReloadToken = reloadToken
        webView.load(URLRequest(url: url))
        return webView
    }

    func updateUIView(_ webView: WKWebView, context: Context) {
        if context.coordinator.lastReloadToken != reloadToken {
            context.coordinator.lastReloadToken = reloadToken
            if webView.url == nil {
                webView.load(URLRequest(url: url))
            } else {
                webView.reload()
            }
        }
    }

    final class Coordinator: NSObject, WKNavigationDelegate, WKUIDelegate {
        let appHost: String
        @Binding var isOffline: Bool
        var lastReloadToken = UUID()

        init(appHost: String, isOffline: Binding<Bool>) {
            self.appHost = appHost
            _isOffline = isOffline
        }

        func webView(
            _ webView: WKWebView,
            decidePolicyFor navigationAction: WKNavigationAction,
            decisionHandler: @escaping (WKNavigationActionPolicy) -> Void
        ) {
            guard let targetURL = navigationAction.request.url else {
                decisionHandler(.allow)
                return
            }

            let isMainFrame = navigationAction.targetFrame?.isMainFrame ?? false
            let scheme = targetURL.scheme?.lowercased() ?? ""

            if scheme == "http" || scheme == "https" {
                if !isMainFrame || targetURL.host?.lowercased() == appHost.lowercased() {
                    decisionHandler(.allow)
                } else {
                    UIApplication.shared.open(targetURL)
                    decisionHandler(.cancel)
                }
            } else {
                UIApplication.shared.open(targetURL)
                decisionHandler(.cancel)
            }
        }

        func webView(_ webView: WKWebView, didFinish navigation: WKNavigation!) {
            DispatchQueue.main.async {
                self.isOffline = false
            }
        }

        private func shouldShowOffline(for error: Error, webView: WKWebView) -> Bool {
            let nsError = error as NSError
            if nsError.code == NSURLErrorCancelled { return false }
            if let failing = nsError.userInfo[NSURLErrorFailingURLStringErrorKey] as? String,
               let failingHost = URL(string: failing)?.host?.lowercased(),
               !appHost.isEmpty {
                return failingHost == appHost.lowercased()
            }
            return webView.url == nil
        }

        func webView(
            _ webView: WKWebView,
            didFailProvisionalNavigation navigation: WKNavigation!,
            withError error: Error
        ) {
            if shouldShowOffline(for: error, webView: webView) {
                DispatchQueue.main.async {
                    self.isOffline = true
                }
            }
        }

        func webView(
            _ webView: WKWebView,
            didFail navigation: WKNavigation!,
            withError error: Error
        ) {
            if shouldShowOffline(for: error, webView: webView) {
                DispatchQueue.main.async {
                    self.isOffline = true
                }
            }
        }
    }
}
