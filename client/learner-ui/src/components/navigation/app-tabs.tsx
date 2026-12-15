import { NativeTabs } from 'expo-router/native-tabs';

import { Colors } from '@/constants/theme';
import { useColorScheme } from '@/hooks/use-color-scheme';

// SDK 58: native tabs graduated out of `expo-router/unstable-native-tabs` to `expo-router/native-tabs`
// — the old subpath still re-exports these but every export in it is now @deprecated.
// Icon/Label are NativeTabs.Trigger.* statics — the standalone Icon/Label exports this file
// used on SDK 54 are gone. Icons stay iOS-only (`sf`) for now; labels still show on Android. Android
// icons no longer need a native drawable — NativeTabs.Trigger.VectorIcon can feed the `src` prop —
// but that's a design call, not part of this upgrade. iOS is the primary target per the product brief.
export default function AppTabs() {
  const scheme = useColorScheme();
  const colors = Colors[scheme];

  return (
    <NativeTabs backgroundColor={colors.surface} tintColor={colors.accentPrimary}>
      <NativeTabs.Trigger name="index">
        <NativeTabs.Trigger.Label>Home</NativeTabs.Trigger.Label>
        <NativeTabs.Trigger.Icon sf={{ default: 'house', selected: 'house.fill' }} />
      </NativeTabs.Trigger>

      <NativeTabs.Trigger name="lists">
        <NativeTabs.Trigger.Label>Lists</NativeTabs.Trigger.Label>
        <NativeTabs.Trigger.Icon sf="list.bullet" />
      </NativeTabs.Trigger>

      <NativeTabs.Trigger name="settings">
        <NativeTabs.Trigger.Label>Account</NativeTabs.Trigger.Label>
        <NativeTabs.Trigger.Icon
          sf={{ default: 'person.crop.circle', selected: 'person.crop.circle.fill' }}
        />
      </NativeTabs.Trigger>
    </NativeTabs>
  );
}
