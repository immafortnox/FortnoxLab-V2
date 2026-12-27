package com.example

// Editorial order is independent of the files that define the recipes.
internal fun curate(input: List<FilmPreset>): List<FilmPreset> = buildList {
    val catalog = input.associateBy { it.id }
    add(catalog.getValue("bypass_raw"))
    fun section(category: PresetCategory, vararg ids: String) {
        for (id in ids) {
            val look = catalog.getValue(id)
            add(if (category == look.category) look else look.copy(category = category, subtitle = category.label))
        }
    }
    section(PresetCategory.SLIDE_COLOR,
        // Portrait and soft daylight
        "kodak_portra_160", "kodak_portra_400", "kodak_portra_800", "fuji_pro_400h",
        "fuji_natura_1600", "prism_linen", "prism_fern", "parisian_bistro_terrace",
        "porcelain_neon", "plum_sage_album",
        // Warm street
        "kodak_gold_200", "fuji_c200", "fuji_superia_400", "agfa_vista_200",
        "prism_walnut", "suburbia_mint_74", "reference_veranda_twilight", "honey_veil",
        "amber_boulevard_dusk",
        // Slide and saturated colour
        "fuji_provia_100f", "kodak_ektachrome_e100", "kodachrome_64", "kodak_ektar_100",
        "fuji_velvia_50", "agfa_ultra_50", "kodak_aerocolor_125", "harman_phoenix_200",
        // Vintage stocks
        "polaroid_sx70", "sovcolor_co32d", "lomochrome_metropolis_100", "ilford_hp5_400",
        "kodak_trix_400",
    )
    section(PresetCategory.CINE_FILM,
        // Daylight
        "cinestill_400d", "kodak_vision3_250d", "eastman_color_5247", "fuji_vivid_8543",
        "kodak_super8_200t", "alpine_daylight_16mm", "call_me_riviera_35mm", "her_warm_coral",
        "wes_grand_pastel", "teahouse_apricot_celadon",
        // Colour processes
        "technicolor_twostrip_1928", "technicolor_iv", "editorial_lab_glow", "anamorphic_teal_orange",
        "solar_backlight_bloom", "stage_spotlight_500t", "blade_amber_dusk_2049", "crystal_salon_500t",
        // Evening
        "kodak_vision3_500t", "fuji_eterna_500t", "cinestill_800t", "blue_tungsten",
        "sodium_blue_hour", "copper_asphalt", "amber_smog_concrete", "hangar_flash_800t",
        "jade_blinds_500t", "emerald_smoke_90s", "fiery_veil_dream", "prism_corridor",
        "prism_platform",
        // Night and tungsten
        "amber_violet_city", "garland_lilac_bedroom", "reference_cross_screen_avenue", "cobalt_anamorphic_streak",
        "winter_midnight_800t", "drive_midnight_neon", "wong_kar_wai_express", "fallen_angels_95",
        "day_for_night_35mm", "cinema_push_3200", "velvet_moon_editorial", "prism_theatre",
        "dual_gel_neonoir",
    )
    section(PresetCategory.EXPERIMENTAL,
        // Surreal skies
        "facade_eclipse", "glass_thunder", "solar_mirage", "glass_gilt",
        "fable_cinder", "afterglow_salt", "mirage_lake", "afterglow_lagoon",
        "coral_trunks", "iris_oasis", "glass_peacock", "prism_orchard",
        "prism_fossil",
        // False colour gardens
        "kodak_aerochrome_ir", "crimson_cyan_garden", "iris_infra", "ion_garden",
        "polar_moss", "reagent_lichen", "glass_fern", "reference_cobalt_grove",
        "reagent_salt", "amber_lichen", "botanica_70s_greenpeak", "dreamcore_surreal_jungle",
        "facade_marigold", "lantern_firefly", "lantern_pollen", "lantern_honey",
        "lantern_salt",
        // Sorbet and pastel
        "sorbet_cloud", "glass_citrus", "glass_tea", "afterglow_porcelain",
        "district_pool", "glass_plum", "cyber_sakura_800", "y2k_porcelain_sakura",
        "iridescent_pearl_xr", "frost_rim", "frost_canopy", "glacial_fern",
        "district_towers", "range_wisteria", "mirage_bell",
        // Warm jewels
        "cinnabar_basin", "cobalt_clay", "cobalt_copper_alchemist", "editorial_cobalt_ruby_gel",
        "editorial_scarlet_veil", "crimson_dusk_canopy", "velvet_sunset_haze", "twilight_coral_neon",
        "lantern_ribbon", "afterglow_corona", "range_fireglass", "fire_ink",
        "ember_oxide", "carbon_arc", "mirage_veil",
        // Neon
        "pink_mercury", "pink_discharge", "orchid_sodium", "neon_saffron",
        "phosphor_ice", "facade_atrium", "last_service", "ember_stage",
        "glass_arcade", "district_courtyard", "tangerine_cyan_gel", "harbor_neon_cross",
        "cobalt_lime_nocturne", "chartreuse_sunset_stairs", "editorial_acid_chrome", "acid_night_push_3200",
        "amber_cyber_chrome", "violet_prism_dusk", "synthwave_horizon_84", "amethyst_gold_mirage",
        // Experimental film
        "lomochrome_turquoise", "lomochrome_purple", "cross_process_e6", "redscale_xr_50",
        "ultraviolet_moon_ir", "acid_cross_cyan", "thermal_neon_flame", "aurora_prism_refraction",
        "ember_wings", "indigo_peach_ink", "cobalt_stamp", "sun_cyanotype_art",
        "riso_vermilion_cyan",
        // Dream optics
        "fairy_stained_glass", "helios_dream_swirl", "golden_orton_grove", "mirage_silk",
        "mirage_dawn", "fable_attic", "fable_kite", "dreamcore_ghost_veil",
        "dreamcore_liminal_portal", "dreamcore_domestic_prism", "dreamcore_retro_radar", "afterglow_disc",
        "mirage_moth", "editorial_angelic_aura", "editorial_opal_sparkles", "frosted_amber_glass",
        "emerald_prism_edge", "chartreuse_fractal_echo", "copper_icm_dusk",
        // Digital and print
        "editorial_gloss_98", "y2k_cobalt_flash", "y2k_cyber_gloss", "y2k_chrome_star",
        "y2k_neon_editorial", "y2k_holo_cd_2001", "digicam_subpixel_matrix", "matrix_phosphor_99",
        "vhs_cassette_1994", "vhs_night_broadcast", "trinitron_night_telecine",
    )
    check(size == input.size && distinctBy { it.id }.size == size)
}

internal fun List<FilmPreset>.matchingPresets(text: String): List<FilmPreset> {
    if (text.isBlank()) return this
    fun key(value: String) = value.lowercase().replace('ё', 'е').filter(Char::isLetterOrDigit)
    val query = key(text)
    return filter { preset ->
        listOfNotNull(preset.name, preset.previousName, preset.stockCode, preset.subtitle, preset.filterSubtitle)
            .any { key(it).contains(query) }
    }
}
