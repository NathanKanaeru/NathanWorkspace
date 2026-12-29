# NathanWorkspace

---
version: 4.3
name: NathanWorkspace
description: Material 3 compact-elegant — calm tonal surfaces, standard type scale, 16dp page padding, one primary action per screen
colors:
  primary: "#a6c8ff"
  surfaceTint: "#a6c8ff"
  onPrimary: "#02315e"
  primaryContainer: "#234776"
  onPrimaryContainer: "#d5e3ff"
  secondary: "#bdc7dc"
  onSecondary: "#273141"
  secondaryContainer: "#3d4758"
  onSecondaryContainer: "#d9e3f8"
  tertiary: "#dabde2"
  onTertiary: "#3d2846"
  tertiaryContainer: "#553f5d"
  onTertiaryContainer: "#f7d8ff"
  error: "#ffb4ab"
  onError: "#690005"
  errorContainer: "#93000a"
  onErrorContainer: "#ffdad6"
  background: "#0b0d10"
  onBackground: "#e1e2e9"
  surface: "#0b0d10"
  onSurface: "#e1e2e9"
  surfaceVariant: "#43474e"
  onSurfaceVariant: "#c4c6cf"
  outline: "#8d9199"
  outlineVariant: "#43474e"
  shadow: "#000000"
  scrim: "#000000"
  inverseSurface: "#e1e2e9"
  inverseOnSurface: "#2e3035"
  inversePrimary: "#3d5f90"
  primaryFixed: "#d5e3ff"
  onPrimaryFixed: "#001c3b"
  primaryFixedDim: "#a6c8ff"
  onPrimaryFixedVariant: "#234776"
  secondaryFixed: "#d9e3f8"
  onSecondaryFixed: "#121c2b"
  secondaryFixedDim: "#bdc7dc"
  onSecondaryFixedVariant: "#3d4758"
  tertiaryFixed: "#f7d8ff"
  onTertiaryFixed: "#27142f"
  tertiaryFixedDim: "#dabde2"
  onTertiaryFixedVariant: "#553f5d"
  surfaceDim: "#0e1013"
  surfaceBright: "#37393e"
  surfaceContainerLowest: "#0b0d12"
  surfaceContainerLow: "#101318"
  surfaceContainer: "#1d2024"
  surfaceContainerHigh: "#282a2f"
  surfaceContainerHighest: "#32353a"
status:
  queued: "#a6c8ff"
  running: "#70d6b0"
  success: "#52c77a"
  cancelled: "#f5c542"
  failure: "#ff8a80"
typography:
  display-large:
    fontFamily: Inter
    fontSize: 57px
    fontWeight: 400
    lineHeight: 1.1
  display-medium:
    fontFamily: Inter
    fontSize: 48px
    fontWeight: 400
    lineHeight: 1.1
  display-small:
    fontFamily: Inter
    fontSize: 40px
    fontWeight: 400
    lineHeight: 1.1
  headline-large:
    fontFamily: Inter
    fontSize: 33px
    fontWeight: 400
    lineHeight: 1.2
  headline-medium:
    fontFamily: Inter
    fontSize: 28px
    fontWeight: 400
    lineHeight: 1.2
  headline-small:
    fontFamily: Inter
    fontSize: 23px
    fontWeight: 400
    lineHeight: 1.2
  title-large:
    fontFamily: Inter
    fontSize: 19px
    fontWeight: 500
    lineHeight: 1.2
  title-medium:
    fontFamily: Inter
    fontSize: 16px
    fontWeight: 500
    lineHeight: 1.2
  title-small:
    fontFamily: Inter
    fontSize: 13px
    fontWeight: 500
    lineHeight: 1.2
  body-large:
    fontFamily: Inter
    fontSize: 16px
    fontWeight: 400
    lineHeight: 1.5
  body-medium:
    fontFamily: Inter
    fontSize: 13px
    fontWeight: 400
    lineHeight: 1.5
  body-small:
    fontFamily: Inter
    fontSize: 11px
    fontWeight: 400
    lineHeight: 1.5
  label-large:
    fontFamily: Inter
    fontSize: 13px
    fontWeight: 500
    lineHeight: 1.4
  label-medium:
    fontFamily: Inter
    fontSize: 11px
    fontWeight: 500
    lineHeight: 1.4
  label-small:
    fontFamily: Inter
    fontSize: 9px
    fontWeight: 500
    lineHeight: 1.4
  code:
    fontFamily: JetBrains Mono (fallback: monospace)
    fontSize: 12px
    fontWeight: 400
    lineHeight: 1.45
motion:
  duration-short1: 50ms
  duration-short2: 100ms
  duration-short3: 150ms
  duration-short4: 200ms
  duration-medium1: 250ms
  duration-medium2: 300ms
  duration-medium3: 350ms
  duration-medium4: 400ms
  duration-long1: 450ms
  duration-long2: 500ms
  easing-standard: "cubic-bezier(0.2, 0, 0, 1)"
  easing-standard-decelerate: "cubic-bezier(0, 0, 0, 1)"
  easing-standard-accelerate: "cubic-bezier(0.3, 0, 1, 1)"
  easing-emphasized: "cubic-bezier(0.2, 0, 0, 1)"
  easing-emphasized-decelerate: "cubic-bezier(0.05, 0.7, 0.1, 1)"
  easing-emphasized-accelerate: "cubic-bezier(0.3, 0, 0.8, 0.15)"
  spring-spatial: "dampingRatio 0.75, stiffness 380"
  spring-effects: "dampingRatio 1.0, stiffness 1600"
  reduced-motion: "animator duration scale 0 → all transitions snap to final state"
elevation:
  level0: "{colors.surfaceContainerLowest}"
  level1: "{colors.surfaceContainerLow}"
  level2: "{colors.surfaceContainer}"
  level3: "{colors.surfaceContainerHigh}"
  level4: "{colors.surfaceContainerHighest}"
  shadow: "none inside the app layout"
rounded:
  xs: 4px
  sm: 8px
  md: 12px
  lg: 16px
  xl: 28px
  full: 9999px
spacing:
  xs: 4px
  sm: 8px
  md: 16px
  lg: 24px
  xl: 48px
sound:
  tap: "50ms muted tick — primary buttons, list rows"
  nav: "105ms two-tone blip — tab and destination changes"
  toggle-on/off: "155ms rising/falling pair — switches and segmented controls"
  success: "430ms ascending arpeggio — workflow run finished green"
  error: "300ms low detuned thud — failures, blocked navigation, destructive confirm"
  download-done: "450ms ding-dong — asset finished downloading"
  install: "210ms upward chirp — APK installer handoff"
  policy: "sonification stream, opt-out switch, never loops, never plays outside user action"
components:
  button-primary:
    backgroundColor: "{colors.primary}"
    textColor: "{colors.onPrimary}"
    typography: "{typography.label-large}"
    rounded: "{rounded.full}"
    padding: "{spacing.md}"
    height: "48px"
  button-primary-pressed:
    backgroundColor: "{colors.primary}"
    textColor: "{colors.onPrimary}"
    stateLayer: "{colors.onPrimary}"
    stateLayerOpacity: "10%"
  button-primary-disabled:
    backgroundColor: "{colors.onSurface}"
    backgroundOpacity: "12%"
    textColor: "{colors.onSurface}"
    textOpacity: "38%"
  button-tonal:
    backgroundColor: "{colors.secondaryContainer}"
    textColor: "{colors.onSecondaryContainer}"
    typography: "{typography.label-large}"
    rounded: "{rounded.full}"
    height: "48px"
  button-text:
    backgroundColor: "transparent"
    textColor: "{colors.primary}"
    typography: "{typography.label-large}"
    rounded: "{rounded.full}"
    height: "40px"
  icon-button:
    backgroundColor: "transparent"
    textColor: "{colors.onSurfaceVariant}"
    rounded: "{rounded.full}"
    size: "40px visual, 48px touch target"
  input-field:
    backgroundColor: "{colors.surfaceContainerHighest}"
    textColor: "{colors.onSurface}"
    typography: "{typography.body-large}"
    rounded: "{rounded.lg}"
    padding: "{spacing.md}"
    outlineColor: "{colors.outline}"
    outlineWidth: "0px (filled)"
  input-field-focused:
    outlineColor: "{colors.primary}"
    outlineWidth: "2px"
  input-field-error:
    outlineColor: "{colors.error}"
    outlineWidth: "2px"
  card:
    backgroundColor: "{colors.surfaceContainerLow}"
    textColor: "{colors.onSurface}"
    rounded: "{rounded.lg}"
    padding: "{spacing.md}"
  card-hero:
    backgroundColor: "{colors.surfaceContainer}"
    textColor: "{colors.onSurface}"
    rounded: "{rounded.xl}"
    padding: "{spacing.lg}"
  chip:
    backgroundColor: "{colors.surfaceContainerHigh}"
    textColor: "{colors.onSurfaceVariant}"
    typography: "{typography.label-large}"
    rounded: "{rounded.sm}"
    height: "32px"
  chip-selected:
    backgroundColor: "{colors.secondaryContainer}"
    textColor: "{colors.onSecondaryContainer}"
  nav-bar:
    backgroundColor: "{colors.surfaceContainer}"
    indicatorColor: "{colors.secondaryContainer}"
    indicatorShape: "{rounded.full}"
    iconColor: "{colors.onSurfaceVariant}"
    iconColorSelected: "{colors.onSecondaryContainer}"
    height: "72px"
  nav-rail:
    backgroundColor: "{colors.surfaceContainer}"
    width: "88px"
    shownAt: "≥600dp window width"
  top-app-bar:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.onSurface}"
    typography: "{typography.title-large}"
    scrollBehavior: "enterAlways, pinned large title"
  sheet:
    backgroundColor: "{colors.surfaceContainerHigh}"
    rounded: "{rounded.xl} top corners"
    scrim: "{colors.scrim} at 32%"
    typography: "{typography.body-medium}"
  snackbar:
    backgroundColor: "{colors.inverseSurface}"
    textColor: "{colors.inverseOnSurface}"
    actionColor: "{colors.inversePrimary}"
    rounded: "{rounded.sm}"
  progress:
    trackColor: "{colors.surfaceContainerHighest}"
    indicatorColor: "{colors.primary}"
    shape: "{rounded.full}"
  skeleton:
    backgroundColor: "{colors.surfaceContainerHigh}"
    shimmerHighlight: "{colors.surfaceContainerHighest}"
    rounded: "{rounded.md}"
  tooltip:
    backgroundColor: "{colors.inverseSurface}"
    textColor: "{colors.inverseOnSurface}"
    typography: "{typography.body-small}"
    rounded: "{rounded.xs}"
---

## Overview

NathanWorkspace is a control room, not a toy. It talks to GitHub Actions, watches releases, and embeds a Chrome Remote Desktop session — so the interface is built to disappear the moment real work starts. Surfaces stay dark and tonal; the sky-blue accent (`primary`, `#a6c8ff`) appears only where a decision is required.

Version 3.0 keeps the palette and the discipline, and adds the **expressive** layer of Material 3: motion that has weight, shapes that flex when they change state, and feedback you can feel. The difference between v2 and v3 is not color — it is behavior. A tab change bends and settles instead of cutting; a workflow that finishes green announces itself with a short arpeggio and a chip that morphs; a blocked navigation thuds once, low and quiet, instead of shouting in red.

Version 4.0 is a consolidation release, not a redesign. The Expressive APIs are gone (downgrade to compileSdk 36: Compose BOM 2026.05.00 + material3 1.4.0, standard `MaterialTheme`), the dark palette is deepened toward OLED (`background`/`surface` `#0e1013`, `surfaceContainerLowest` `#0b0d12`, `surfaceContainerLow` `#101318`), and dark mode gains a true-black OLED variant — `background`/`surface` pure `#000000` with a near-black container scale — behind the "Hitam pekat (OLED)" switch in Profil → Tampilan. Light mode and the accent (`primary` `#a6c8ff`) are untouched.

Version 4.1 is a polish round, not a redesign: the login screen is remade (bigger hero with accent ring, staggered entrance, paste/clear token, live format hint, specific 401/403/offline errors with retry, tappable scope chips, expandable "how to create a token" guide, stronger security line, compact landscape hero); workflow runs gain rerun (failed-jobs / full), open-in-GitHub and copy-link actions, and an active-run badge on the Workflow tab; repo search matches fullName only; every list uses skeletons instead of plain spinners, every empty/error state gets a proper illustration + retry. Dropped from 4.1 (Profile worker refused by safety policy, not retried): run-finished notifications, Profile usage stats, cache clearing, settings backup/restore, double-toggle-sound fix.

Version 4.2 completes the dropped Profile scope and remakes the WebView: Profile gains run-finished system notifications (channel "run_selesai", POST_NOTIFICATIONS permission, toggle in Profil → Notifikasi), a triggered-runs counter in Ringkasan aktivitas, app-cache size + clearing (cacheDir only — `app_webview`/cookies untouched so the CRD session survives), settings backup/restore to JSON (the GitHub token is never written to the file), and the double-toggle-sound fix (Profile handlers no longer call `Feedback.toggle()` — the switch row already plays it once). The Web tab is rebuilt around a shortcut bar that dispatches real key events into the page (sticky Ctrl/Alt/Shift/Win, Esc/Tab/Enter/Space/Backspace/Delete/arrows/Home/End/PgUp/PgDn/F1–F12, Ctrl+Alt+Del, Alt+Tab), plus a desktop User-Agent mode, a fullscreen mode that hides the toolbar, bookmarks, shortcut bar and bottom navigation (floating X to exit), zoom in/out/reset, a load-error overlay with retry, and an SSL-error dialog that never proceeds. Session restore no longer overwrites the restored URL with the CRD home page.

Two rules keep the expressiveness from becoming noise. First, every animation must communicate a state change that already exists in the data — nothing animates just to look alive. Second, every animation has a respectfully reduced twin: when the system asks for reduced motion, transitions resolve immediately to their final state and the app is still completely legible.

### Design decisions

- **Dark first, light supported.** The primary scheme is dark (`background`, `#0e1013`); light mode mirrors the same roles with the paper scale documented in Colors.
- **Typography is real now.** Inter ships with the app as a variable font (`wght` 100–900), so headings and labels keep the intended rhythm instead of inheriting whatever sans-serif the device defaults to. Log output uses a monospace companion so terminal text stays aligned.
- **Sound is optional and tiny.** Eight synthesized effects, all under 20 KB, played on the sonification stream so the device's sound-effects volume (and silent mode) is respected. One switch turns the whole layer off.
- **Depth is tonal.** No shadows inside the app layout — progression between `surfaceContainerLow` and `surfaceContainerHighest` does the work.

- **Main color scheme:** Dark
- **Design framework:** Material Design 3
- **Iconography:** Material Symbols, Rounded
- **Image style:** Minimalist photography with clean compositions

## Colors

The palette still orbits a single navy origin (`#1e3a5f`) expanded by the M3 tonal algorithm into a full role system. Nothing in the v3 redesign touched a hex value: the work was structural — completing roles that were missing (dim/bright surfaces, fixed variants, scrim) and giving the status colors a real home.

- **Sky blue** (`primary`, `#a6c8ff`) is the only interactive accent: primary buttons, focus rings, links, active progress. It never paints a background.
- **Slate** (`secondary`, `#bdc7dc`) carries metadata — chips, captions, secondary buttons.
- **Lavender** (`tertiary`, `#dabde2`) is reserved for rare highlights: beta markers, experimental switches, the "from token" repo source badge.
- **Red** (`error`, `#ffb4ab`) means destructive or failed, and nothing else. Destructive confirmations always take it; so do blocked navigations.
- **Surfaces** step through five tonal levels, from `surfaceContainerLowest` (`#0b0d12`) for the page behind everything, to `surfaceContainerHighest` (`#32353a`) for snackbars and the highest interactive layer. Cards land on `surfaceContainerLow` (`#101318`); sheets and dialogs rise to `surfaceContainerHigh` (`#282a2f`).
- **Status colors** are their own small vocabulary — queued blue (`#a6c8ff`), running mint (`#70d6b0`), success green (`#52c77a`), cancelled amber (`#f5c542`), failure coral (`#ff8a80`). They are fixed across both schemes so a run's meaning never shifts with the theme, and every chip pairs them with a dark neutral foreground for contrast.

In light mode the roles invert onto a paper scale anchored at `#f9f9ff`. The interactive accent deepens to `#3d5f90` so it stays legible against white, and the status colors keep their hues.

## Typography

One family, two voices. **Inter** handles every level of the M3 scale — the same even rhythm that makes 57px display type work also keeps 11px labels readable. **JetBrains Mono** appears only for machine output: workflow logs, CRON-style metadata, download speed readouts. Mixing them anywhere else is forbidden.

The bundled variable font gives us weight as a continuum: headlines render at 400, titles and labels at 500, and button text at 500. Letter-spacing is left at Inter's natural tracking — the family is metrically balanced and forcing uppercase or wide tracking works against it.

The scale itself follows the M3 hierarchy. Display sizes belong to hero moments — the login screen and empty states. Headlines introduce sections; titles label cards, sheets, and destinations. Body text carries content at 400 weight. Labels are the only levels that shift emphasis, gaining weight rather than size.

## Layout

Layout is fluid on phones and becomes an **adaptive** shell from 600dp upward: the bottom navigation bar is replaced by a navigation rail, content keeps a 24px gutter, and card widths stop growing past a comfortable reading measure instead of stretching edge to edge on tablets.

The spacing scale is geometric around `spacing.md` (16px): `xs` for chip interiors and icon gaps, `sm` for tight rows, `md` for card padding, `lg` for page gutters and between-card rhythm, `xl` for hero and empty-state breathing room. Arbitrary pixel values are not used anywhere in the app.

Containers hold their children at `spacing.md`. When cards nest — a release inside a downloads section, a step inside a job — each level indents by one spacing step, creating hierarchy without drawing a single border.

Bottom sheets follow the same grid: `spacing.lg` padding, a drag handle at the top center, primary action at the bottom edge where a thumb naturally rests.

## Elevation & Depth

Depth is tonal, never shadowed. The page sits on `surfaceContainerLowest`; cards lift to `surfaceContainerLow`; sheets and menus stand on `surfaceContainer`; dialogs and bottom sheets on `surfaceContainerHigh`; snackbars and tooltips on `surfaceContainerHighest`. Each step is roughly 12–14% brighter than the one below — enough for the eye to read physical stacking, subtle enough that code indentation guides never compete with it.

Expressive motion adds the *feeling* of depth where tone only implies it: pressing a button scales it to 0.97 and springs back; opening a sheet slides the surface up over a 32% scrim; a status chip morphs shape as it changes state rather than cross-fading in place. All of it uses the motion tokens defined in the frontmatter, and all of it disappears under reduced-motion.

Shadows exist in the token set for system chrome only. Nothing inside the app casts one.

## Shapes

The shape language stays architectural — sharp enough to read as tooling, rounded enough to feel modern. `rounded.xs` (4px) is gone from major surfaces and now lives only in tooltips and inline code. Inputs take `rounded.lg` (16px) because filled text fields read better with a generous corner. Cards sit at `rounded.lg`, hero panels at `rounded.xl` (28px). Buttons and chips are the exception they always were: pills at `rounded.full`, so a pressable target is recognizable at a glance even when it sits next to code with similar weight.

Version 3.0 introduces **shape as a state**: status chips and empty-state illustrations morph between expressive polygons (cookie, clover, scallop forms) when the underlying state changes. The morph is short, subtle, and always paired with a color change — shape never carries meaning alone.

## Components

Components now share one implementation layer, so a chip in the workflow list is literally the same component as a chip in the releases list. That consistency is the point: the app should feel like one hand built it.

- **Primary actions** are filled pills on `primary` — trigger a workflow, install an APK, save a repo. Exactly one per screen earns this treatment. Buttons show a spinner inside the same pill while working; the pill never changes size, so the layout never jumps.
- **Secondary actions** are tonal (`secondaryContainer`) or text buttons. Icon-only actions get a 40px visual circle inside a 48px touch target.
- **Cards** are `surfaceContainerLow` at `rounded.lg` with `spacing.md` padding. They never show a border unless the card is a target the user can select.
- **Chips** are 32px tall and used for status and filtering. Status chips are fixed-hue and animated; filter chips are tonal and selectable.
- **Inputs** are filled on `surfaceContainerHighest` with a 16px corner. Focus rings use `primary` at 2px; errors swap to `error` and add an inline message below the field — never a color-only cue.
- **Navigation** is a bar on phones and a rail from 600dp. The selected destination gets a pill indicator that animates position with a spring, plus a single short blip of sound and light haptic.
- **Sheets** replace every legacy dialog: run logs, run management, repo switching, destructive confirmation. Dialogs remain only for the open-source licenses text.
- **Feedback** is layered: a snackbar for the message, a tonal surface for the action, the sonification effect only on meaningful completions — never on every tap, and never more than one effect per user action.
- **Loading** uses skeletons shaped like the content that is coming (cards, rows, chips) rather than a centered spinner, and skeletons are stable in height so nothing jumps when data lands.

## Do's and Don'ts

- Do keep the sky-blue accent for exactly one decision per screen.
- Don't paint backgrounds, headers, or decoration with `primary`.
- Do express hierarchy with tonal surfaces; don't add shadows inside the layout.
- Don't mix font families — Inter for the interface, JetBrains Mono for machine output, and nothing else.
- Do use named spacing steps (`xs`–`xl`); don't invent pixel values.
- Do animate state changes that already exist in the data; don't animate decoration.
- Don't ship motion that ignores reduced-motion — every transition needs its instant twin.
- Do keep sound effects short (< 500ms), non-repeating, tied to one user action each, and switchable off.
- Do make every destructive action take `error` color and a confirmation sheet; don't use red for anything else.
- Do keep touch targets at 48dp even when the visual element is smaller.
- Don't let status colors drift with the theme — a green run is green in both modes.
- Don't introduce new color roles without proving an existing one doesn't already cover the case.
