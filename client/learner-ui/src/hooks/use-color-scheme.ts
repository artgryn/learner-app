import { useColorScheme as useRNColorScheme } from 'react-native';

/**
 * RN 0.86 (SDK 57) returns 'light' | 'dark' | 'unspecified' — it no longer returns null, so the
 * old `scheme ?? 'light'` fallback never fired. Normalize here so callers get a key they can
 * index `Colors` with directly.
 */
export function useColorScheme(): 'light' | 'dark' {
  return useRNColorScheme() === 'dark' ? 'dark' : 'light';
}
