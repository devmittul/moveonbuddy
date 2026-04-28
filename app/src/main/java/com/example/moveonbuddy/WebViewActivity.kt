package com.example.moveonbuddy

import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import com.example.moveonbuddy.base.BaseActivity
import com.google.android.material.progressindicator.CircularProgressIndicator

class WebViewActivity : BaseActivity() {
    private val TAG = "WebViewActivity"
    private lateinit var webView: WebView
    private lateinit var progressIndicator: CircularProgressIndicator
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Make the activity fullscreen
        window.setFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN,
            WindowManager.LayoutParams.FLAG_FULLSCREEN
        )
        
        // Hide the action bar if it exists
        supportActionBar?.hide()
        
        setContentView(R.layout.activity_webview)

        webView = findViewById(R.id.webView)
        progressIndicator = findViewById(R.id.progressIndicator)
        
        setupWebView()
    }
    
    private fun setupWebView() {
        // Enable JavaScript and other settings
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowContentAccess = true
            useWideViewPort = true
            loadWithOverviewMode = true
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            cacheMode = WebSettings.LOAD_NO_CACHE
            userAgentString = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36"
        }
        
        // Set dark mode for WebView
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            webView.settings.forceDark = WebSettings.FORCE_DARK_ON
        } else {
            // For older versions, we can try to inject CSS
            webView.setBackgroundColor(Color.parseColor("#1B1E25"))
        }
        
        // Load URL with progress indicator
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                Log.d(TAG, "Page loaded successfully: $url")
                progressIndicator.visibility = View.GONE
                webView.visibility = View.VISIBLE
                
                // Inject CSS to hide any unwanted headers
                injectCSS()
            }
            
            override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                super.onReceivedError(view, request, error)
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                    Log.e(TAG, "WebView error: ${error?.errorCode} - ${error?.description}")
                    Toast.makeText(this@WebViewActivity, 
                        "Failed to load page: ${error?.description}", 
                        Toast.LENGTH_LONG).show()
                } else {
                    Log.e(TAG, "WebView error occurred")
                    Toast.makeText(this@WebViewActivity, 
                        "Failed to load page", 
                        Toast.LENGTH_LONG).show()
                }
                progressIndicator.visibility = View.GONE
            }
        }
        
        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                super.onProgressChanged(view, newProgress)
                Log.d(TAG, "Loading progress: $newProgress%")
                progressIndicator.progress = newProgress
                
                if (newProgress == 100) {
                    // Ensure visibility is set correctly when fully loaded
                    progressIndicator.visibility = View.GONE
                    webView.visibility = View.VISIBLE
                }
            }
        }
        
        // Initially hide WebView until loaded
        webView.visibility = View.INVISIBLE
        progressIndicator.visibility = View.VISIBLE
        
        // Get URL from intent
        val url = intent.getStringExtra("url")
        if (!url.isNullOrEmpty()) {
            Log.d(TAG, "Loading URL: $url")
            webView.loadUrl(url)
        } else {
            Log.e(TAG, "No URL provided in intent")
            Toast.makeText(this, "No URL provided", Toast.LENGTH_LONG).show()
            progressIndicator.visibility = View.GONE
        }
    }
    
    private fun injectCSS() {
        // Inject CSS to hide headers or other elements
        val css = """
            header, .header, .site-header, nav, .navigation, .toolbar, .app-bar {
                display: none !important;
            }
            
            body {
                padding-top: 0 !important;
                margin-top: 0 !important;
            }
        """
        
        val jsCode = "javascript:(function() {" +
                "var style = document.createElement('style');" +
                "style.type = 'text/css';" +
                "style.innerHTML = \"$css\";" +
                "document.head.appendChild(style);" +
                "})();"
        
        webView.evaluateJavascript(jsCode, null)
    }
    
    override fun onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }
}
