package com.example.util

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import java.util.Collections

/**
 * Utilitas untuk mencetak laporan HTML menjadi dokumen PDF A4 penuh warna melalui Android PrintManager.
 * Menjaga referensi aktif WebView hingga halaman selesai dirender agar tidak terkena GC lebih awal.
 */
object PdfExporter {

    private val activePrintWebViews: MutableSet<WebView> =
        Collections.synchronizedSet(mutableSetOf())

    fun printHtmlAsPdf(context: Context, htmlContent: String, jobName: String = "Laporan_Depot_Air_Minum") {
        val webView = WebView(context).apply {
            settings.javaScriptEnabled = false
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
        }
        activePrintWebViews.add(webView)
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String) {
                try {
                    createWebPrintJob(context, view, jobName)
                } finally {
                    activePrintWebViews.remove(view)
                }
            }
        }
        webView.loadDataWithBaseURL("https://toya.local/", htmlContent, "text/html", "UTF-8", null)
    }

    private fun createWebPrintJob(context: Context, webView: WebView, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val printAdapter = webView.createPrintDocumentAdapter(jobName)
        val attributes = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()
        printManager.print(jobName, printAdapter, attributes)
    }
}
