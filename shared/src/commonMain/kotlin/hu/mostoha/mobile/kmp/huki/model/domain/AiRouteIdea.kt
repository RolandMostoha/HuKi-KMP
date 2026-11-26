package hu.mostoha.mobile.kmp.huki.model.domain

import dev.icerock.moko.resources.StringResource
import hu.mostoha.mobile.huki.shared.SharedRes

enum class AiRouteIdeaGroup(
    val title: StringResource,
    val isMultiSelect: Boolean,
) {
    DIFFICULTY(SharedRes.strings.ai_route_planner_ideas_difficulty, isMultiSelect = false),
    ACCESS(SharedRes.strings.ai_route_planner_ideas_access, isMultiSelect = false),
    INCLUDE(SharedRes.strings.ai_route_planner_ideas_include, isMultiSelect = true),
    SPECIAL(SharedRes.strings.ai_route_planner_ideas_special, isMultiSelect = true),
}

enum class AiRouteIdea(
    val group: AiRouteIdeaGroup,
    val label: StringResource,
) {
    EASY(AiRouteIdeaGroup.DIFFICULTY, SharedRes.strings.ai_route_planner_idea_easy),
    MODERATE(AiRouteIdeaGroup.DIFFICULTY, SharedRes.strings.ai_route_planner_idea_moderate),
    CHALLENGING(AiRouteIdeaGroup.DIFFICULTY, SharedRes.strings.ai_route_planner_idea_challenging),
    STROLLER(AiRouteIdeaGroup.DIFFICULTY, SharedRes.strings.ai_route_planner_idea_stroller),
    ON_FOOT(AiRouteIdeaGroup.ACCESS, SharedRes.strings.ai_route_planner_idea_on_foot),
    BY_CAR(AiRouteIdeaGroup.ACCESS, SharedRes.strings.ai_route_planner_idea_by_car),
    PUBLIC_TRANSPORT(AiRouteIdeaGroup.ACCESS, SharedRes.strings.ai_route_planner_idea_public_transport),
    VIEWPOINT(AiRouteIdeaGroup.INCLUDE, SharedRes.strings.ai_route_planner_idea_viewpoint),
    SPRING(AiRouteIdeaGroup.INCLUDE, SharedRes.strings.ai_route_planner_idea_spring),
    CAVE(AiRouteIdeaGroup.INCLUDE, SharedRes.strings.ai_route_planner_idea_cave),
    RESTAURANT(AiRouteIdeaGroup.INCLUDE, SharedRes.strings.ai_route_planner_idea_restaurant),
    REST_AREA(AiRouteIdeaGroup.INCLUDE, SharedRes.strings.ai_route_planner_idea_rest_area),
    SCENIC_RAILWAY(AiRouteIdeaGroup.INCLUDE, SharedRes.strings.ai_route_planner_idea_scenic_railway),
    CASTLE(AiRouteIdeaGroup.INCLUDE, SharedRes.strings.ai_route_planner_idea_castle),
    WATERFALL(AiRouteIdeaGroup.INCLUDE, SharedRes.strings.ai_route_planner_idea_waterfall),
    SUNSET(AiRouteIdeaGroup.SPECIAL, SharedRes.strings.ai_route_planner_idea_sunset),
    SUNRISE(AiRouteIdeaGroup.SPECIAL, SharedRes.strings.ai_route_planner_idea_sunrise),
    SNOWY_HIKE(AiRouteIdeaGroup.SPECIAL, SharedRes.strings.ai_route_planner_idea_snowy_hike),
    WINE_REGION(AiRouteIdeaGroup.SPECIAL, SharedRes.strings.ai_route_planner_idea_wine_region),
    STARGAZING(AiRouteIdeaGroup.SPECIAL, SharedRes.strings.ai_route_planner_idea_stargazing),
    WILDLIFE(AiRouteIdeaGroup.SPECIAL, SharedRes.strings.ai_route_planner_idea_wildlife),
}

/**
 * Selects or deselects [idea]; a single-select group keeps at most one idea, so picking another replaces it.
 */
fun Set<AiRouteIdea>.toggle(idea: AiRouteIdea): Set<AiRouteIdea> =
    when {
        idea in this -> this - idea
        idea.group.isMultiSelect -> this + idea
        else -> filterNot { it.group == idea.group }.toSet() + idea
    }

/**
 * The selected ideas per group, in display order, without the groups that have none.
 */
fun Set<AiRouteIdea>.byGroup(): Map<AiRouteIdeaGroup, List<AiRouteIdea>> =
    AiRouteIdea.entries.filter { it in this }.groupBy { it.group }
