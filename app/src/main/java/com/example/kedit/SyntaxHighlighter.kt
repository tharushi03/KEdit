package com.example.kedit

import android.graphics.Color
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.style.ForegroundColorSpan
import android.widget.EditText
import java.util.regex.Pattern

import android.content.Context
import org.xmlpull.v1.XmlPullParser

fun loadKeywordsFromXml(context: Context, resId: Int): List<String> {
    val keywords = mutableListOf<String>()
    val parser = context.resources.getXml(resId)
    var eventType = parser.eventType

    while (eventType != XmlPullParser.END_DOCUMENT) {
        if (eventType == XmlPullParser.START_TAG && parser.name == "keyword") {
            keywords.add(parser.nextText())
        }
        eventType = parser.next()
    }

    return keywords
}

class SyntaxHighlighter(private val editText: EditText) {

    // Vibrant color scheme
    private val keywordColor = Color.parseColor("#FF6B6B")      // Vibrant red
    private val stringColor = Color.parseColor("#4ECDC4")       // Vibrant teal
    private val commentColor = Color.parseColor("#95E1D3")      // Light mint
    private val numberColor = Color.parseColor("#FFE66D")       // Vibrant yellow
    private val operatorColor = Color.parseColor("#FF8B94")     // Pink (unused currently)
    private val functionColor = Color.parseColor("#A8E6CF")     // Light green
    private val classColor = Color.parseColor("#C7CEEA")        // Light purple (unused currently)

    private var currentLanguage: Language = Language.PLAIN

    enum class Language {
        JAVA, KOTLIN, PYTHON, JAVASCRIPT, CPP, C, HTML, CSS, XML, JSON, PLAIN
    }

    fun detectLanguage(fileName: String): Language {
        val extension = fileName.trim().substringAfterLast('.', "").lowercase()

        return when (extension) {
            "java" -> Language.JAVA
            "kt", "kts" -> Language.KOTLIN
            "py" -> Language.PYTHON
            "js", "ts" -> Language.JAVASCRIPT
            "cpp", "cxx", "cc" -> Language.CPP
            "c", "h" -> Language.C
            "html", "htm" -> Language.HTML
            "css" -> Language.CSS
            "xml" -> Language.XML
            "json" -> Language.JSON
            else -> Language.PLAIN
        }
    }

    fun applySyntaxHighlighting(fileName: String) {
        currentLanguage = detectLanguage(fileName)
        if (currentLanguage == Language.PLAIN) return

        val text = editText.text
        if (text.isEmpty()) return

        // Clear existing color spans
        val existingSpans = text.getSpans(0, text.length, ForegroundColorSpan::class.java)
        existingSpans.forEach { text.removeSpan(it) }

        // Language-specific highlighting
        when (currentLanguage) {
            Language.JAVA -> highlightJava(text)
            Language.KOTLIN -> highlightKotlin(text)
            Language.PYTHON -> highlightPython(text)
            Language.CPP, Language.C -> highlightCpp(text)
            else -> return
        }
    }

    private fun highlightJava(spannable: Spannable) {
        val keywords = loadKeywordsFromXml(editText.context, R.xml.keywords_java)
        highlightKeywords(spannable, keywords.toTypedArray(), keywordColor)
        highlightStrings(spannable)
        highlightComments(spannable, "//", "/*", "*/")
        highlightNumbers(spannable)
        highlightFunctions(spannable)
    }


    private fun highlightKotlin(spannable: Spannable) {
        val keywords = loadKeywordsFromXml(editText.context, R.xml.keywords_kotlin)
        highlightKeywords(spannable, keywords.toTypedArray(), keywordColor)
        highlightStrings(spannable)
        highlightComments(spannable, "//", "/*", "*/")
        highlightNumbers(spannable)
        highlightFunctions(spannable)
    }

    private fun highlightPython(spannable: Spannable) {
        val keywords = loadKeywordsFromXml(editText.context, R.xml.keywords_python)
        highlightKeywords(spannable, keywords.toTypedArray(), keywordColor)
        highlightStrings(spannable)
        highlightComments(spannable, "#", "'''", "'''")
        highlightNumbers(spannable)
        highlightFunctions(spannable)
    }

    private fun highlightC(spannable: Spannable) {
        val keywords = loadKeywordsFromXml(editText.context, R.xml.keywords_c)
        highlightKeywords(spannable, keywords.toTypedArray(), keywordColor)
        highlightStrings(spannable)
        highlightComments(spannable, "//", "/*", "*/")
        highlightNumbers(spannable)
        highlightFunctions(spannable)
    }

    private fun highlightCpp(spannable: Spannable) {
        val keywords = loadKeywordsFromXml(editText.context, R.xml.keywords_cpp)
        highlightKeywords(spannable, keywords.toTypedArray(), keywordColor)
        highlightStrings(spannable)
        highlightComments(spannable, "//", "/*", "*/")
        highlightNumbers(spannable)
        highlightFunctions(spannable)
    }



    private fun highlightKeywords(spannable: Spannable, keywords: Array<String>, color: Int) {
        for (keyword in keywords) {
            val pattern = Pattern.compile("\\b$keyword\\b")
            val matcher = pattern.matcher(spannable)
            while (matcher.find()) {
                spannable.setSpan(ForegroundColorSpan(color), matcher.start(), matcher.end(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
    }

    private fun highlightStrings(spannable: Spannable) {
        val stringPatterns = arrayOf("\"[^\"]*\"", "'[^']*'")
        for (pattern in stringPatterns) {
            val regex = Pattern.compile(pattern)
            val matcher = regex.matcher(spannable)
            while (matcher.find()) {
                spannable.setSpan(ForegroundColorSpan(stringColor), matcher.start(), matcher.end(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
    }

    private fun highlightComments(spannable: Spannable, singleLine: String, multiStart: String, multiEnd: String) {
        val singlePattern = Pattern.compile("$singleLine.*$", Pattern.MULTILINE)
        val singleMatcher = singlePattern.matcher(spannable)
        while (singleMatcher.find()) {
            spannable.setSpan(ForegroundColorSpan(commentColor), singleMatcher.start(), singleMatcher.end(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        val multiPattern = Pattern.compile("$multiStart.*?$multiEnd", Pattern.DOTALL)
        val multiMatcher = multiPattern.matcher(spannable)
        while (multiMatcher.find()) {
            spannable.setSpan(ForegroundColorSpan(commentColor), multiMatcher.start(), multiMatcher.end(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }

    private fun highlightNumbers(spannable: Spannable) {
        val numberPattern = Pattern.compile("\\b\\d+\\.?\\d*\\b")
        val numberMatcher = numberPattern.matcher(spannable)
        while (numberMatcher.find()) {
            spannable.setSpan(ForegroundColorSpan(numberColor), numberMatcher.start(), numberMatcher.end(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }

    private fun highlightFunctions(spannable: Spannable) {
        val functionPattern = Pattern.compile("\\b([a-zA-Z_][a-zA-Z0-9_]*)\\s*\\(")
        val functionMatcher = functionPattern.matcher(spannable)
        while (functionMatcher.find()) {
            spannable.setSpan(ForegroundColorSpan(functionColor), functionMatcher.start(1), functionMatcher.end(1), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }
}