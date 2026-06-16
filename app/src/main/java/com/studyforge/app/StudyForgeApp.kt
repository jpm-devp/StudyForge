package com.studyforge.app

import android.app.Application
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import dagger.hilt.android.HiltAndroidApp

/**
 * Application class for StudyForge.
 * Annotated with @HiltAndroidApp to trigger Hilt's code generation.
 */
@HiltAndroidApp
class StudyForgeApp : Application() {

    override fun onCreate() {
        super.onCreate()
        // Initialize PdfBox resources (fonts, CMap tables) early so first parse is fast
        PDFBoxResourceLoader.init(applicationContext)
    }
}
