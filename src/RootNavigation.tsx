///RootNavigation.tsx

import { createContext, memo, useContext, useEffect, useRef } from 'react';
import { useFocusRouteId } from './FocusRoute';
import { focusStore } from './focusStore';
import {
  DeviceEventEmitter,
  requireNativeComponent,
  type ViewProps,
  type ViewStyle,
} from 'react-native';

export type Direction = 'UP' | 'DOWN' | 'LEFT' | 'RIGHT';

export interface RootNavigationProps extends ViewProps {
  name: string; // Section ID (e.g., "left_drawer", "top_tabs", "content_movies")
  initialActive?: Boolean;
  initialFocusItemId?: string; // Default itemId when entering this section for the first time
  leftElement?: string; // Section name to jump to when pressing LEFT at left edge
  rightElement?: string; // Section name to jump to when pressing RIGHT at right edge
  upElement?: string; // Section name to jump to when pressing UP at top edge
  downElement?: string; // Section name to jump to when pressing DOWN at bottom edge
  onFocus?: () => void;
  onBlur?: () => void;
  onSectionChange?: (
    direction: Direction,
    fromSection: string,
    toSection: string
  ) => void;
  style?: ViewStyle;
  children: React.ReactNode;
}

export interface SectionContextValue {
  routeId: string;
  sectionId: string;
}

const NativeFocusSectionView =
  requireNativeComponent<RootNavigationProps>('FocusSectionView');

const SectionContext = createContext<SectionContextValue | null>(null);

export const useSectionContext = () => {
  const ctx = useContext(SectionContext);
  if (!ctx) throw new Error('FocusableItem must be inside <RootNavigation>');
  return ctx;
};

function RootNavigation({
  name,
  initialActive,
  initialFocusItemId,
  leftElement,
  rightElement,
  upElement,
  downElement,
  onFocus,
  onBlur,
  onSectionChange,
  style,
  children,
}: RootNavigationProps) {
  const routeId = useFocusRouteId();

  const callbacksRef = useRef({ onFocus, onBlur });
  callbacksRef.current = { onFocus, onBlur };

  useEffect(() => {
    return focusStore.registerSectionCallbacks(
      `${routeId}:${name}`,
      callbacksRef
    );
  }, [routeId, name]);

  useEffect(() => {
    if (!onSectionChange) return;
    const sub = DeviceEventEmitter.addListener(
      'onSectionBoundaryExit',
      (event) => {
        if (event.routeId === routeId && event.fromSection === name) {
          onSectionChange(event.direction, event.fromSection, event.toSection);
        }
      }
    );
    return () => sub.remove();
  }, [routeId, name, onSectionChange]);

  return (
    <NativeFocusSectionView
      name={name}
      initialActive={initialActive}
      initialFocusItemId={initialFocusItemId}
      leftElement={leftElement}
      rightElement={rightElement}
      upElement={upElement}
      downElement={downElement}
      collapsable={false}
      style={style}
    >
      <SectionContext.Provider value={{ routeId, sectionId: name }}>
        {children}
      </SectionContext.Provider>
    </NativeFocusSectionView>
  );
}

export default memo(RootNavigation);

// import React, { createContext, useContext, useLayoutEffect, useEffect, memo } from 'react';
// import { DeviceEventEmitter } from 'react-native';
// import { useFocusRouteId } from './FocusRoute';
// import { NavigationMaster } from './NativeNavigationMaster';

// // export const { NavigationMaster } = NativeModules;

// export type Direction = 'UP' | 'DOWN' | 'LEFT' | 'RIGHT';

// export interface SectionContextValue {
//   routeId: string;
//   sectionId: string;
// }

// const SectionContext = createContext<SectionContextValue | null>(null);

// export const useSectionContext = () => {
//   const ctx = useContext(SectionContext);
//   if (!ctx) throw new Error('FocusableItem must be inside <RootNavigation>');
//   return ctx;
// };

// export interface RootNavigationProps {
//   name: string; // Section ID (e.g., "left_drawer", "top_tabs", "content_movies")
//   initialFocus?: string; // Default itemId when entering this section for the first time
//   leftElement?: string; // Section name to jump to when pressing LEFT at left edge
//   rightElement?: string; // Section name to jump to when pressing RIGHT at right edge
//   upElement?: string; // Section name to jump to when pressing UP at top edge
//   downElement?: string; // Section name to jump to when pressing DOWN at bottom edge
//   onSectionChange?: (direction: Direction, fromSection: string, toSection: string) => void;
//   children: React.ReactNode;
// }

// function RootNavigation({
//   name,
//   initialFocus,
//   leftElement,
//   rightElement,
//   upElement,
//   downElement,
//   onSectionChange,
//   children,
// }: RootNavigationProps) {
//   const routeId = useFocusRouteId();

//   // Register section metadata & neighbors in Kotlin before child items mount
//   useLayoutEffect(() => {
//     console.log('registering section')
//     NavigationMaster.registerSection(routeId, name, initialFocus ?? null, leftElement ?? null, rightElement ?? null, upElement ?? null, downElement ?? null);

//     return () => {
//       NavigationMaster.unregisterSection(routeId, name);
//     };
//   }, [routeId, name, initialFocus, leftElement, rightElement, upElement, downElement]);

//   // Listen for native boundary transitions leaving this section
//   useEffect(() => {
//     if (!onSectionChange) return;

//     const sub = DeviceEventEmitter.addListener('onSectionBoundaryExit', (event) => {
//       if (event.routeId === routeId && event.fromSection === name) {
//         onSectionChange(event.direction, event.fromSection, event.toSection);
//       }
//     });

//     return () => sub.remove();
//   }, [routeId, name, onSectionChange]);

//   return (
//     <SectionContext.Provider value={{ routeId, sectionId: name }}>
//       {children}
//     </SectionContext.Provider>
//   );
// }

// export default memo(RootNavigation);

// import { View, Text } from 'react-native'
// import React from 'react'

// const TopTab = () => {
//   return (
//     <RootContainer>
//       <FocusableView><FocusableImage/></FocusableView>
//       <FocusableView><FocusableImage/></FocusableView>
//       <View></View>
//       <FocusableView><FocusableImage/></FocusableView>
//       <View></View>
//       <FocusableView><FocusableImage/></FocusableView>
//     </RootContainer>
//   )
// }

// export default TopTab

// // RootNavigation.tsx
// import React, { createContext, useContext, useLayoutEffect, useEffect } from 'react';
// import { NativeModules, DeviceEventEmitter } from 'react-native';
// import { useFocusRouteId } from './FocusRoute';

// const { NavigationMaster } = NativeModules;

// type Direction = 'UP' | 'DOWN' | 'LEFT' | 'RIGHT';

// interface SectionContextValue {
//   routeId: string;
//   sectionId: string;
// }

// const SectionContext = createContext<SectionContextValue | null>(null);

// export const useSectionContext = () => {
//   const ctx = useContext(SectionContext);
//   if (!ctx) throw new Error('FocusableItem must be inside <RootNavigation>');
//   return ctx;
// };

// interface RootNavigationProps {
//   name: string; // Section ID (e.g., "left_drawer", "top_tabs", "content_movies")
//   initialFocus?: string; // Default itemId when entering this section for the first time
//   leftElement?: string; // Section name to jump to when pressing LEFT at left edge
//   rightElement?: string; // Section name to jump to when pressing RIGHT at right edge
//   upElement?: string; // Section name to jump to when pressing UP at top edge
//   downElement?: string; // Section name to jump to when pressing DOWN at bottom edge
//   onSectionChange?: (direction: Direction, fromSection: string, toSection: string) => void;
//   children: React.ReactNode;
// }

// export function RootNavigation({
//   name,
//   initialFocus,
//   leftElement,
//   rightElement,
//   upElement,
//   downElement,
//   onSectionChange,
//   children,
// }: RootNavigationProps) {
//   const routeId = useFocusRouteId();

//   // Register section metadata & neighbors in Kotlin before child items mount
//   useLayoutEffect(() => {
//     NavigationMaster.registerSection(routeId, name, {
//       initialFocus: initialFocus ?? null,
//       left: leftElement ?? null,
//       right: rightElement ?? null,
//       up: upElement ?? null,
//       down: downElement ?? null,
//     });

//     return () => {
//       NavigationMaster.unregisterSection(routeId, name);
//     };
//   }, [routeId, name, initialFocus, leftElement, rightElement, upElement, downElement]);

//   // Listen for native boundary transitions leaving this section
//   useEffect(() => {
//     if (!onSectionChange) return;

//     const sub = DeviceEventEmitter.addListener('onSectionBoundaryExit', (event) => {
//       if (event.routeId === routeId && event.fromSection === name) {
//         onSectionChange(event.direction, event.fromSection, event.toSection);
//       }
//     });

//     return () => sub.remove();
//   }, [routeId, name, onSectionChange]);

//   return (
//     <SectionContext.Provider value={{ routeId, sectionId: name }}>
//       {children}
//     </SectionContext.Provider>
//   );
// }
