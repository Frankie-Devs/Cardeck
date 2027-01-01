// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.ocr

data class ParsedCardInfo(
    val fullName: String = "",
    val jobTitle: String = "",
    val company: String = "",
    val phones: List<String> = emptyList(),
    val bankAccounts: List<String> = emptyList(),
    val interbankAccounts: List<String> = emptyList(),
    val emails: List<String> = emptyList(),
    val websites: List<String> = emptyList(),
    val socials: List<String> = emptyList(),
    val address: String = ""
)

/**
 * Analizador heurístico de texto extraído de tarjetas de presentación (frente y reverso)
 * con soporte para español e inglés, incluyendo detección de cuentas bancarias (14 dígitos, etc.)
 * y cuentas interbancarias CCI (20 dígitos).
 */
object CardTextParser {

    private val emailRegex = Regex(
        pattern = "[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}"
    )

    private val urlRegex = Regex(
        pattern = "(?i)\\b((?:https?://|www\\.)[a-z0-9\\-]+(?:\\.[a-z0-9\\-]+)+(?:/[^\\s]*)?|[a-z0-9\\-]+\\.(?:com|pe|org|net|io|co|dev|app|studio|ai|es|mx|cl|ar|ec|bo|biz|info)(?:/[^\\s]*)?)"
    )

    // Etiquetas explícitas de CCI / cuenta interbancaria (20 dígitos con o sin espacios/guiones)
    private val labeledInterbankRegex = Regex(
        pattern = "(?i)(?:\\b(?:c\\.?\\s*c\\.?\\s*i\\.?|cta\\.?\\s*interbancaria|cuenta\\s+interbancaria|interbancaria)\\b\\s*[:\\->»#°\\s]*)(\\d(?:[\\s\\-]?\\d){19})(?!\\d)"
    )

    // Secuencia de 20 dígitos contiguos o unidos por guiones (siempre es cuenta interbancaria CCI)
    private val unlabeledInterbankRegex = Regex(
        pattern = "(?<!\\d)(\\d(?:\\-?\\d){19})(?!\\d)"
    )

    // Etiquetas explícitas de banco o cuenta bancaria (10 a 20 dígitos; si son 20 va a CCI, 10..19 a cuenta bancaria)
    private val labeledBankAccountRegex = Regex(
        pattern = "(?i)(?:[>»]?\\b(?:bcp|bbva|interbank|scotiabank|banbif|pichincha|mibanco|gnbb|falabella|ripley|banco(?:\\s+de\\s+la\\s+naci[oó]n)?|b\\.?n\\.?|cta\\.?\\s*(?:cte\\.?|corriente|ahorros?|bancaria|soles|d[oó]lares|detracci[oó]n|s/|\\$)?|cuenta\\s*(?:corriente|de\\s+ahorros?|ahorros?|bancaria|soles|d[oó]lares|detracci[oó]n)?)\\b[>»:\\-\\s#°.]*)(\\d(?:[\\s\\-]?\\d){9,19})(?!\\d)"
    )

    // Secuencia de 13 a 19 dígitos contiguos o unidos por guiones sin '+' (ej. BCP 14 dígitos, Interbank 13, BBVA 18)
    private val unlabeledBankAccountRegex = Regex(
        pattern = "(?<![+\\d])(\\d(?:\\-?\\d){12,18})(?!\\d)"
    )

    // RUC peruano etiquetado (11 dígitos) para no confundirlo con un teléfono
    private val labeledRucRegex = Regex(
        pattern = "(?i)\\br\\.?u\\.?c\\.?\\s*[:\\-]?\\s*(?:10|20)\\d{9}\\b"
    )

    private val phoneRegex = Regex(
        pattern = listOf(
            "\\+\\d{1,3}[\\s.\\-]?(?:\\(\\d{1,4}\\)[\\s.\\-]?)?\\d{2,4}(?:[\\s.\\-]?\\d{3,4}){1,2}",
            "\\(\\d{1,4}\\)[\\s.\\-]?\\d{3,4}(?:[\\s.\\-]?\\d{3,4})?",
            "\\b\\d{2}[\\s.\\-]\\d{3,4}[\\s.\\-]\\d{3,4}(?:[\\s.\\-]\\d{2,4})?\\b",
            "\\b\\d{3,4}(?:[\\s.\\-]\\d{3,4}){1,2}\\b",
            "\\b\\d{7,12}\\b"
        ).joinToString("|")
    )

    private val socialHandleRegex = Regex(
        pattern = "(?:^|\\s)(@[a-zA-Z0-9._]{3,30})\\b"
    )

    private val socialDomains = listOf(
        "linkedin.com", "instagram.com", "facebook.com", "fb.com",
        "twitter.com", "x.com", "tiktok.com", "youtube.com",
        "github.com", "behance.net", "dribbble.com", "wa.me"
    )

    private val jobTitleKeywords = listOf(
        "gerente", "director", "directora", "ceo", "cto", "cfo", "coo", "cio",
        "fundador", "fundadora", "co-fundador", "founder", "co-founder",
        "ingeniero", "ingeniera", "engineer", "arquitecto", "arquitecta", "architect",
        "diseñador", "diseñadora", "designer", "abogado", "abogada", "lawyer",
        "contador", "contadora", "consultor", "consultora", "consultant",
        "manager", "lead", "jefe", "jefa", "coordinador", "coordinadora",
        "especialista", "specialist", "analista", "analyst", "asesor", "asesora",
        "ejecutivo", "ejecutiva", "executive", "ventas", "sales", "marketing",
        "desarrollador", "desarrolladora", "developer", "socio", "socia", "partner",
        "presidente", "president", "supervisor", "supervisora", "administrador",
        "médico", "medico", "doctor", "doctora", "dr.", "dra.", "lic.", "ing.", "arq.",
        "fotógrafo", "fotografo", "productor", "productora", "representante"
    )

    private val companySuffixKeywords = listOf(
        "s.a.c.s", "s.a.c", "s.a.", "s.r.l", "e.i.r.l", "s.a", "sac", "srl", "eirl",
        "llc", "inc.", "inc", "corp.", "corp", "ltd", "gmbh",
        "studio", "studios", "labs", "lab", "group", "grupo", "solutions", "soluciones",
        "servicios", "services", "consulting", "consultores", "agency", "agencia",
        "inmobiliaria", "constructora", "clínica", "clinica", "asociados", "partners",
        "tecnología", "tecnologia", "tech", "digital", "media", "peru", "perú"
    )

    private val addressKeywords = listOf(
        "av.", "av ", "avenida", "calle", "cl.", "jr.", "jirón", "jiron", "psje", "pasaje",
        "mz.", "mz ", "manzana", "lt.", "lote", "urb.", "urbanización", "piso", "of.", "oficina",
        "int.", "interior", "dpto", "suite", "ste.", "st.", "ave.", "blvd", "road", "rd.",
        "lima", "miraflores", "san isidro", "surco", "san borja", "callao", "barranco",
        "perú", "peru", "bogotá", "madrid", "cdmx", "santiago", "buenos aires"
    )

    fun parse(frontText: String, backText: String): ParsedCardInfo {
        val combined = listOf(frontText, backText)
            .filter { it.isNotBlank() }
            .joinToString("\n")
        if (combined.isBlank()) return ParsedCardInfo()

        val allLines = combined.lines()
            .map { it.trim().replace(Regex("\\s+"), " ") }
            .filter { it.isNotEmpty() }

        val emails = linkedSetOf<String>()
        val websites = linkedSetOf<String>()
        val socials = linkedSetOf<String>()
        val phones = linkedSetOf<String>()
        val seenPhoneDigits = mutableSetOf<String>()
        val bankAccounts = linkedSetOf<String>()
        val interbankAccounts = linkedSetOf<String>()
        val addressLines = mutableListOf<String>()
        val candidateLines = mutableListOf<String>()

        for (line in allLines) {
            var remaining = line

            // 1. Emails
            emailRegex.findAll(line).forEach { match ->
                emails.add(match.value.lowercase())
                remaining = remaining.replace(match.value, " ")
            }

            // 2. URLs / Redes sociales
            urlRegex.findAll(remaining).forEach { match ->
                val rawUrl = match.value.trimEnd('.', ',', ';', ')')
                val lower = rawUrl.lowercase()
                if (socialDomains.any { lower.contains(it) }) {
                    socials.add(rawUrl)
                } else if (!emails.any { it.endsWith(lower) }) {
                    websites.add(rawUrl)
                }
                remaining = remaining.replace(match.value, " ")
            }

            // 3. Handles @usuario
            socialHandleRegex.findAll(remaining).forEach { match ->
                val handle = match.groupValues[1]
                if (handle.length >= 4) {
                    socials.add(handle)
                    remaining = remaining.replace(handle, " ")
                }
            }

            // 4. Cuentas interbancarias CCI (20 dígitos) — extraer ANTES de cuentas bancarias y teléfonos
            labeledInterbankRegex.findAll(remaining).toList().forEach { match ->
                val digits = match.groupValues[1].filter { it.isDigit() }
                if (digits.length == 20) {
                    interbankAccounts.add(digits)
                    remaining = remaining.replace(match.value, " ")
                }
            }
            unlabeledInterbankRegex.findAll(remaining).toList().forEach { match ->
                val digits = match.groupValues[1].filter { it.isDigit() }
                if (digits.length == 20) {
                    interbankAccounts.add(digits)
                    remaining = remaining.replace(match.value, " ")
                }
            }

            // 5. Cuentas bancarias (14 dígitos BCP, 13-19 dígitos contiguos/con guiones, o 10-19 con etiqueta de banco/cuenta)
            labeledBankAccountRegex.findAll(remaining).toList().forEach { match ->
                val digits = match.groupValues[1].filter { it.isDigit() }
                when (digits.length) {
                    20 -> {
                        interbankAccounts.add(digits)
                        remaining = remaining.replace(match.value, " ")
                    }
                    in 10..19 -> {
                        bankAccounts.add(digits)
                        remaining = remaining.replace(match.value, " ")
                    }
                }
            }
            unlabeledBankAccountRegex.findAll(remaining).toList().forEach { match ->
                val digits = match.groupValues[1].filter { it.isDigit() }
                if (digits.length in 13..19) {
                    bankAccounts.add(digits)
                    remaining = remaining.replace(match.value, " ")
                }
            }

            // 6. Excluir RUC etiquetado de la detección de teléfonos
            val phoneScanTarget = labeledRucRegex.replace(remaining, " ")

            // 7. Teléfonos (7..12 dígitos, o hasta 13 si lleva '+' internacional; nunca 14+ ni cuentas bancarias)
            phoneRegex.findAll(phoneScanTarget).forEach { match ->
                val rawPhone = match.value.trim()
                val digits = rawPhone.filter { it.isDigit() }
                val hasPlus = rawPhone.startsWith("+")
                val validPhoneLength = if (hasPlus) digits.length in 8..13 else digits.length in 7..12
                if (validPhoneLength && digits !in bankAccounts && digits !in interbankAccounts) {
                    if (seenPhoneDigits.add(digits)) {
                        phones.add(rawPhone)
                    }
                    remaining = remaining.replace(rawPhone, " ")
                }
            }

            val cleaned = remaining
                .replace(
                    Regex(
                        "(?i)\\b(tel\\.?|telf\\.?|cel\\.?|móvil|movil|whatsapp|wsp|email|e-mail|correo|web|dir\\.?|dirección|direccion|bcp|bbva|interbank|scotiabank|banbif|pichincha|cci|c\\.c\\.i\\.?|cta\\.?\\s*cte\\.?|cta\\.?|cuenta\\s*(?:corriente|bancaria|interbancaria|ahorros?)?)\\s*:?"
                    ),
                    ""
                )
                .trim(' ', '-', '|', '/', '•', '·', ':', ',', '>', '<', '»', '«')

            if (cleaned.length < 2) continue

            val lowerCleaned = cleaned.lowercase()
            val looksLikeAddress = addressKeywords.any { lowerCleaned.contains(it) } &&
                (cleaned.any { it.isDigit() } || cleaned.length > 18)

            if (looksLikeAddress) {
                addressLines.add(cleaned)
            } else {
                candidateLines.add(cleaned)
            }
        }

        // Clasificar cargo, empresa y nombre entre las líneas candidatas
        var jobTitle = ""
        var company = ""
        var fullName = ""

        val remainingAfterJobAndCompany = mutableListOf<String>()

        for (line in candidateLines) {
            val lower = line.lowercase()
            val isCompany = companySuffixKeywords.any { kw ->
                Regex("(?i)(?:^|\\b)${Regex.escape(kw)}(?:\\b|$)").containsMatchIn(lower)
            }
            val isJob = jobTitleKeywords.any { kw ->
                Regex("(?i)(?:^|\\b)${Regex.escape(kw)}(?:\\b|$)").containsMatchIn(lower)
            }

            when {
                isJob && jobTitle.isEmpty() -> jobTitle = line
                isCompany && company.isEmpty() -> company = line
                else -> remainingAfterJobAndCompany.add(line)
            }
        }

        // Elegir el nombre completo: preferir una línea de 2 a 4 palabras sin dígitos
        val nameCandidate = remainingAfterJobAndCompany.firstOrNull { line ->
            val words = line.split(" ").filter { it.isNotBlank() }
            words.size in 2..4 && line.none { it.isDigit() } && line.length in 5..42
        } ?: remainingAfterJobAndCompany.firstOrNull { line ->
            line.none { it.isDigit() } && line.length in 3..42
        }

        if (nameCandidate != null) {
            fullName = nameCandidate
            remainingAfterJobAndCompany.remove(nameCandidate)
        }

        // Si aún no hay empresa, intentar derivarla de otra línea restante o del dominio de correo
        if (company.isEmpty()) {
            company = remainingAfterJobAndCompany.firstOrNull { it.length in 2..40 }
                ?: inferCompanyFromEmail(emails.firstOrNull())
        }

        return ParsedCardInfo(
            fullName = fullName,
            jobTitle = jobTitle,
            company = company,
            phones = phones.toList(),
            bankAccounts = bankAccounts.toList(),
            interbankAccounts = interbankAccounts.toList(),
            emails = emails.toList(),
            websites = websites.toList(),
            socials = socials.toList(),
            address = addressLines.distinct().joinToString(", ")
        )
    }

    private fun inferCompanyFromEmail(email: String?): String {
        if (email.isNullOrBlank()) return ""
        val domain = email.substringAfter('@', "").substringBefore('.', "").lowercase()
        val genericProviders = setOf(
            "gmail", "hotmail", "outlook", "live", "yahoo", "icloud", "proton", "protonmail", "me"
        )
        if (domain.isBlank() || domain in genericProviders) return ""
        return domain.replaceFirstChar { it.uppercase() }
    }
}
