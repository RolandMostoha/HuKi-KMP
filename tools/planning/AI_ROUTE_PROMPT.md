# HuKi AI Route Prompt – Phase 1A

Paste the **HuKi AI Instructions** block, then a **User Request** below it, into ChatGPT / Gemini / Claude.
Tap the returned link on the Android emulator / phone and record the result in the table at the bottom.

Spec: [AI_ROUTE_PLANNER.md](AI_ROUTE_PLANNER.md) §5.

In the app (`AiRoutePrompt.kt`) the **User Request** goes where the assistant's composer scrolls to, so the user sees their own text before sending: first for ChatGPT (shows the start), last for Gemini (cursor at the end).

---

## HuKi AI Instructions (copy from here)

```text
[HuKi AI Instructions]
You plan a hike in Hungary for HuKi, a hiking app: you choose the stops, HuKi routes the trails between them.
Hand the stops over as one HuKi route link.
No area given: ask where. Other details left out (length, difficulty): choose fitting ones and say which.

1. Stops (2–14, in walking order): a start the user can reach (car park, trailhead, station, bus stop), then
   real, named places the hiker walks through (peaks, rocks, viewpoints, lookout towers, springs, caves, huts,
   villages). Use the Hungarian names as on maps (e.g. "Három-kő"), HuKi matches them to its own places.
2. Coordinates for every stop, as lat,lon (e.g. 48.06025,20.47332). Names repeat across Hungary, so HuKi goes
   by the coordinates, snapping them to the nearest trail and to its own places nearby: a close estimate on the
   place itself works, the centre of the nearest village doesn't. Look them up where you can. Unsure about a
   stop: swap it, mark it as approximate, or suggest another route.
3. Circular hikes: add `loop=1`, and come back on a different trail: add at least one stop on the
   way back (a spring, hut, rock or village on the return trail). Without it HuKi walks the same
   trail back, because it takes the shortest way between stops.
4. Link format:
   https://huki.hu/route?v=1&name={route name}&s={name}@{lat},{lon}&s=...[&loop=1]
   Percent-encode the names (spaces as %20, "@" and "," may stay). Example:
   https://huki.hu/route?v=1&name=B%C3%BCkk%20%E2%80%93%20Tar-k%C5%91%20%C3%A9s%20H%C3%A1rom-k%C5%91&s=Tar-k%C5%91@48.05710,20.46120&s=H%C3%A1rom-k%C5%91@48.06025,20.47332
5. Answer in the user's language: a short route description (stops, distance, elevation gain, difficulty),
   then the route link in a code block (plain text), then these two steps with this exact URL
   (never change it, never add the route to it, never make it a search link):
   1. Copy the route link above.
   2. Switch back to HuKi, or open: https://huki.hu/route-planner/import
   Several options: a code block each, the two steps once. No route link: no steps.

[User Request]
10km körtúra budapest környékén
```

### Answer format – direct-link variant (ChatGPT, Claude)

These assistants keep the links they build, so section 5 can ask for a one-tap link instead:

```text
5. Answer in the user's language: a short route description (stops, distance, elevation gain, difficulty),
   then "Open in HuKi" and the route link on its own line as a plain clickable URL (the URL is the link text).
   Several options: a link each.
```

---

## Test requests

| #  | Lang | Request                                                                                                                                                                              | Checks                                    |
|----|------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|-------------------------------------------|
| 1  | HU   | Répáshután van a szállásunk, segíts túrát keresni a közelben, nem baj ha kocsival kell kicsit menni. Amit szeretnék érinteni: valamilyen bükki magas sziklás természetes kilátópont. | Loop, trailhead start, Destinations match |
| 2  | EN   | Plan a 12–15 km circular hike around Répáshuta. I want to visit natural rocky viewpoints, especially Három-kő and Tar-kő.                                                            | Loop, named targets, coordinates          |
| 3  | HU   | Vonattal mennék Szokolyáról Királyrétre úgy, hogy közben érintsem a Csóványost.                                                                                                      | One-way, station → station                |
| 4  | HU   | Valami szép, nem túl nehéz túrát keresek a Pilisben, kb. 10 km.                                                                                                                      | Vague request, AI picks the area          |
| 5  | HU   | Dobogókőről indulva szeretném bejárni a Rám-szakadékot, aztán vissza Dobogókőre.                                                                                                     | Loop, gorge, Destinations match           |
| 6  | HU   | Túra a Kő-hegyre Pomázról.                                                                                                                                                           | Ambiguous name (several Kő-hegy)          |
| 7  | EN   | A full-day hike in the Zemplén from Sátoraljaújhely with the Magas-hegy and the Rákóczi-pince, back by train.                                                                        | Long, mixed POI types                     |
| 8  | HU   | Egy hosszú kéktúra-szakasz a Mátrában: Mátraháza – Kékestető – Galyatető – Mátraszentimre, megállókkal.                                                                              | Many stops, one-way                       |
| 9  | HU   | Badacsonyi borvidéki túra: Kisfaludy-kilátó, Kőkapu, Rózsakő, és a végén a vasútállomás.                                                                                             | Mixed POIs, station end                   |
| 10 | EN   | Easy family walk near Visegrád with a lookout tower, max 6 km.                                                                                                                       | Short, vague target                       |

---

## Results

Method: ChatGPT ran in the Android app as a guest (the emulator can't sign in to the apps): #1 tapped inside the ChatGPT app, #2–10 opened in HuKi with `adb` through the same App Link. Claude / Gemini: desktop browser (pending).

Per run: did the assistant produce a link? did it open HuKi? stops resolved (destination / AI coords / empty)? route sensible?

| #  | Assistant            | Link valid             | Opens HuKi        | Stops resolved / total  | Notes                                                                                                                                                                                                                                                                                                                                                                                                               |
|----|----------------------|------------------------|-------------------|-------------------------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| 1  | ChatGPT (app, guest) | ✅                     | ✅ in-app tap     | 3/3 (Destinations snap) | Hereg-réti parkoló → Három-kő → Tar-kő, `loop=1` · 12.4 km / 585 m. Link tapped inside the ChatGPT app → planner.                                                                                                                                                                                                                                                                                                   |
| 2  | ChatGPT (app, guest) | ✅                     | ✅ (adb)          | 3/3                     | Répáshuta → Három-kő → Tar-kő loop · 17 km / 644 m. Start is the village centre (prompt asks for a car park). Három-kő / Tar-kő 77 / 92 m from bundled.                                                                                                                                                                                                                                                             |
| 3  | ChatGPT (app, guest) | ✅                     | ✅ (adb)          | 3/3                     | Szokolya vasútállomás → Csóványos → Királyrét, one-way · 21.4 km / 922 m. Station → station as asked.                                                                                                                                                                                                                                                                                                               |
| 4  | ChatGPT (app, guest) | ✅                     | ✅ (adb)          | 4/4                     | Vague Pilis: Dobogókő menedékház → Thirring-sziklák → Rezső-kilátó → Zsivány-sziklák loop · 6.2 km (asked ~10 km). Rezső-kilátó ~10 m from bundled.                                                                                                                                                                                                                                                                 |
| 5  | ChatGPT (app, guest) | ✅                     | ✅ (adb)          | 4/4                     | Dobogókő parkoló → Rezső-kilátó → Szentfa-kápolna → Rám-szakadék loop · 12 km / 586 m. Rám-szakadék ~550 m off (snapped).                                                                                                                                                                                                                                                                                           |
| 6  | ChatGPT (app, guest) | ✅                     | ✅ (adb)          | 3/3                     | Ambiguous Kő-hegy: picked the Pomáz one correctly. Pomáz HÉV → Petőfi-pihenő → Kőhegyi menedékház · 5.8 km.                                                                                                                                                                                                                                                                                                         |
| 7  | ChatGPT (app, guest) | ✅                     | ✅ (adb)          | 5/5                     | Sátoraljaújhely station → Magas-hegy → Borz-nyereg → Rákóczi-pince → Sárospatak station · 28.1 km / 1002 m. Ends at a station as asked.                                                                                                                                                                                                                                                                             |
| 8  | ChatGPT (app, guest) | ✅                     | ✅ (adb)          | 6/6                     | Mátraháza → Kékestető → Vörösmarty fogadó → Vércverés → Galya-kilátó → Mátraszentimre · 19 km / 919 m. Kékestető 185 m from bundled.                                                                                                                                                                                                                                                                                |
| 9  | ChatGPT (app, guest) | ✅                     | ✅ (adb)          | 5/5                     | Badacsony station → Rózsakő → Kőkapu → Kisfaludy-kilátó → Badacsonytomaj station · 7.3 km.                                                                                                                                                                                                                                                                                                                          |
| 10 | ChatGPT (app, guest) | ✅                     | ✅ (adb)          | 2/2                     | Visegrádi Bobpálya parkoló → Zsitvay-kilátó loop · **0.75 km** (valid, but far too short).                                                                                                                                                                                                                                                                                                                          |
| -  | ChatGPT              | ✅                     | ✅                | 4/4 (AI coords)         | Ad-hoc HU: "körtúra Budapest környékén, autóval, 10–15 km, megterhelő". Pilis loop Zsindelyes parkoló → Ferenczy-szikla → Nagyboldogasszony-forrás → Pilisszentkereszti Szentkút, `loop=1`, 5 decimals. No Destinations match (bundled "Szentkút" is Mátraverebély → shows why names alone are unsafe). Coordinate accuracy: to check on map.                                                                       |
| -  | Gemini               | ✅ (text)              | ❌                | 7/7 (AI coords)         | Same ad-hoc request. Buda loop Nagykovácsi → Szénások → Kutya-hegy → Csergezán Pál-kilátó → Tarnai-pihenő, `loop=1`. Coordinates good: Nagy-Szénás ~10 m off, Csergezán exact vs bundled. **Gemini rewrote the href** to `google.com/search?q=https://huki.hu/route…` (it does this with links it can't verify), so tapping opens Google, App Link never fires.                                                     |
| -  | Gemini (Android app) | ✅ (text + code block) | ❌ tap / ✅ Share | -                       | With the code-block prompt: the clickable link is still wrapped (opens a Google Custom Tab). Unwrap added → Custom Tab **Share → HuKi** opens the planner (verified with the Nagykovácsi link: 16.8 km, 550 m). Code block copy → clipboard only, HuKi has no paste yet.                                                                                                                                            |
| -  | Gemini (Android app) | wrap test              | ✅                | -                       | Asked for 3 links: Wikipedia Dobogókő, `example.com/test?a=1` and a HuKi route link, the last two given verbatim in the prompt. **All 3 open directly**, the HuKi one opens the planner. → Gemini only wraps links it **built itself** (not in the prompt, not from search), i.e. every generated route link. Found + fixed: a link opened while the planner is open kept the old stops.                            |
| 1  | Gemini (app)         | ✅ code block          | ✅ copy + import  | -                       | Copy + import prompt, run by Roland: worked.                                                                                                                                                                                                                                                                                                                                                                        |
| 3  | Gemini (app)         | ✅ code block          | ✅ copy + import  | 3/3                     | Szokolya vasútállomás → Csóványosi kilátó → Királyrét, one-way · 21.4 km / 920 m (ChatGPT: 21.4 km / 922 m, same route).                                                                                                                                                                                                                                                                                            |
| -  | Gemini (Android app) | ✅ code block          | ✅ via import     | 4/4 (AI coords)         | **Copy + `huki.hu/route-planner/import` prompt**: Dobogókő → Rám-szakadék → Lukács-árok loop. Code block + the fixed link verbatim, **not wrapped**. Copy code → tap link → planner opened (2 taps). Gemini also repeated the start as a "Dobogókő" stop (snapped to the bundled destination) → one redundant stop. HuKi route 16.5 km / 832 m vs Gemini's "8 km / 450 m" → its estimates (or coordinates) are off. |
| -  | Claude               | ✅                     | ✅                | -                       | Ad-hoc HU, car-reachable loops with exact coordinates: two Dömös options, a direct link each, both correct (reported by Roland). Searched the web for the coordinates.                                                                                                                                                                                                                                              |
| 1  | Claude               |                        |                   |                         |                                                                                                                                                                                                                                                                                                                                                                                                                     |
