// src/remote/SupportedKeys.ts
export enum KeyAction {
  DOWN = 1 << 0, // 1
  UP = 1 << 1, // 2
  LONG_DOWN = 1 << 2, // 4
  LONG_UP = 1 << 3, // 8
  REPEAT = 1 << 4, // 16
}

export enum TVKey {
  BACK = 4,
  DPAD_UP = 19,
  DPAD_DOWN = 20,
  DPAD_LEFT = 21,
  DPAD_RIGHT = 22,
  DPAD_CENTER = 23,
  ENTER = 66,
  DEL = 67,
}

export type BaseKeys = 'Left' | 'Right' | 'Up' | 'Down' | 'Enter' | 'Back';
export type LongKeys =
  'LongLeft' | 'LongRight' | 'LongUp' | 'LongDown' | 'LongEnter' | 'LongBack';
export type SupportedKeys = BaseKeys | LongKeys;
export type Keys = `${SupportedKeys}`;
