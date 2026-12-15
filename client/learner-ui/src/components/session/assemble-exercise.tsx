import { Feather } from '@expo/vector-icons';
import { SymbolView } from 'expo-symbols';
import { useState } from 'react';
import { Pressable, StyleSheet, View } from 'react-native';

import { Button } from '@/components/ui/button';
import { ThemedText } from '@/components/ui/themed-text';
import { Radius, Space } from '@/constants/theme';
import { useTheme } from '@/hooks/use-theme';

type AssembleExerciseProps = {
  /** Pre-shuffled, longer than the answer, positional (may contain duplicates). */
  letters: string[];
  answerLength: number;
  correctAnswer: string;
  onSubmit: (isCorrect: boolean) => void;
};

/**
 * Tap bank letters into slots in order; tap a filled slot to undo. Check once every slot is full.
 * The hint button fills in the next letter for you, as many times as you want to press it.
 */
export function AssembleExercise({ letters, answerLength, correctAnswer, onSubmit }: AssembleExerciseProps) {
  const theme = useTheme();
  const [slots, setSlots] = useState<(number | null)[]>(() => Array(answerLength).fill(null));
  const [usedIndices, setUsedIndices] = useState<Set<number>>(new Set());
  const [graded, setGraded] = useState<boolean | null>(null);

  function tapBankLetter(bankIndex: number) {
    if (graded !== null || usedIndices.has(bankIndex)) return;
    const nextEmptySlot = slots.indexOf(null);
    if (nextEmptySlot === -1) return;
    const nextSlots = [...slots];
    nextSlots[nextEmptySlot] = bankIndex;
    setSlots(nextSlots);
    setUsedIndices((prev) => new Set(prev).add(bankIndex));
  }

  function tapSlot(slotIndex: number) {
    if (graded !== null) return;
    const bankIndex = slots[slotIndex];
    if (bankIndex === null) return;
    const nextSlots = [...slots];
    nextSlots[slotIndex] = null;
    setSlots(nextSlots);
    setUsedIndices((prev) => {
      const next = new Set(prev);
      next.delete(bankIndex);
      return next;
    });
  }

  const isFull = slots.every((s) => s !== null);

  function letterInSlot(slotIndex: number) {
    const bankIndex = slots[slotIndex];
    return bankIndex !== null ? letters[bankIndex] : null;
  }

  // Leftmost position not already showing the right letter — the one a hint fills next, so
  // repeated presses reveal the word left to right. -1 once the spelling is complete and
  // correct, which is the only time the hint has nothing left to do.
  const nextHintSlot = slots.findIndex((_, i) => letterInSlot(i) !== correctAnswer[i]);

  // A hint plays the move a human would: drop the right letter into that position and spend the
  // bank tile it came from. Unlimited presses, so holding out for hints just spells it out.
  function handleHint() {
    if (graded !== null || nextHintSlot === -1) return;

    const needed = correctAnswer[nextHintSlot];

    // Prefer an unspent tile. If every copy of this letter is already parked somewhere, take one
    // back from a slot where it does NOT belong — never from a slot it's already correct in,
    // which would undo revealed progress to make more of it.
    let source = letters.findIndex((letter, i) => letter === needed && !usedIndices.has(i));
    let reclaimedFrom = -1;
    if (source === -1) {
      reclaimedFrom = slots.findIndex(
        (bankIndex, i) =>
          bankIndex !== null && letters[bankIndex] === needed && correctAnswer[i] !== needed
      );
      if (reclaimedFrom === -1) return; // bank can't spell this letter; leave the board alone
      const reclaimed = slots[reclaimedFrom];
      if (reclaimed === null) return;
      source = reclaimed;
    }

    const nextSlots = [...slots];
    if (reclaimedFrom !== -1) nextSlots[reclaimedFrom] = null;
    // Whatever the user had guessed here goes back to the bank, re-enabled.
    const displaced = nextSlots[nextHintSlot];
    nextSlots[nextHintSlot] = source;
    setSlots(nextSlots);

    setUsedIndices((prev) => {
      const next = new Set(prev);
      if (displaced !== null) next.delete(displaced);
      next.add(source);
      return next;
    });
  }

  function handleCheck() {
    const assembled = slots.map((i) => (i !== null ? letters[i] : '')).join('');
    const isCorrect = assembled === correctAnswer;
    setGraded(isCorrect);
    onSubmit(isCorrect);
  }

  const slotStyle =
    graded === true
      ? { borderColor: theme.success, backgroundColor: theme.successTint }
      : graded === false
        ? { borderColor: theme.error, backgroundColor: theme.errorTint }
        : { borderColor: theme.accentPrimary, backgroundColor: theme.accentPrimaryTint };

  return (
    <View style={styles.container}>
      <View style={styles.row}>
        {slots.map((bankIndex, i) => (
          <Pressable key={i} onPress={() => tapSlot(i)} style={[styles.slot, slotStyle]}>
            <ThemedText type="word" style={styles.letter}>
              {bankIndex !== null ? letters[bankIndex] : ''}
            </ThemedText>
          </Pressable>
        ))}
      </View>
      <View style={styles.row}>
        {letters.map((letter, i) => {
          const spent = usedIndices.has(i);
          return (
            <Pressable
              key={i}
              onPress={() => tapBankLetter(i)}
              disabled={spent || graded !== null}
              style={[
                styles.bankTile,
                { borderColor: theme.borderHairline, backgroundColor: theme.surface },
                spent && styles.bankTileSpent,
              ]}>
              <ThemedText type="word" style={[styles.letter, spent && { color: theme.textPlaceholder }]}>
                {letter}
              </ThemedText>
            </Pressable>
          );
        })}
      </View>
      {graded === null && (
        <View style={styles.actionRow}>
          <Button variant="primary" style={styles.checkButton} disabled={!isFull} onPress={handleCheck}>
            Check
          </Button>
          <Pressable
            onPress={handleHint}
            disabled={nextHintSlot === -1}
            accessibilityRole="button"
            accessibilityLabel="Reveal one letter"
            style={({ pressed }) => [
              styles.hintButton,
              { borderColor: theme.borderHairline, backgroundColor: theme.surface },
              nextHintSlot === -1 && styles.hintButtonSpent,
              pressed && styles.hintButtonPressed,
            ]}>
            <SymbolView
              name="lightbulb"
              size={20}
              tintColor={theme.accentPrimary}
              fallback={<Feather name="zap" size={20} color={theme.accentPrimary} />}
            />
          </Pressable>
        </View>
      )}
      {graded === false && (
        <View style={[styles.correctAnswerCard, { borderColor: theme.error, backgroundColor: theme.errorTint }]}>
          <ThemedText type="caption1" color="error" style={styles.correctAnswerLabel}>
            CORRECT ANSWER
          </ThemedText>
          <ThemedText type="word" color="error" style={styles.correctAnswerWord}>
            {correctAnswer}
          </ThemedText>
        </View>
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  container: {
    // flexGrow (not flex: 1) so this answer area absorbs the leftover height in ExerciseView's
    // column — which is what lets the action row pin to the bottom — without ever shrinking
    // below the tiles' own height. RN's default flexShrink is 0, so a long word overflows
    // rather than compressing its letter boxes.
    flexGrow: 1,
    gap: Space[5],
  },
  row: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    justifyContent: 'center',
    gap: Space[2],
  },
  slot: {
    width: 42,
    height: 48,
    borderWidth: 1.5,
    borderRadius: Radius.md,
    alignItems: 'center',
    justifyContent: 'center',
  },
  bankTile: {
    width: 42,
    height: 48,
    borderWidth: 1,
    borderRadius: Radius.md,
    alignItems: 'center',
    justifyContent: 'center',
  },
  bankTileSpent: {
    opacity: 0.4,
  },
  // Bottom-pinned at the same offset as ExerciseView's Next button and multi-select's Confirm,
  // so Check sits on the standard action level on every exercise view. No alignItems: the
  // default stretch makes Check match the hint tile's 48pt height exactly.
  actionRow: {
    flexDirection: 'row',
    gap: Space[3],
    marginTop: 'auto',
    marginBottom: Space[5],
  },
  checkButton: {
    flex: 1,
  },
  // Same 42pt width as slot/bankTile above, so the hint reads as one more tile in the bank's
  // visual family rather than a second call to action competing with Check.
  hintButton: {
    width: 42,
    height: 48,
    borderWidth: 1,
    borderRadius: Radius.md,
    alignItems: 'center',
    justifyContent: 'center',
  },
  hintButtonSpent: {
    opacity: 0.4,
  },
  hintButtonPressed: {
    opacity: 0.75,
  },
  letter: {
    fontSize: 20,
  },
  // Takes over the bottom slot the action row vacates on a wrong answer, rather than floating
  // under the bank with dead space beneath it. ExerciseView's auto-advance bar follows below.
  correctAnswerCard: {
    marginTop: 'auto',
    borderWidth: 1.5,
    borderRadius: Radius.md,
    paddingVertical: Space[3],
    paddingHorizontal: Space[4],
    alignItems: 'center',
    gap: Space[1],
  },
  correctAnswerLabel: {
    letterSpacing: 0.5,
  },
  correctAnswerWord: {
    fontSize: 22,
  },
});
