# Expo HAS CHANGED

This project targets **Expo SDK 57** (pinned for Expo Go compatibility — Expo Go only runs one SDK version at a time). Read the exact versioned docs at https://docs.expo.dev/versions/v57.0.0/ before writing any code — API shapes (e.g. `NativeTabs`, `expo-symbols`) differ from latest/other SDKs, and code written against newer docs will not typecheck or run here. When in doubt, check the actual installed type declarations in `node_modules` over the docs — the published docs have been wrong about import paths (they claim `NativeTabs` moved to `expo-router`; it is still `expo-router/unstable-native-tabs`).

Two SDK 57 shapes that differ from the SDK 54 code this app started from:

- `NativeTabs` icons/labels are `NativeTabs.Trigger.Icon` / `NativeTabs.Trigger.Label` statics. The standalone `Icon` / `Label` exports are gone.
- Navigation primitives come from `expo-router`, not `@react-navigation/*` — `ThemeProvider`, `DefaultTheme`, `DarkTheme`, `useFocusEffect`. The `expo-router/react-navigation` compat entry exists but every export in it is deprecated.
