# Webcams

Show hiking-relevant Időkép webcams on the map. A tap opens a preview with the latest image and a button to the cam's
page on idokep.hu.

Mockup (private, iOS): [HuKi webcam layer mockup](https://claude.ai/artifact/53dPHLsFVowpiVDhBcrszd)

## Status (2027-01-02)

- Email sent to Időkép on 2027-01-02, waiting for the answer. Nothing is implemented.
- **Blocked**: no Időkép image or cam list ships before written permission.

What the email asks for and offers:

- Permission to list the cams that matter for hiking (e.g. Dobogókő, Galya-tető), and a way for HuKi to download the
  preview image. All development is on our side.
- Flow: cam on the map → preview → "Megnyitás az Időképen" → their page in the external browser, or a deep link into
  their app (to be discussed).
- For them: views and ads stay on their site, new audience, visits measurable with analytics or UTM parameters.

## Findings

### Terms

- [Időkép terms](https://www.idokep.hu/aszf) (in force 2021-03-17): non-private use needs prior written permission.
  No downloading, storing or republishing without it.
- Many cams belong to hotels, ski parks and mountain huts. Uploaders give Időkép a non-exclusive licence, so the
  operators seem to keep their rights: ask Időkép whether its permission covers their images too.
- No public API, feed or webcam licence found.

### URLs

`<id>` is the cam ID, e.g. `dobogoko_menedekhaz2`.

- Page: `https://www.idokep.hu/webkamera/<id>`
- Images: `https://cam.idokep.hu/<id>/t435x220.jpg` (preview size), `t885x502.jpg`
- Time lapse: `https://cam.idokep.hu/<id>/animation.mp4`
- These are copies hosted by Időkép. No live stream URL is visible.
- Images load in a browser, but a plain `curl` gets `403`. Probably a User-Agent filter (not confirmed). Don't fake a
  browser User-Agent: ask them to allow `HuKi/`.
- Unknown: whether the image sends `Last-Modified`, which the "updated x minutes ago" text needs.

### Opening the Időkép app

- Not possible directly today: idokep.hu hosts no `apple-app-site-association` or `assetlinks.json` (both `404`), so
  the link opens the browser even if their app is installed.
- Their page has Apple's Smart App Banner tag, so Safari can offer to open the app, probably not on the same cam.
- If they add universal links / App Links for `/webkamera/*`, the same `https://` URL should open their app, with little
  or no change in HuKi.

### Alternatives if Időkép says no

- **Link only**: markers and a button to their page, no image. Still ask whether they are fine with the list.
- **Cam operators**: ask huts and hotels directly for an image URL. One agreement per cam, and each may work differently.
- **Windy Webcams API**: the free tier needs attribution, limits the image size, has short-lived image URLs, and may be
  for private persons only (confirm first). Pro is €9,990 / year. Needs a secret key.
- **HungaroMet open data**: no webcam dataset found.

## To clarify when they answer

- [ ] Written permission covering both the list and the preview image, including cams run by others
- [ ] How HuKi downloads the image: allowed `HuKi/` User-Agent, or another URL / key
- [ ] Which image size, how often it refreshes, and whether the capture time is available
- [ ] How long an image may be cached on the device
- [ ] Attribution: text, logo, operator name
- [ ] UTM parameters they want on the page link
- [ ] Will cam IDs stay stable, and how do we hear about removed cams?
- [ ] Optional: app links for `/webkamera/*`

## Plan

### 1. Cam list

- 15–30 cams in the hills, bundled as static data in `commonMain`: ID, name, location, operator. Page and image URLs
  are built from the ID.
- Exact coordinates have to be collected by hand and checked on the map.
- IDs seen on idokep.hu so far:
  - Mátra: `kekestetosipalya`, `kekestetosipalya_2`, `ozonhotel`, `galyateto_biathlon`, `paradsasvar_onk`,
    `sidlohuta`, `matraszentistvan_sipark_siiskola`
  - Elsewhere: `dobogoko_menedekhaz2`, `bukkicsillagda`, `normafa_otthon1`

### 2. Map layer

- "Webcams" switch in the Layers sheet, off by default, saved like the other layers.
- Not an `OverlayLayer`: those are tile layers and feed the offline download options. Use a separate flag and markers.
- Check marker overlap with destinations, and hide the cams in Landscapes mode like the other extra overlays.

### 3. Preview

- Tap on a marker → InfoWindow in the style of `DestinationInfoWindow`: image, cam name, operator, age of the image,
  "Megnyitás az Időképen".
- States: loading, loaded, old image, offline, image failed. The button stays in all of them.
- The image loads only on tap, never for all markers at once.
- There is no image loading library in the project: download the bytes with Ktor in `commonMain`, with the HuKi
  User-Agent, and keep them in memory only until caching is agreed.

### 4. Open on Időkép

- External browser with the plain `https://` page URL (plus agreed UTM), as HuKi opens other links today.

### 5. Finish

- Analytics: layer switched on, cam opened, page opened. Cam IDs are bundled static data, so they are allowed as params.
- Crashlytics non-fatal when an image fails for a reason other than being offline, to notice removed cams.
- Licences: `Licence` enum + README.
- Privacy Policy: opening a preview sends a request to Időkép's server.
- Translations, accessibility labels, test tags, unit tests, Maestro flow, both platforms, light + dark.

### Not in the first version

- Live video, time lapse, Időkép page embedded in the app, webcams inside Place Details, offline images.
