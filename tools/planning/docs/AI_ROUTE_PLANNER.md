# HuKi – AI-Assisted Hiking Route Planning
## Technical Implementation Brief & Development Roadmap

### 1. Objective

Implement an AI-assisted hiking route planning integration for HuKi (Android + iOS, Kotlin Multiplatform).

The goal is to allow users to describe a hiking route in natural language and use an external AI assistant (initially ChatGPT, but eventually Gemini, Claude and others) to generate a structured list of stops that can be imported directly into the HuKi Route Planner.

**Core concept:**

1. User describes a hiking route.
2. AI understands the request and identifies suitable locations and stops.
3. AI generates a HuKi route link following HuKi's public link specification.
4. User opens the link (or shares the AI answer to HuKi), launching HuKi.
5. HuKi validates the data, resolves locations and calculates the actual hiking route.
6. The Route Planner opens with the stops, where the user reviews and fixes them.
7. HuKi saves the route and supports GPX export.

**Core principle:** HuKi provides the integration and routing infrastructure. The AI provider supplies natural-language understanding and route planning.

No proprietary AI algorithm or paid AI API is required for the initial implementation.

---

### 2. Decision: Manual prompt + link first, native AI integrations later

**Decided:** start with the manual prompt + link direction (Phase 1A → 1B). Native AI integrations (Phase 3) are postponed.

Why:
- Every Phase 3 integration needs the same core as Phase 1B: an import model, name → coordinate resolving and a Route Planner entry. 1B is a prerequisite either way; the only open choice is the transport, and a link works with every assistant today.
- **AppFunctions** (Android): experimental, recent Android versions only, callable by Gemini / system agents only. The ChatGPT app cannot call it, no iOS counterpart.
- **App Intents** (iOS): reaches Siri / Shortcuts / Apple Intelligence, which (to be verified) does not support Hungarian — HuKi's primary audience.
- **MCP / ChatGPT app**: requires a backend, app review and users connecting the app — heavy investment before demand is proven.
- Phase 3 integrations become thin adapters on top of the Phase 1B import use case.

---

### 3. Important Architectural Principles

- AI is responsible for understanding the user's request and identifying suitable hiking locations.
- HuKi is responsible for validating stop data, geocoding, routing and GPX generation.
- AI must not generate the final GPX geometry.
- The route import format must be independent of any particular AI provider.
- The same link format should work with ChatGPT, Gemini, Claude and other compatible assistants.
- The integration should not require users to install a dedicated HuKi ChatGPT plugin for the initial workflow.
- HTTPS links are the primary transport, shared text is the fallback.
- The shared KMP layer owns route import, parsing and validation logic.
- The Route Planner is the confirmation step: imported stops land in the planner, where the user can move, remove or replace them. No separate import preview screen.

---

### 4. Existing HuKi Infrastructure to Reuse

- **Android App Links**: already verified for `https://huki.hu/place` (`assetlinks.json` on huki.hu, intent filter in `AndroidManifest.xml`). Add a `/route` path prefix.
- **Incoming links**: `IncomingLinkActivity` → `MainActivity` → `IncomingLinkStore` → `MainViewModel`. `LocationLinkParser` already recognizes the `huki.hu` hosts.
- **Shared text** (Android): `IncomingLink.Text` is already wired for `text/plain` shares → free fallback for sharing an AI answer to HuKi, no clipboard needed.
- **Bundled destinations**: `Destinations.kt` already contains many targets (e.g. Három-kő, Tar-kő). A same-named destination near the AI coordinates replaces them.
- **Route Planner**: GraphHopper + HuKi-Routing fallback, round-trip support, GPX export.

**Gap — iOS Universal Links are not set up**: no Associated Domains entitlement, only `onOpenURL`. Needs the `applinks:huki.hu` entitlement + `apple-app-site-association` hosted on huki.hu.

---

### 5. Route Link Specification (proposed v1)

**No Base64 / encoded JSON in the URL.** LLMs cannot reliably produce Base64 by hand (they silently corrupt bytes), and an encoded payload cannot be read or debugged. Use human-readable query parameters instead.

Format:

```
https://huki.hu/route?v=1&name={route name}&s={stop}&s={stop}&...&loop=1
```

- `v`: link format version (required).
- `name`: route name (optional).
- `s`: one stop, repeated, in route order (2+ required). Form: `{place name}@{lat},{lon}`.
  - **Coordinates are required** (the prompt demands exact lat/lon per stop): place names repeat across Hungary and name geocoding is unreliable. The name is the stop's label.
  - The parser still tolerates `{name}` and `{lat},{lon}` stops, since assistants slip.
- `loop=1`: circular route back to the first stop (optional) — avoids repeating the start as the last stop.

Example:

```
https://huki.hu/route?v=1&name=Bükk – Tar-kő és Három-kő&s=Tar-kő@48.05710,20.46120&s=Három-kő@48.06025,20.47332&s=Muflon-kő@48.05750,20.48208
```

Parser requirements:
- Tolerant: accept both percent-encoded and raw Unicode (accents like "ő", spaces, en dashes), since AI output is inconsistent.
- Validate the version, stop count limits, coordinate ranges and that coordinates are near Hungary / the other stops.
- Never trust AI coordinates blindly: a coordinate far from the name's resolved location is replaced or flagged.
- Preserve stop ordering.

Resolving order per stop:
1. A same-named bundled `Destinations` entry within 3 km of the AI coordinates (offline, exact data, corrects slightly-off AI coordinates).
2. The AI coordinates, if valid and plausible.
3. Stops without coordinates: a same-named bundled destination, else empty in the Route Planner for the user to pick. No name geocoding.

**Fallback transport — shared text**: the AI also outputs the link in its answer; the user can share the whole answer to HuKi as text, and HuKi extracts the first `huki.hu/route` link from it.

**Postponed for v1**: distinguishing mandatory stops from optional POIs, hosted payloads (`/route/{id}`, needs a backend), signed tokens.

---

### 6. AI Prompt Integration

The initial integration uses manually supplied instructions rather than an AI API or native AI integration.

The prompt consists of two separate sections:

**[HuKi AI Instructions]**
- HuKi integration description.
- Route link specification v1, with an example.
- Stop identification requirements (real, named, reachable places; start at a parking / trailhead / station).
- Coordinate instructions (only when known reliably, otherwise name only).
- Output format requirements: the link as a single line, ready to tap.

**[User Request]**
- The actual natural-language hiking request.

Example:

"Plan a 12–15 km circular hiking route around Répáshuta. I want to visit natural rocky viewpoints, especially Három-kő and Tar-kő."

Initially, the combined prompt is manually pasted into AI assistants.

Once validated, HuKi offers a **"Copy HuKi prompt"** action (instructions copied to the clipboard, the user pastes them into their assistant with their request).

Prompt prefilling via `https://chatgpt.com/?q={URL_ENCODED_PROMPT}` is an observed, undocumented mechanism — fragile on mobile, not a priority. Only consider it after the PoC proves usage.

Embed the link specification directly in the prompt rather than relying on the AI retrieving a remote specification.

---

### 7. Deep Link Integration

Use HTTPS URLs rather than custom URL schemes as the primary mechanism.

**Android (Phase 1A):**
- Extend the existing verified App Link intent filter with `/route`.
- Arrives as `IncomingLink.Text`, `MainViewModel` tries `RouteLinkParser` before `LocationLinkParser` → Route Planner.

**iOS (Phase 1B):**
- Add the Associated Domains entitlement (`applinks:huki.hu`).
- Host `apple-app-site-association` on huki.hu (covering `/place` and `/route`).
- Handle incoming URLs through `onOpenURL` / `onContinueUserActivity`.

Important:
- ChatGPT's in-app browser may affect link handling — test link taps from ChatGPT, Gemini and Claude on both platforms.
- Provide a webpage fallback on `huki.hu/route` with an explicit "Open in HuKi" action and store links.
- Test installed and non-installed scenarios.

---

### 8. KMP Architecture

Shared KMP components (commonMain):
- `RouteLink` domain model (version, name, ordered stops, loop flag).
- `RouteLinkParser` (tolerant URL parsing + extraction from shared text).
- `RouteLinkValidator`.
- `RouteLinkMapper` (Destinations snap → AI coordinates).
- Route Planner entry: open the planner with pre-filled stops.
- Existing GPX generation / export.

Platform-specific components:

**Android:**
- App Link intent filter, `IncomingLink` mapping.
- Phase 3: optional AppFunctions adapter.

**iOS:**
- Universal Links.
- Phase 3: optional App Intents adapter.

Avoid duplicating business logic between Android and iOS.

---

### 9. Development Roadmap

## Phase 1A – AI Integration Proof of Concept (Android)

**Status: done (2026-11-23).** Exit criteria met: ChatGPT 10/10 links valid and opening the planner (in-app tap + App Link), Gemini via copy + import, Claude direct links. Results: [AI_ROUTE_PROMPT.md](AI_ROUTE_PROMPT.md).

**Goal:** Validate the AI-to-HuKi communication format end to end on Android: an AI-generated link, tapped in the assistant's app, opens the HuKi Route Planner with the stops.

Android only: its `huki.hu` App Link is already verified. iOS needs Universal Links first (Phase 1B).

1. Finalize the route link specification v1.
2. Write the complete HuKi AI Instructions prompt.
3. Write representative hiking requests (HU + EN).
4. Android `/route` deep link (minimal, no new UI):
   - Add `/route` to the verified `huki.hu` App Link intent filter. App Link verification is per host, so the existing `assetlinks.json` already covers it.
   - Shared `RouteLinkParser` (commonMain, unit tested) reads `IncomingLink.Text` → `MainViewModel` opens the Route Planner with the stops (`RouteLinkMapper`). Reusing `Text` makes shared AI answers work too.
   - Link-rewriting assistants: Gemini wraps the links it builds into `google.com/search?q=<link>`, so the prompt puts the route link in a plain code block instead (copy + import below). A Google-link unwrap and a **HuKi** item for selected text (`ACTION_PROCESS_TEXT`) were tried and removed: with copy + import the route link is never wrapped.
   - Why Gemini wraps: it rewrites links it **built itself** into a Google search (hallucination guard); links found in the prompt or in search results stay direct (tested in the Gemini Android app). The fixed import link with the route appended (`…/import#s=…`) is wrapped too (Gemini iOS, 2026-11-27). Every route link is built by the assistant, so no prompt wording or `huki.hu/route` page fixes it. The clean Gemini path is native (AppFunctions, Phase 3).
   - **Copy + fixed link** (works with every assistant, Gemini included): the AI puts the route link in a code block and repeats the fixed `https://huki.hu/route-planner/import` from the prompt verbatim, which Gemini keeps unwrapped. Copy → tap → HuKi reads the clipboard once its window has focus (Android only hands it to the focused app) and opens the planner; no route on the clipboard → alert explaining to copy it first. `IncomingLink.RoutePlannerImport.Pending` keeps a cold start from restoring the session / flying to my location before the clipboard arrives.
   - Alternative on Android 13+: after Copy, the system clipboard preview's **Share** button → HuKi. It sends the copied route link as shared text, already handled (found by Roland, no extra code).
   - Web: `huki.hu/route-planner/import` page for browsers without HuKi (read the clipboard, show the stops, offer the app) → Phase 1B. Gemini iOS opens links in its in-app browser, which skips Universal Links, so the import link lands on this page (now a 403) even with HuKi installed.
   - **Switch back to HuKi** (all assistants): after an AI handoff, coming back reads the clipboard once it changed (1 hour window), so copy + switch back opens the planner without the import link. iOS checks silently for a link first, so the system "Allow Paste" prompt only shows for a probable link.
   - Minimal resolving: AI coordinates when valid, else a bundled `Destinations` name match; other stops stay empty for the user to pick.
5. Manually paste the prompts into ChatGPT, Gemini and Claude.
6. Tap the generated links in each assistant's Android app (in-app browser behaviour, App Link handling).
7. Evaluate whether each assistant reliably generates valid HuKi route links.
8. Check stop resolving: how many stop names match bundled Destinations, how accurate the AI coordinates are.

Test cases:
- Link format compliance (version, stops, encoding of accented names).
- Stop identification (real, reachable places).
- Coordinate accuracy vs. resolved names.
- Stop ordering.
- Circular route handling (`loop=1`).
- Ambiguous names (e.g. multiple "Kő-hegy").

**Exit criteria:** At least one AI provider reliably generates valid HuKi route links, and tapping them on Android opens the Route Planner with stops resolved to the intended places.

No new UI, AI Route Planner screen, paid AI API or backend required.

## Phase 1B – HuKi Integration

**Goal:** Implement production-ready route importing using the validated format, on both platforms.

1. Harden the shared parser, add the validator (coordinates near Hungary / the other stops, swapped lat/lon, limits) (+ unit tests).
2. Set up iOS Universal Links (entitlement + `apple-app-site-association` covering `/place` and `/route`) and the iOS Route Planner entry.
3. Shared-text fallback: extract the route link from shared AI answers.
4. Error handling: invalid / unsupported links, unresolved stops.
5. Webpage fallback on `huki.hu/route`.
6. Process death / state restoration of an imported plan.
7. Analytics (import success / failure, resolve rate — no stop names, PII rule) and Crashlytics non-fatals for parse failures.
8. Maestro E2E for the route link (like `maestro_location_link.yaml`).
9. Test the complete AI → HuKi → GPX workflow on both platforms.

**Exit criteria:** A user can import, review, calculate and save an AI-generated hiking route on both platforms.

## Phase 2 – In-App Entry Point

**Goal:** Make the AI-assisted workflow discoverable from HuKi.

1. "Plan with AI" entry (e.g. Menu / Route Planner) explaining the flow.
2. AI Route Planner screen: the user types the request, then picks the assistant with its launch button. The buttons are the chooser (no separate segmented control): picking and sending is one tap.

```
┌──────────────────────────────────────┐
│  AI Route Planner                     │
│  ┌────────────────────────────────┐   │
│  │ 10 km loop near Budapest,      │   │
│  │ by car, a bit challenging…     │   │
│  └────────────────────────────────┘   │
│  Plan with                            │
│  [ ChatGPT ]        [ Gemini ]        │
│  Copy prompt for another AI           │
└──────────────────────────────────────┘
```

3. Per-assistant prompt variant + launch (shared `AiAssistant` model, prompt = HuKi AI Instructions + the request):

   | Assistant | Answer format                               | Launch                                                                   |
   |-----------|---------------------------------------------|--------------------------------------------------------------------------|
   | ChatGPT   | direct `huki.hu/route` link (1 tap)         | `ACTION_SEND` text to `com.openai.chatgpt` ✅; no app: `chatgpt.com/?q=` |
   | Gemini    | code block + `huki.hu/route-planner/import` | `ACTION_SEND` text to `com.google.android.apps.bard` ✅                  |
   | Other     | code block + `huki.hu/route-planner/import` | copy prompt                                                              |

   - **Buttons: ChatGPT and Gemini only.** Decision: on Hungarian phones these two cover most users (ChatGPT is the top AI app, Gemini is built into Android). Claude, Copilot, Meta AI, Perplexity, Grok etc. go through "Copy prompt for another AI" (copy + import works with any assistant); add a button later only if analytics or users ask for one.
   - Gemini rewrites the links it builds into Google searches, so it gets the copy + import variant (Phase 1A findings).
   - "Copy prompt for another AI" is always there. Which assistant buttons show depends on the platform (installed-app detection):

     | | Android | iOS |
     |---|---|---|
     | Detection | reliable: `<queries>` for the two packages, then `queryIntentActivities` for the exact package-targeted `ACTION_SEND` `text/plain` (installed **and** takes the prompt) | none: `canOpenURL` works only for custom schemes declared in `LSApplicationQueriesSchemes` (unknown whether ChatGPT / Gemini register any), and is always true for `https` |
     | Buttons | only installed assistants | always ChatGPT + Gemini |
     | On tap | `ACTION_SEND` to the package | `UIApplication.open(url, options: [.universalLinksOnly: true])`; `false` = no app took it → ChatGPT: open `chatgpt.com/?q=` in the browser, Gemini: copy the prompt |
     | To verify | Gemini inside the Google app on some devices (the intent check covers it if it accepts the share) | whether the ChatGPT / Gemini apps claim their links and prefill the prompt (iPhone session, the simulator has no App Store) |
   - Remember the last used assistant, show it first.
   - Analytics: one event per assistant, e.g. `ai_route_planner_opened_gemini`.
   - **Verified on Android (2026-11-23, Pixel 10 emulator):** both apps take the full prompt (~3,000 chars) from a package-targeted `ACTION_SEND` `text/plain` and put it in the composer, not sent: the user reviews it and taps Send. `https://chatgpt.com/?q=` also opens the ChatGPT app prefilled (a ~4,000-char URL arrived complete), the fallback when the app is not installed. Prefer `ACTION_SEND` (official Android mechanism, no URL length limit).
   - iOS: no `ACTION_SEND`; launch via links with the `.universalLinksOnly` fallback above.
   - Stopgap without UI: one prompt that asks the AI to pick the format itself ("if your chat rewrites links, use the copy steps"). Relies on the AI knowing its own app, so fragile.

4. **Idea chips ("Segítség kell? Ötletek a leíráshoz").** The AI helps most where it knows what HuKi's data doesn't (opening hours, timetables, seasons, what suits a stroller) and turns it into stops. Each chip adds a ready-made line to the prompt (e.g. "Include a restaurant or a hut with food near the middle of the hike"), so it works with every assistant and needs no routing change.

   **Stops only, works with the v1 link:**

   | Idea                          | What the AI adds                                                                                                                        | HuKi tie-in                         |
   |-------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------|-------------------------------------|
   | Food on the way               | Restaurant, hut with kitchen, pastry shop or wine cellar at the right point (lunch mid-way, treat at the end); warns about closing days | –                                   |
   | Kéktúra stamps                | A hike that collects stamps the user doesn't have yet                                                                                   | OKT feature                         |
   | Narrow-gauge railway / boat   | Up by forest railway, hike back; boat across the Danube, then a lookout                                                                 | Bundled scenic railway GPX          |
   | Public transport by timetable | Start and end at stations, warns about the last bus / train                                                                             | –                                   |
   | Seasons                       | Snowdrops, wild garlic, autumn colours, deer rut, waterfalls after rain; shady valleys and springs on hot days                          | –                                   |
   | Sunset / sunrise              | West-facing viewpoint at sunset, safe easy descent at dusk                                                                              | –                                   |
   | Theme collections             | Castle ruins, caves, every lookout tower of a range, educational trails                                                                 | Destinations, educational trail GPX |
   | End at a bath                 | Thermal bath, lake beach, Balaton                                                                                                       | –                                   |
   | Wine regions                  | Tokaj, Badacsony, Villány: cellars as stops, back to the station                                                                        | –                                   |

   **Needs a routing profile, not just stops** (a new GraphHopper custom model and a link parameter, e.g. `p=stroller`):

   | Idea | Routing need |
   |------|--------------|
   | Stroller / baby friendly | Paved or gravel roads, no steps, no steep paths; playground or a restaurant with a changing table as stops |
   | Older hikers / easy outings | Gentle slopes, benches, short bail-outs to a bus stop |
   | Dogs | Water on the way, avoid protected areas that ban dogs, dog-friendly huts |

   **Beyond picking stops:**
   - Text to route: paste a blog post, a magazine route description or a photo of a trailhead map, get a HuKi link.
   - A vague memory: "the hike with the iron ladders and the gorge near Dobogókő" → Rám-szakadék.
   - Stop notes: one sentence per stop ("best view of the Danube Bend"), needs a link parameter (e.g. `&d=` per stop) shown in the planner.
   - Training goals: "1,000 m of climbing under 15 km", a long training hike before the Kinizsi 100.

   **First picks:** food on the way, timetables, Kéktúra stamps, railways and boats (stops only, things a generic route planner can't do). Stroller is the strongest family idea but needs the routing profile, so it comes after.

5. **Store review and compliance** (before the store release, iOS especially). Handing the prompt to another app is a normal platform pattern, not a rejection reason; the risks are at the edges:

   | Area | Risk | To do |
   |------|------|-------|
   | Brand assets | OpenAI's brand guidelines: logo only where it relates to OpenAI services, no altered logos, no implied endorsement. Apple flags third-party logos under 5.2 (intellectual property). We tint the ChatGPT mark and use a re-rendered Gemini PNG | Use the official mark files unchanged, or names only. Check Google's Gemini brand rules. Logo permission: partnercomms@openai.com |
   | Store listing | Misleading metadata if HuKi looks like it has AI built in | "Works with ChatGPT or Gemini", not "AI-powered"; no third-party logos in screenshots unless they show the real flow |
   | Apple 5.1.2(i) (Nov 2025) | Disclose and get permission before personal data goes to third-party AI; a privacy policy paragraph alone has been rejected | One line near the buttons ("A leírásod a kiválasztott AI-hoz kerül"), Privacy Policy paragraph. Never send location or other personal data in the prompt. Read the official guideline text first |
   | Google Play | AI-generated content policy targets apps generating content themselves, likely not us | Re-check the current policy text before release |

   **Brand assets in the app:**
   - ChatGPT: OpenAI's official Blossom, `OAI_OpenAI-Blossom_Black.svg` / `_White.svg` from `https://cdn.openai.com/brand/openai-logos.zip` (linked from openai.com/brand, downloaded 2026-11-27), unaltered as `ic_logo_chatgpt_black.svg` / `_white.svg`, picked by theme, never tinted.
   - Gemini: no public official file. Google's Gemini brand assets sit behind a Partner Marketing Hub account (partnermarketinghub.withgoogle.com). The current `ic_logo_gemini@3x.png` is self-rendered, replace it with an official file or show the name only.

## Phase 3 – Native AI Integrations (postponed)

Thin adapters on top of the Phase 1B import use case. Re-evaluate availability before starting.

**Android AppFunctions:**
- Native Android interface for exposing app functionality to authorized AI agents.
- Gemini / system agents only; not accessible to the ChatGPT Android app.
- Experimental / limited availability, device requirements.

Documentation:
https://developer.android.com/ai/appfunctions

**iOS App Intents:**
- Exposes HuKi actions to Siri, Shortcuts, Spotlight and Apple Intelligence.
- Native Swift AppIntents calling shared KMP use cases.
- Availability depends on device, OS, language (Hungarian support to be verified) and region.

Documentation:
https://developer.apple.com/documentation/appintents

**MCP / ChatGPT Apps:**
- A remote MCP server exposing e.g. `search_hiking_locations`, `create_hiking_route`, `get_route_preview`.
- Requires a backend, app review and users connecting the app; mobile client support to be verified.

Documentation:
https://developers.openai.com/apps-sdk/

---

### 10. Constraints and Non-Goals

For the initial implementation:
- No paid AI API.
- No custom AI model or NLP algorithm.
- No MCP server.
- No backend (self-contained links only).
- No Base64 / encoded payloads in links.
- No dependency on Gemini or any single assistant.
- No AI-generated GPX geometry.
- No automatic saving of unverified routes.

HuKi remains responsible for geocoding, routing, validation and GPX generation.

---

### 11. Success Criteria

A user can:

1. Describe a hiking route in natural language.
2. Provide the request to an AI assistant along with HuKi's instructions.
3. Receive a valid HuKi route link.
4. Open the link (or share the answer) in HuKi.
5. Review the stops in the Route Planner.
6. Obtain a properly calculated hiking route and GPX.

The same link format works with ChatGPT, Gemini, Claude and other compatible assistants.

---

### 12. Immediate Next Task

Phase 1A (Android) is done. Next: Phase 1B.

1. iOS Universal Links: `applinks:huki.hu` entitlement + `apple-app-site-association` on huki.hu (`/place`, `/route`, `/route-planner/import`).
2. iOS route link + clipboard import (`onOpenURL`, `UIPasteboard`) on the shared parser.
3. Validation: stops near Hungary / each other, swapped lat/lon.
4. Web page at `huki.hu/route-planner/import` for browsers without HuKi.
5. Analytics, Crashlytics, Maestro E2E, state restoration of an imported plan.
