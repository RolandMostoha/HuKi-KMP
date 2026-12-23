package hu.mostoha.mobile.kmp.huki.model.domain

import dev.icerock.moko.resources.ImageResource
import dev.icerock.moko.resources.StringResource
import hu.mostoha.mobile.huki.shared.SharedRes

enum class TrailSymbolSection {
    ROUTE,
    COLORS,
    TARGET,
    MORE,
}

enum class TrailSymbol(
    val section: TrailSymbolSection,
    val title: StringResource,
    val descriptionRes: StringResource,
    val iconRes: ImageResource,
) {
    BLUE_STRIPE(
        section = TrailSymbolSection.ROUTE,
        title = SharedRes.strings.trail_symbols_blue_title,
        descriptionRes = SharedRes.strings.trail_symbols_blue_description,
        iconRes = SharedRes.images.symbol_k,
    ),
    RED_STRIPE(
        section = TrailSymbolSection.ROUTE,
        title = SharedRes.strings.trail_symbols_red_title,
        descriptionRes = SharedRes.strings.trail_symbols_red_description,
        iconRes = SharedRes.images.symbol_p,
    ),
    YELLOW_STRIPE(
        section = TrailSymbolSection.ROUTE,
        title = SharedRes.strings.trail_symbols_yellow_title,
        descriptionRes = SharedRes.strings.trail_symbols_yellow_description,
        iconRes = SharedRes.images.symbol_s,
    ),
    GREEN_STRIPE(
        section = TrailSymbolSection.ROUTE,
        title = SharedRes.strings.trail_symbols_green_title,
        descriptionRes = SharedRes.strings.trail_symbols_green_description,
        iconRes = SharedRes.images.symbol_z,
    ),
    STRIPE_COLORS(
        section = TrailSymbolSection.COLORS,
        title = SharedRes.strings.trail_symbols_stripe_colors_title,
        descriptionRes = SharedRes.strings.trail_symbols_stripe_colors_description,
        iconRes = SharedRes.images.symbol_stripe_colors,
    ),
    CROSS(
        section = TrailSymbolSection.ROUTE,
        title = SharedRes.strings.trail_symbols_cross_title,
        descriptionRes = SharedRes.strings.trail_symbols_cross_description,
        iconRes = SharedRes.images.symbol_kp,
    ),
    ROUND_TOUR(
        section = TrailSymbolSection.ROUTE,
        title = SharedRes.strings.trail_symbols_round_tour_title,
        descriptionRes = SharedRes.strings.trail_symbols_round_tour_description,
        iconRes = SharedRes.images.symbol_zc,
    ),
    EDUCATIONAL_TRAIL(
        section = TrailSymbolSection.ROUTE,
        title = SharedRes.strings.trail_symbols_educational_trail_title,
        descriptionRes = SharedRes.strings.trail_symbols_educational_trail_description,
        iconRes = SharedRes.images.symbol_st,
    ),
    TRIANGLE(
        section = TrailSymbolSection.TARGET,
        title = SharedRes.strings.trail_symbols_triangle_title,
        descriptionRes = SharedRes.strings.trail_symbols_triangle_description,
        iconRes = SharedRes.images.symbol_z3,
    ),
    SQUARE(
        section = TrailSymbolSection.TARGET,
        title = SharedRes.strings.trail_symbols_square_title,
        descriptionRes = SharedRes.strings.trail_symbols_square_description,
        iconRes = SharedRes.images.symbol_k4,
    ),
    CIRCLE(
        section = TrailSymbolSection.TARGET,
        title = SharedRes.strings.trail_symbols_circle_title,
        descriptionRes = SharedRes.strings.trail_symbols_circle_description,
        iconRes = SharedRes.images.symbol_pq,
    ),
    CAVE(
        section = TrailSymbolSection.TARGET,
        title = SharedRes.strings.trail_symbols_cave_title,
        descriptionRes = SharedRes.strings.trail_symbols_cave_description,
        iconRes = SharedRes.images.symbol_sb,
    ),
    RUIN(
        section = TrailSymbolSection.TARGET,
        title = SharedRes.strings.trail_symbols_ruin_title,
        descriptionRes = SharedRes.strings.trail_symbols_ruin_description,
        iconRes = SharedRes.images.symbol_zl,
    ),
    CHAPEL(
        section = TrailSymbolSection.TARGET,
        title = SharedRes.strings.trail_symbols_chapel_title,
        descriptionRes = SharedRes.strings.trail_symbols_chapel_description,
        iconRes = SharedRes.images.symbol_stmp,
    ),
    MONUMENT(
        section = TrailSymbolSection.TARGET,
        title = SharedRes.strings.trail_symbols_monument_title,
        descriptionRes = SharedRes.strings.trail_symbols_monument_description,
        iconRes = SharedRes.images.symbol_peml,
    ),
    STAMP(
        section = TrailSymbolSection.TARGET,
        title = SharedRes.strings.trail_symbols_stamp_title,
        descriptionRes = SharedRes.strings.trail_symbols_stamp_description,
        iconRes = SharedRes.images.symbol_kpec,
    ),
    ST_JAMES(
        section = TrailSymbolSection.MORE,
        title = SharedRes.strings.trail_symbols_st_james_title,
        descriptionRes = SharedRes.strings.trail_symbols_st_james_description,
        iconRes = SharedRes.images.symbol_stj,
    ),
    MARY_WAY(
        section = TrailSymbolSection.MORE,
        title = SharedRes.strings.trail_symbols_mary_way_title,
        descriptionRes = SharedRes.strings.trail_symbols_mary_way_description,
        iconRes = SharedRes.images.symbol_lm,
    ),
    ST_ELIZABETH(
        section = TrailSymbolSection.MORE,
        title = SharedRes.strings.trail_symbols_st_elizabeth_title,
        descriptionRes = SharedRes.strings.trail_symbols_st_elizabeth_description,
        iconRes = SharedRes.images.symbol_ste,
    ),
    HUNGARIAN_PILGRIM(
        section = TrailSymbolSection.MORE,
        title = SharedRes.strings.trail_symbols_hungarian_pilgrim_title,
        descriptionRes = SharedRes.strings.trail_symbols_hungarian_pilgrim_description,
        iconRes = SharedRes.images.symbol_smz,
    ),
    PEARLS(
        section = TrailSymbolSection.MORE,
        title = SharedRes.strings.trail_symbols_pearls_title,
        descriptionRes = SharedRes.strings.trail_symbols_pearls_description,
        iconRes = SharedRes.images.symbol_sgy,
    ),
    REFORMATION(
        section = TrailSymbolSection.MORE,
        title = SharedRes.strings.trail_symbols_reformation_title,
        descriptionRes = SharedRes.strings.trail_symbols_reformation_description,
        iconRes = SharedRes.images.symbol_refut,
    ),
    PAULINE(
        section = TrailSymbolSection.MORE,
        title = SharedRes.strings.trail_symbols_pauline_title,
        descriptionRes = SharedRes.strings.trail_symbols_pauline_description,
        iconRes = SharedRes.images.symbol_fput,
    ),
    MINERS(
        section = TrailSymbolSection.MORE,
        title = SharedRes.strings.trail_symbols_miners_title,
        descriptionRes = SharedRes.strings.trail_symbols_miners_description,
        iconRes = SharedRes.images.symbol_but,
    ),
    GREENWAY(
        section = TrailSymbolSection.MORE,
        title = SharedRes.strings.trail_symbols_greenway_title,
        descriptionRes = SharedRes.strings.trail_symbols_greenway_description,
        iconRes = SharedRes.images.symbol_zut,
    ),
    HORIZONT(
        section = TrailSymbolSection.MORE,
        title = SharedRes.strings.trail_symbols_horizont_title,
        descriptionRes = SharedRes.strings.trail_symbols_horizont_description,
        iconRes = SharedRes.images.symbol_shor,
    ),
    ALPANNONIA(
        section = TrailSymbolSection.MORE,
        title = SharedRes.strings.trail_symbols_alpannonia_title,
        descriptionRes = SharedRes.strings.trail_symbols_alpannonia_description,
        iconRes = SharedRes.images.symbol_salp,
    ),
    HEART(
        section = TrailSymbolSection.MORE,
        title = SharedRes.strings.trail_symbols_heart_title,
        descriptionRes = SharedRes.strings.trail_symbols_heart_description,
        iconRes = SharedRes.images.symbol_psziv,
    ),
    IVV(
        section = TrailSymbolSection.MORE,
        title = SharedRes.strings.trail_symbols_ivv_title,
        descriptionRes = SharedRes.strings.trail_symbols_ivv_description,
        iconRes = SharedRes.images.symbol_kivv,
    ),
    BICYCLE(
        section = TrailSymbolSection.MORE,
        title = SharedRes.strings.trail_symbols_bicycle_title,
        descriptionRes = SharedRes.strings.trail_symbols_bicycle_description,
        iconRes = SharedRes.images.symbol_kmtb,
    ),
    RUNNING(
        section = TrailSymbolSection.MORE,
        title = SharedRes.strings.trail_symbols_running_title,
        descriptionRes = SharedRes.strings.trail_symbols_running_description,
        iconRes = SharedRes.images.symbol_kfut,
    ),
    HORSE(
        section = TrailSymbolSection.MORE,
        title = SharedRes.strings.trail_symbols_horse_title,
        descriptionRes = SharedRes.strings.trail_symbols_horse_description,
        iconRes = SharedRes.images.symbol_klo,
    ),
    SKI(
        section = TrailSymbolSection.MORE,
        title = SharedRes.strings.trail_symbols_ski_title,
        descriptionRes = SharedRes.strings.trail_symbols_ski_description,
        iconRes = SharedRes.images.symbol_kx,
    ),
    TURKS(
        section = TrailSymbolSection.MORE,
        title = SharedRes.strings.trail_symbols_turks_title,
        descriptionRes = SharedRes.strings.trail_symbols_turks_description,
        iconRes = SharedRes.images.symbol_tny,
    ),
    MATRA_RIDGES(
        section = TrailSymbolSection.MORE,
        title = SharedRes.strings.trail_symbols_matra_ridges_title,
        descriptionRes = SharedRes.strings.trail_symbols_matra_ridges_description,
        iconRes = SharedRes.images.symbol_mberc,
    ),
    ST_MARTIN(
        section = TrailSymbolSection.MORE,
        title = SharedRes.strings.trail_symbols_st_martin_title,
        descriptionRes = SharedRes.strings.trail_symbols_st_martin_description,
        iconRes = SharedRes.images.symbol_stm,
    ),
    PECS_FOREST(
        section = TrailSymbolSection.MORE,
        title = SharedRes.strings.trail_symbols_pecs_forest_title,
        descriptionRes = SharedRes.strings.trail_symbols_pecs_forest_description,
        iconRes = SharedRes.images.symbol_pek,
    ),
    NORDIC_WALKING(
        section = TrailSymbolSection.MORE,
        title = SharedRes.strings.trail_symbols_nordic_walking_title,
        descriptionRes = SharedRes.strings.trail_symbols_nordic_walking_description,
        iconRes = SharedRes.images.symbol_nw,
    ),
    ZEMPLEN_FRUIT(
        section = TrailSymbolSection.MORE,
        title = SharedRes.strings.trail_symbols_zemplen_fruit_title,
        descriptionRes = SharedRes.strings.trail_symbols_zemplen_fruit_description,
        iconRes = SharedRes.images.symbol_zszolo,
    ),
    WINE(
        section = TrailSymbolSection.MORE,
        title = SharedRes.strings.trail_symbols_wine_title,
        descriptionRes = SharedRes.strings.trail_symbols_wine_description,
        iconRes = SharedRes.images.symbol_pbor,
    ),
}
