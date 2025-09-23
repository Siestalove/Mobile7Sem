package com.example.mobileapp.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.mobileapp.R
import android.webkit.WebView
import android.webkit.WebViewClient

class RulesFragment : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_rules, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val webView: WebView = view.findViewById(R.id.webViewRules)
        webView.webViewClient = WebViewClient()
        // Placeholder HTML from res/raw; file will be added as rules.html
        val url = "file:///android_res/raw/rules.html"
        webView.loadUrl(url)
    }
}


