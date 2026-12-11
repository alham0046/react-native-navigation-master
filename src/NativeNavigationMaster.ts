// import { TurboModuleRegistry, type TurboModule } from 'react-native';

// export interface Spec extends TurboModule {
//   multiply(a: number, b: number): number;
// }

// export default TurboModuleRegistry.getEnforcing<Spec>('NavigationMaster');

import { NativeModules } from 'react-native';
import type { KeyAction } from './remote/SupportedKeys';

export type NextElement = {
  nextLeft?: string | null;
  nextRight?: string | null;
  nextUp?: string | null;
  nextDown?: string | null;
};

export interface NavigationMasterSpec {
  pushRoute(
    routeId: string,
    initialSectionId: string | null,
    initialItemId: string | null
  ): void;
  popRoute(routeId: string | null): void;
  // getActiveRouteId(): string | null;
  getCurrentRouteId(): string | null;
  registerSection(
    routeId: string,
    sectionId: string,
    initialFocus: string | null,
    left: string | null,
    right: string | null,
    up: string | null,
    down: string | null
  ): void;
  unregisterSection(routeId: string, sectionId: string): void;
  onNativeItemFocused(
    routeId: string | null,
    sectionId: string | null,
    itemId: string | null
  ): void;
  setFocus(routeId: string, sectionId: string, itemId: string): void;
  focusSection(routeId: string, targetSectionId: string): void;
  setNextSection(nextElement: NextElement): void;
  goBack(): void;
  suppressAction(actionMask: KeyAction): void;
  suppressKeyAction(keyCode: number, actionMask: number): void;
  unsuppressKeyAction(keyCode: number, actionMask: number): void;
  unsuppressAction(actionMask: KeyAction): void;
  restoreFocus(): void;
  clearAllSuppression(): void;
  lockNavigation(): void;
  unlockNavigation(): void;
  exitApp(): void;
}

// export interface NavigationMasterSpec {
//   // ... existing methods ...
//   lockNavigation(): void;
//   unlockNavigation(): void;
// }

const NativeModule = NativeModules.NavigationMaster as
  NavigationMasterSpec | undefined;

if (!NativeModule) {
  throw new Error(
    "The package 'react-native-navigation-master' doesn't seem to be linked. Rebuild the Android app."
  );
}

export const NavigationMaster: NavigationMasterSpec = NativeModule;
