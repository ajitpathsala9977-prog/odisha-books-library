package com.ajit.odishabookslibrary.core

/**
 * Central configuration for Odisha Books Library.
 * Replace YOUR_GITHUB_USERNAME and YOUR_WHATSAPP_NUMBER with your own values.
 */
object AppConfig {
    const val DATA_REPO_URL =
        "https://github.com/YOUR_GITHUB_USERNAME/odisha-books-library-data"

    const val DEFAULT_CATALOG_URL =
        "https://raw.githubusercontent.com/YOUR_GITHUB_USERNAME/odisha-books-library-data/main/catalog.json"

    const val WHATSAPP_NUMBER = "YOUR_WHATSAPP_NUMBER"

    const val WHATSAPP_URL = "https://wa.me/$WHATSAPP_NUMBER"

    const val SHARE_APP_TEXT =
        "Odisha Books Library — a clean offline-ready reader for self-uploaded educational PDFs."

    /**
     * Ad slots remain disabled by default behind this feature flag for clean, ad-free builds.
     */
    const val ENABLE_AD_SLOTS = false

    const val SAMPLE_CATALOG_SCHEMA = """{
  "version": 1,
  "updatedAt": "2026-12-29",
  "announcement": { "enabled": false, "title": "", "url": "" },
  "categories": [
    {
      "id": "syllabus",
      "title": "Syllabus",
      "classes": [
        {
          "id": "class-9",
          "title": "Class 9",
          "subjects": [
            {
              "id": "english",
              "title": "English",
              "items": [
                {
                  "id": "c9-eng-01",
                  "title": "Chapter 01",
                  "sizeBytes": 1840000,
                  "sha256": "<optional-lowercase-hex>",
                  "pdfUrl": "https://raw.githubusercontent.com/YOUR_GITHUB_USERNAME/odisha-books-library-data/main/pdfs/syllabus/class-9/english/chapter-01.pdf"
                }
              ]
            }
          ]
        }
      ]
    }
  ]
}"""

    fun announcementsUrlFor(catalogUrl: String): String {
        val trimmed = catalogUrl.trim()
        val lastSlash = trimmed.lastIndexOf('/')
        return if (lastSlash > "https://".length) {
            trimmed.substring(0, lastSlash + 1) + "announcements.json"
        } else {
            ""
        }
    }

    fun isPlaceholderCatalogUrl(url: String): Boolean =
        url.contains("YOUR_GITHUB_USERNAME", ignoreCase = true)

    fun isPlaceholderWhatsApp(): Boolean =
        WHATSAPP_NUMBER.contains("YOUR_WHATSAPP_NUMBER", ignoreCase = true) || WHATSAPP_NUMBER.isBlank()
}
