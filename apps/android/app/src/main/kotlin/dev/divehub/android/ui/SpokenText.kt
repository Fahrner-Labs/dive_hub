package dev.divehub.android.ui

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.VerbatimTtsAnnotation
import androidx.compose.ui.text.buildAnnotatedString

private const val PPO2 = "ppO₂"
private const val PPO2_SPOKEN = "ppO2"

/**
 * [text] on screen, with each `ppO₂` spoken by TalkBack as `ppO2` instead of "ppO subscript two" (FAH-913). The drawn
 * text keeps its subscript; the spoken form is the plain letters it had before the subscript.
 */
fun spokenPpo2(text: String): AnnotatedString {
    if (!text.contains(PPO2)) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        var start = text.indexOf(PPO2)
        while (start >= 0) {
            addTtsAnnotation(VerbatimTtsAnnotation(PPO2_SPOKEN), start, start + PPO2.length)
            start = text.indexOf(PPO2, start + PPO2.length)
        }
    }
}

/** The spoken form of a plain-text TalkBack name, such as a field's content description. */
fun spokenPpo2Plain(text: String): String = text.replace(PPO2, PPO2_SPOKEN)
