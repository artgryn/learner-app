import { Feather } from '@expo/vector-icons';
import { Pressable, StyleSheet, View, type ViewStyle } from 'react-native';

import { ThemedText } from '@/components/ui/themed-text';
import { Radius, Space } from '@/constants/theme';
import { useTheme } from '@/hooks/use-theme';

// 'missed' = a correct answer the user did NOT pick — distinct from 'correct' (a correct answer
// the user DID pick) so a partially-right multi_select shows exactly what was missed instead of
// looking indistinguishable from a fully-correct answer. Single-select exercises only ever use
// 'correct'/'wrong'/'neutral' since there's nothing to miss with one pick.
export type OptionState = 'neutral' | 'selected' | 'correct' | 'wrong' | 'missed';

type OptionButtonProps = {
  label: string;
  state: OptionState;
  /** 'center' for grid tiles, 'left' for a vertical option list. Defaults to 'center'. */
  align?: 'center' | 'left';
  onPress?: () => void;
  disabled?: boolean;
  style?: ViewStyle;
};

/** One answer tile/row — grid or vertical-list layout is up to the parent's flexbox container. */
export function OptionButton({
  label,
  state,
  align = 'center',
  onPress,
  disabled,
  style,
}: OptionButtonProps) {
  const theme = useTheme();

  const stateStyle =
    state === 'correct'
      ? { borderColor: theme.success, backgroundColor: theme.successTint }
      : state === 'wrong'
        ? { borderColor: theme.error, backgroundColor: theme.errorTint }
        : state === 'missed'
          ? { borderColor: theme.highlight, backgroundColor: theme.highlightTint }
          : state === 'selected'
            ? { borderColor: theme.accentPrimary, backgroundColor: theme.accentPrimaryTint }
            : { borderColor: theme.borderHairline, backgroundColor: theme.surface };

  // Icon reinforces the color so correct/wrong/missed don't rely on color alone (and stays
  // legible even where the tint is subtle) — same three glyphs everywhere a graded option
  // appears, single-choice or multi-select.
  const icon =
    state === 'correct'
      ? { name: 'check' as const, color: theme.success }
      : state === 'wrong'
        ? { name: 'x' as const, color: theme.error }
        : state === 'missed'
          ? { name: 'plus-circle' as const, color: theme.highlight }
          : null;

  return (
    <Pressable
      onPress={onPress}
      disabled={disabled}
      style={({ pressed }) => [
        styles.tile,
        align === 'left' && styles.tileLeft,
        stateStyle,
        pressed && !disabled && styles.pressed,
        style,
      ]}>
      <ThemedText
        type="body"
        style={[align === 'left' ? styles.labelLeft : styles.labelCenter, icon && styles.labelWithIcon]}>
        {label}
      </ThemedText>
      {icon && (
        <View style={styles.iconBadge}>
          <Feather name={icon.name} size={14} color={icon.color} />
        </View>
      )}
    </Pressable>
  );
}

const styles = StyleSheet.create({
  tile: {
    borderWidth: 1.5,
    borderRadius: Radius.md,
    paddingVertical: Space[4],
    paddingHorizontal: Space[3],
    alignItems: 'center',
    justifyContent: 'center',
  },
  tileLeft: {
    alignItems: 'flex-start',
    paddingHorizontal: Space[4],
  },
  labelCenter: {
    textAlign: 'center',
  },
  labelLeft: {
    textAlign: 'left',
  },
  labelWithIcon: {
    paddingRight: Space[5],
  },
  iconBadge: {
    position: 'absolute',
    top: Space[2],
    right: Space[2],
  },
  pressed: {
    opacity: 0.75,
  },
});
