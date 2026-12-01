package hu.mostoha.mobile.kmp.huki.util

import hu.mostoha.mobile.kmp.huki.model.domain.AiAssistant

/**
 * The prompt that asks an AI assistant to plan a hike and answer with a HuKi route link
 * (`tools/planning/AI_ROUTE_PROMPT.md`). Gemini rewrites the links it builds into Google searches, so it answers
 * with a code block and the fixed `huki.hu/route-planner/import` link instead of a direct one.
 */
object AiRoutePrompt {
    fun build(assistant: AiAssistant, request: String): String {
        val userRequest = "[User Request]\n${request.trim()}"
        val instructions = when (assistant) {
            AiAssistant.CHATGPT -> INSTRUCTIONS + DIRECT_LINK_ANSWER_FORMAT
            AiAssistant.GEMINI -> INSTRUCTIONS + IMPORT_LINK_ANSWER_FORMAT
        }.trimEnd()
        // The user's request goes where the composer scrolls to: ChatGPT shows the start, Gemini the end
        return when (assistant) {
            AiAssistant.CHATGPT -> "$userRequest\n\n$instructions"
            AiAssistant.GEMINI -> "$instructions\n\n$userRequest"
        }
    }

    /**
     * Assistants HuKi doesn't know get ChatGPT's format: the request first and a direct route link.
     */
    fun buildForOtherAssistant(request: String): String = build(AiAssistant.CHATGPT, request)

    /**
     * Starts the instructions, so the prompt itself, still on the clipboard, is never read as a route.
     */
    const val INSTRUCTIONS_TITLE = "[HuKi AI Instructions]"

    private val INSTRUCTIONS = """
        |$INSTRUCTIONS_TITLE
        |You plan a hike in Hungary for HuKi, a hiking app: you choose the stops, HuKi routes the trails between them.
        |Hand the stops over as one HuKi route link.
        |No area given: ask where. Other details left out (length, difficulty): choose fitting ones and say which.
        |
        |1. Stops (2–14, in walking order): a start the user can reach (car park, trailhead, station, bus stop), then
        |   real, named places the hiker walks through (peaks, rocks, viewpoints, lookout towers, springs, caves, huts,
        |   villages). Use the Hungarian names as on maps (e.g. "Három-kő"), HuKi matches them to its own places.
        |2. Coordinates for every stop, as lat,lon (e.g. 48.06025,20.47332). Names repeat across Hungary, so HuKi goes
        |   by the coordinates, snapping them to the nearest trail and to its own places nearby: a close estimate on the
        |   place itself works, the centre of the nearest village doesn't. Look them up where you can. Unsure about a
        |   stop: swap it, mark it as approximate, or suggest another route.
        |3. Circular hikes: add `loop=1`, and come back on a different trail: add at least one stop on the
        |   way back (a spring, hut, rock or village on the return trail). Without it HuKi walks the same
        |   trail back, because it takes the shortest way between stops.
        |4. Link format:
        |   https://huki.hu/route?v=1&name={route name}&s={name}@{lat},{lon}&s=...[&loop=1]
        |   Percent-encode the names (spaces as %20, "@" and "," may stay). Example:
        |   https://huki.hu/route?v=1&name=B%C3%BCkk%20%E2%80%93%20Tar-k%C5%91%20%C3%A9s%20H%C3%A1rom-k%C5%91&s=Tar-k%C5%91@48.05710,20.46120&s=H%C3%A1rom-k%C5%91@48.06025,20.47332
        |
    """.trimMargin()

    private val DIRECT_LINK_ANSWER_FORMAT = """
        |5. Answer in the user's language: a short route description (stops, distance, elevation gain, difficulty),
        |   then "Open in HuKi" and the route link on its own line as a plain clickable URL (the URL is the link text).
        |   Several options: a link each.
        |
    """.trimMargin()

    private val IMPORT_LINK_ANSWER_FORMAT = """
        |5. Answer in the user's language: a short route description (stops, distance, elevation gain, difficulty),
        |   then the route link in a code block (plain text), then these two steps with this exact URL
        |   (never change it, never add the route to it, never make it a search link):
        |   1. Copy the route link above.
        |   2. Switch back to HuKi, or open: https://huki.hu/route-planner/import
        |   Several options: a code block each, the two steps once. No route link: no steps.
        |
    """.trimMargin()
}
