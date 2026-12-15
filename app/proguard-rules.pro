# Keep WebView @JavascriptInterface methods used by BrowsoclastJsBridge
-keepclassmembers class com.example.browsoclast.browser.BrowsoclastJsBridge {
    @android.webkit.JavascriptInterface <methods>;
}
-keepattributes *Annotation*
