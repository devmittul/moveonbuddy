package com.example.moveonbuddy

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.moveonbuddy.base.BaseActivity
import com.google.android.material.progressindicator.CircularProgressIndicator

class AskMeActivity : BaseActivity() {
    private lateinit var webView: WebView
    private lateinit var progressIndicator: CircularProgressIndicator
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ask_me)

        webView = findViewById(R.id.webView)
        progressIndicator = findViewById(R.id.progressIndicator)
        
        setupWebView()
    }
    
    private fun setupWebView() {
        try {
            // Enable JavaScript and other settings
            webView.settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                allowContentAccess = true
                useWideViewPort = true
                setSupportZoom(true)
                builtInZoomControls = true
                displayZoomControls = false
            }
            
            // Set forced dark mode for WebView
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                webView.settings.forceDark = android.webkit.WebSettings.FORCE_DARK_ON
            } else {
                // For older versions, we can try to inject CSS
                webView.setBackgroundColor(Color.parseColor("#1B1E25"))
            }
            
            // Load URL with progress indicator
            webView.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    progressIndicator.visibility = View.GONE
                    webView.visibility = View.VISIBLE
                }
            }
            
            webView.webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    super.onProgressChanged(view, newProgress)
                    progressIndicator.progress = newProgress
                }
            }
            
            // Initially hide WebView until loaded
            webView.visibility = View.INVISIBLE
            progressIndicator.visibility = View.VISIBLE
            
            // Load the URL from intent
            val url = intent.getStringExtra("url")
            if (!url.isNullOrEmpty()) {
                webView.loadUrl(url)
            } else {
                // Fallback URL if none is provided
                webView.loadUrl("https://www.bing.com/chat")
            }
        } catch (e: Exception) {
            e.printStackTrace()
            // Show error message
            progressIndicator.visibility = View.GONE
        }
    }
    
    override fun onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }
}
