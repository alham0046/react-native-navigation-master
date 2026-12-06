///reanimatedBridge.ts
type MakeMutableFn = <T>(initial: T) => { value: T };

let makeMutableImpl: MakeMutableFn | null = null;

try {
  // Optional peer dependency: won't crash if not installed
  const reanimated = require('react-native-reanimated');
  if (typeof reanimated?.makeMutable === 'function') {
    makeMutableImpl = reanimated.makeMutable;
  }
} catch {
  makeMutableImpl = null;
}

export const hasReanimated = makeMutableImpl !== null;
export const createSharedValue = makeMutableImpl;
