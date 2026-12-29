package com.cardnest.vault.domain.model

/**
 * Curated card color themes inspired by major physical bank cards (HDFC, SBI, ICICI, Axis, Kotak, etc.).
 * Colors are stored as ARGB Long values so the domain layer stays free of Android/Compose UI imports.
 */
enum class CardColorPreset(
    val key: String,
    val label: String,
    val startColorArgb: Long,
    val endColorArgb: Long,
    val accentColorArgb: Long
) {
    MIDNIGHT_VAULT("midnight", "Midnight Vault", 0xFF0F172A, 0xFF1E3A5F, 0xFF38BDF8),
    HDFC_BLUE("hdfc", "HDFC Classic", 0xFF003B73, 0xFF0B66B2, 0xFF60A5FA),
    HDFC_INFINIA("hdfc_dark", "HDFC Metal", 0xFF14171A, 0xFF3B3526, 0xFFD4AF37),
    SBI_CRIMSON("sbi", "SBI Sapphire", 0xFF1A2980, 0xFF26D0CE, 0xFF93C5FD),
    ICICI_CORAL("icici", "ICICI Coral", 0xFF7C2D12, 0xFFEA580C, 0xFFFDBA74),
    AXIS_BURGUNDY("axis", "Axis Burgundy", 0xFF581C3C, 0xFF97144D, 0xFFF9A8D4),
    KOTAK_RED("kotak", "Kotak Crimson", 0xFF7F1D1D, 0xFFDC2626, 0xFFFCA5A5),
    EMERALD_TEAL("emerald", "Emerald Reserve", 0xFF064E3B, 0xFF0F766E, 0xFF34D399),
    AMEX_PLATINUM("amex", "Platinum Slate", 0xFF334155, 0xFF64748B, 0xFFE2E8F0);

    companion object {
        fun fromKey(key: String?): CardColorPreset {
            return entries.firstOrNull { it.key == key } ?: MIDNIGHT_VAULT
        }
    }
}
