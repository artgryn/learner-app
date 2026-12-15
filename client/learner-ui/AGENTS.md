# Expo HAS CHANGED

This project targets **Expo SDK 58** (tracked to whatever SDK Expo Go ships — Expo Go only runs one SDK version at a time, and iOS can only install the latest, so staying behind breaks device testing). Read the exact versioned docs at https://docs.expo.dev/versions/v58.0.0/ before writing any code — API shapes (e.g. `NativeTabs`, `expo-symbols`) differ from other SDKs, and code written against older or newer docs will not typecheck or run here. When in doubt, check the actual installed type declarations in `node_modules` over the docs — the published docs have repeatedly been wrong about native-tabs import paths specifically.

SDK 58 shapes worth knowing (the first changed in 58; the rest carried over from 57 and still hold):

- Native tabs live at **`expo-router/native-tabs`**. They graduated out of `expo-router/unstable-native-tabs` in SDK 58; that old subpath still re-exports `NativeTabs`/`NativeTabTrigger` but every export in it is now `@deprecated`. They are *not* exported from the `expo-router` root.
- `NativeTabs` icons/labels are `NativeTabs.Trigger.Icon` / `NativeTabs.Trigger.Label` statics (unchanged in 58). The standalone `Icon` / `Label` exports are gone.
- Navigation primitives come from `expo-router`, not `@react-navigation/*` — `ThemeProvider`, `DefaultTheme`, `DarkTheme`, `useFocusEffect` (re-exported via `expo-router/build/exports`). The `expo-router/react-navigation` compat entry exists but is heavily deprecated internally; don't reach for it.
- `expo-router/ui`'s `TabTriggerSlotProps` is **mistyped** in 58: it declares `React.RefAttributes<View>`, but in RN 0.88 `View` in a type position is the component function, not a View instance, so its `ref` can't be spread onto a real `<View>`. Pull `ref` out of the spread and re-attach it as `Ref<ComponentRef<typeof View>>` — see [app-tabs.web.tsx](src/components/navigation/app-tabs.web.tsx). Recheck on the next expo-router bump; the workaround can go when upstream fixes the declaration.

## Upgrading the SDK

When Expo Go moves to a new SDK, upgrade rather than pin back. Write the target
versions into `package.json` in one pass (`npx expo install expo@^<next>` then
`npx expo install --check` to get the full expected-version list), then
`rm -rf node_modules package-lock.json && npm install` — incremental installs
hit ERESOLVE peer conflicts because the resolver sees a half-upgraded tree.
Verify with `npx expo install --check`, `npx tsc --noEmit`, and `npx expo-doctor`.
