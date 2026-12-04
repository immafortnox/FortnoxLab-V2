package com.example

/**
 * Фотобумага (Print) — подложка для печати на финальном этапе аналогового пайплайна.
 */
enum class PrintPaperProfile(
    val label: String,
    val subtitle: String,
    val shaderCode: Int,
    val accentHex: Long
) {
    CLEAN("Чистая", "Нейтральная передача без подложки", 0, 0xFFE5E5EA),
    KODAK_ENDURA("Глянец", "Глянцевая бумага, глубокий контраст и тёплый тон", 1, 0xFFFFB74D),
    FUJIFILM("Мягкая", "Мягкие оттенки кожи и чистые тени", 2, 0xFF4ECDC4),
    ILFORD_BW("Ч/Б", "Серебряно-желатиновая монохромная фотобумага", 3, 0xFFD1D1D6)
}
