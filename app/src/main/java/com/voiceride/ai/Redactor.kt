package com.voiceride.ai

/**
 * Masks personal details before anything is written to storage.
 * It catches phone numbers, emails and fields whose id says they hold a person's details.
 * It cannot recognise a name inside ordinary text, so captures must still be treated as private.
 */
object Redactor {

    // At least 9 digits (spaces, dashes, brackets allowed), so fares and distances are kept.
    private val phone = Regex("""\+?\p{Nd}(?:[ \-()]{0,2}\p{Nd}){8,}""")
    private val email = Regex("""[\w.+-]+@[\w-]+(?:\.[\w-]+)+""")
    private val personalId = Regex(
        """phone|(passenger|client|customer|rider|user|contact)\w*(name|photo|avatar)""",
        RegexOption.IGNORE_CASE,
    )

    fun clean(text: CharSequence?, viewId: String? = null): String {
        if (text.isNullOrBlank()) return ""
        if (viewId != null && personalId.containsMatchIn(viewId)) return "<hidden>"
        return text.toString()
            .replace(email, "<email>")
            .replace(phone, "<number>")
            .replace('\n', ' ')
            .trim()
    }
}
