import { useState } from 'react';
import { StyleSheet, View } from 'react-native';

import { Button } from '@/components/ui/button';
import { OptionButton, type OptionState } from '@/components/session/option-button';
import { Space } from '@/constants/theme';

type MultiSelectExerciseProps = {
  options: string[];
  correctAnswers: string[];
  onSubmit: (isCorrect: boolean) => void;
};

/** Toggle any number of options, then Confirm to grade the whole set at once. */
export function MultiSelectExercise({ options, correctAnswers, onSubmit }: MultiSelectExerciseProps) {
  const [selected, setSelected] = useState<Set<string>>(new Set());
  const [graded, setGraded] = useState(false);

  function toggle(option: string) {
    if (graded) return;
    setSelected((prev) => {
      const next = new Set(prev);
      if (next.has(option)) {
        next.delete(option);
      } else {
        next.add(option);
      }
      return next;
    });
  }

  function stateFor(option: string): OptionState {
    if (graded) {
      const isCorrectAnswer = correctAnswers.includes(option);
      const wasSelected = selected.has(option);
      // Distinguish "you picked this and it's right" from "this was right but you never picked
      // it" (previously both just showed 'correct', so a partial answer silently looked
      // complete — the missing picks appeared to have graded themselves in).
      if (isCorrectAnswer && wasSelected) return 'correct';
      if (isCorrectAnswer && !wasSelected) return 'missed';
      if (wasSelected) return 'wrong';
      return 'neutral';
    }
    return selected.has(option) ? 'selected' : 'neutral';
  }

  function handleConfirm() {
    const isCorrect =
      selected.size === correctAnswers.length && correctAnswers.every((answer) => selected.has(answer));
    setGraded(true);
    onSubmit(isCorrect);
  }

  return (
    <View style={styles.container}>
      <View style={styles.grid}>
        {options.map((option) => (
          <OptionButton
            key={option}
            label={option}
            state={stateFor(option)}
            disabled={graded}
            onPress={() => toggle(option)}
            style={styles.tile}
          />
        ))}
      </View>
      {!graded && (
        <Button
          variant="primary"
          style={styles.confirmButton}
          disabled={selected.size === 0}
          onPress={handleConfirm}>
          Confirm
        </Button>
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  container: {
    // flexGrow (not flex: 1) so this answer area absorbs the leftover height in ExerciseView's
    // column — which is what lets Confirm pin to the bottom — without ever shrinking below the
    // grid's own height. RN's default flexShrink is 0, so a tall grid overflows rather than
    // compressing its tiles, same as before this became a growing box.
    flexGrow: 1,
    gap: Space[5],
  },
  grid: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    gap: Space[3],
  },
  // Pinned to the bottom at the same offset as ExerciseView's Next button, so Confirm and the
  // Next that replaces it after grading sit on exactly the same level instead of Confirm riding
  // up under the grid. Keep in sync with exercise-view's nextButton/autoAdvanceBar marginBottom.
  confirmButton: {
    marginTop: 'auto',
    marginBottom: Space[5],
  },
  tile: {
    flexBasis: '46%',
    flexGrow: 1,
  },
});
