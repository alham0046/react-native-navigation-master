///focusStore.ts
import { DeviceEventEmitter } from 'react-native';
import { useCallback, useSyncExternalStore, useContext } from 'react';
import { createSharedValue, hasReanimated } from './reanimatedBridge';
import { useSectionContext } from './RootNavigation';
import { NavigationMaster, type NextElement } from './NativeNavigationMaster';
import { remoteControlManager } from './remote/RemoteControlManager';
import { ItemContext } from './FocusableView';
// import { useItemId } from './FocusableView';
export type FocusStateValue = 0 | 1 | 2;

interface FocusChangeEvent {
  routeId: string;
  activeSectionId: string | null;
  activeItemId: string | null;
  previousSectionId: string | null;
  previousItemId: string | null;
}

type CallbackRef = {
  current: {
    onPress?: () => void;
    onLongPress?: () => void;
    onFocus?: () => void;
    onBlur?: () => void;
    onNativeFocus?: () => void;
    onNativeBlur?: () => void;
  };
};

type SectionCallbackRef = {
  current: {
    onFocus?: () => void;
    onBlur?: () => void;
  };
};

class FocusStore {
  public activeRouteId: string | null = null;
  private activeSectionId: string | null = null;
  private activeItemId: string | null = null;
  private sectionMemory = new Map<string, string>();

  public routeStack = new Set<string>();

  private pendingInitialFocusKey: string | null = null;

  private itemListeners = new Map<string, Set<() => void>>();
  private itemCallbacks = new Map<string, CallbackRef>();

  private sectionCallbacks = new Map<string, SectionCallbackRef>();
  private pendingInitialSectionKey: string | null = null;
  // Lazy Reanimated SharedValues: 0 = idle, 1 = focused, 2 = remembered
  private sharedStates = new Map<string, { value: FocusStateValue }>();

  constructor() {
    DeviceEventEmitter.addListener('onFocusChange', (event) => {
      this.focusNative(event);
    });

    DeviceEventEmitter.addListener('onSectionFocusChange', (event) => {
      this.sectionFocusChange(event);
    });

    DeviceEventEmitter.addListener(
      'onItemPress',
      ({ routeId, sectionId, itemId }) => {
        this.itemCallbacks
          .get(`${routeId}:${sectionId}:${itemId}`)
          ?.current.onPress?.();
      }
    );

    DeviceEventEmitter.addListener(
      'onItemLongPress',
      ({ routeId, sectionId, itemId }) => {
        this.itemCallbacks
          .get(`${routeId}:${sectionId}:${itemId}`)
          ?.current.onLongPress?.();
      }
    );

    DeviceEventEmitter.addListener('RandomEvent', (event) => {
      console.log('RandomEvent', event);
    });
  }

  private focusNative(event: FocusChangeEvent) {
    const {
      routeId,
      activeSectionId,
      activeItemId,
      previousSectionId,
      previousItemId,
    } = event;
    const prevRouteId = this.activeRouteId;
    const prevKey =
      prevRouteId && previousSectionId && previousItemId
        ? `${prevRouteId}:${previousSectionId}:${previousItemId}`
        : null;
    const nextKey =
      activeSectionId && activeItemId
        ? `${routeId}:${activeSectionId}:${activeItemId}`
        : null;

    // const oldRememberedId = activeSectionId
    //   ? this.sectionMemory.get(`${routeId}:${activeSectionId}`)
    //   : undefined;

    this.activeRouteId = routeId;
    this.activeSectionId = activeSectionId;
    this.activeItemId = activeItemId;

    if (activeSectionId && activeItemId) {
      this.sectionMemory.set(`${routeId}:${activeSectionId}`, activeItemId);
    }

    // Fire imperative onBlur / onFocus callbacks without re-rendering
    if (prevKey && prevKey !== nextKey) {
      // this.itemCallbacks.get(prevKey)?.current.onBlur?.();
      const prevCallbacks = this.itemCallbacks.get(prevKey)?.current;
      prevCallbacks?.onBlur?.();
      prevCallbacks?.onNativeBlur?.();
      const sv = this.sharedStates.get(prevKey);
      this.itemListeners.get(prevKey)?.forEach((fn) => fn());
      if (sv) {
        const isSameSection = activeSectionId === previousSectionId;
        sv.value = isSameSection ? 0 : 2;
      }
    }
    if (nextKey && prevKey !== nextKey) {
      const nextCallbacks = this.itemCallbacks.get(nextKey);
      if (nextCallbacks) {
        nextCallbacks.current.onFocus?.();
        nextCallbacks.current.onNativeFocus?.();
        this.itemListeners.get(nextKey)?.forEach((fn) => fn());
        const sv = this.sharedStates.get(nextKey);
        if (sv) sv.value = 1;
        this.pendingInitialFocusKey = null;
      } else {
        // Item mounted natively and received initial focus slightly before JS useEffect ran
        this.pendingInitialFocusKey = nextKey;
      }
    }

    // // Sync only affected items (Reanimated SharedValue + useSyncExternalStore)
    // const affected = new Set<string>();
    // if (prevKey) affected.add(prevKey);
    // if (nextKey) affected.add(nextKey);
    // if (activeSectionId && oldRememberedId) {
    //   affected.add(`${routeId}:${activeSectionId}:${oldRememberedId}`);
    // }

    // affected.forEach((key) => this.syncKey(key));
  }

  // private syncKey(key: string) {
  //   const [r, s, i] = key.split(':');
  //   if (!r || !s || !i) return;
  //   const mask = this.getItemMask(r, s, i);
  //   const sv = this.sharedStates.get(key);
  //   if (sv) sv.value = mask;
  //   this.itemListeners.get(key)?.forEach((fn) => fn());
  // }

  private sectionFocusChange(event: FocusChangeEvent) {
    const { routeId, activeSectionId, previousSectionId } = event;
    const prevKey = previousSectionId
      ? `${routeId}:${previousSectionId}`
      : null;
    const nextKey = activeSectionId ? `${routeId}:${activeSectionId}` : null;

    if (prevKey && prevKey !== nextKey) {
      this.sectionCallbacks.get(prevKey)?.current.onBlur?.();
    }

    if (nextKey && prevKey !== nextKey) {
      const nextCb = this.sectionCallbacks.get(nextKey);
      if (nextCb) {
        nextCb.current.onFocus?.();
        this.pendingInitialSectionKey = null;
      } else {
        // Section focused natively before JS useEffect attached callbacks
        this.pendingInitialSectionKey = nextKey;
      }
    }
  }

  registerCallbacks(key: string, ref: CallbackRef) {
    this.itemCallbacks.set(key, ref);
    if (this.pendingInitialFocusKey === key) {
      this.pendingInitialFocusKey = null;
      ref.current.onFocus?.();
      ref.current.onNativeFocus?.();
      this.itemListeners.get(key)?.forEach((fn) => fn());
      const sv = this.sharedStates.get(key);
      if (sv) sv.value = 1;
      NavigationMaster.onNativeItemFocused(
        this.activeRouteId,
        this.activeSectionId,
        this.activeItemId
      );
    }
    return () => {
      this.itemCallbacks.delete(key);
      if (!this.itemListeners.has(key)) {
        this.sharedStates.delete(key);
      }
      // this.itemCallbacks.delete(key);
    };
  }

  registerSectionCallbacks(key: string, ref: SectionCallbackRef) {
    this.sectionCallbacks.set(key, ref);

    if (this.pendingInitialSectionKey === key) {
      this.pendingInitialSectionKey = null;
      ref.current.onFocus?.();
    }

    return () => {
      this.sectionCallbacks.delete(key);
    };
  }

  getOrCreateSharedState(routeId: string, sectionId: string, itemId: string) {
    if (!hasReanimated || !createSharedValue) {
      throw new Error('react-native-reanimated is not installed.');
    }
    const key = `${routeId}:${sectionId}:${itemId}`;
    let sv = this.sharedStates.get(key);
    if (!sv) {
      sv = createSharedValue(this.getItemState(routeId, sectionId, itemId));
      this.sharedStates.set(key, sv);
    }
    return sv;
  }

  addItemEventListener(
    key: string,
    event: 'focus' | 'blur',
    listener: () => void
  ): () => void {
    const ref = this.itemCallbacks.get(key);
    if (!ref) return () => {};

    if (event === 'focus') {
      ref.current.onNativeFocus = listener;
      if (
        `${this.activeRouteId}:${this.activeSectionId}:${this.activeItemId}` ===
        key
      ) {
        listener();
      }
      return () => {
        if (ref.current.onNativeFocus === listener) {
          ref.current.onNativeFocus = undefined;
        }
      };
    } else {
      ref.current.onNativeBlur = listener;
      return () => {
        if (ref.current.onNativeBlur === listener) {
          ref.current.onNativeBlur = undefined;
        }
      };
    }
  }

  subscribeItem(key: string, fn: () => void) {
    let set = this.itemListeners.get(key);
    if (!set) {
      set = new Set();
      this.itemListeners.set(key, set);
    }
    set.add(fn);
    return () => {
      set?.delete(fn);
      if (set?.size === 0) this.itemListeners.delete(key);
    };
  }

  // getItemMask(routeId: string, sectionId: string, itemId: string): FocusStateValue {
  //   const isRouteActive = this.activeRouteId === routeId;
  //   const isFocused =
  //     isRouteActive &&
  //     this.activeSectionId === sectionId &&
  //     this.activeItemId === itemId;
  //   const isRemembered =
  //     isRouteActive &&
  //     this.sectionMemory.get(`${routeId}:${sectionId}`) === itemId;
  //   return ((isFocused ? 1 : 0) | (isRemembered ? 2 : 0)) as FocusStateValue;
  // }

  // Returns 0 = idle, 1 = focused, 2 = remembered (consistent with SharedValue transitions)
  getItemState(
    routeId: string,
    sectionId: string,
    itemId: string
  ): FocusStateValue {
    if (this.activeItemId === itemId) {
      return 1;
    } else if (this.sectionMemory.get(`${routeId}:${sectionId}`) === itemId) {
      return 2;
    }
    return 0;
  }

  reset(): void {
    remoteControlManager.reset();
    this.routeStack.clear();
    this.activeRouteId = null;
    this.activeSectionId = null;
    this.activeItemId = null;
    this.pendingInitialFocusKey = null;
    this.pendingInitialSectionKey = null;
    this.sectionCallbacks.clear();
    this.itemCallbacks.clear();
    this.itemListeners.clear();
    this.sharedStates.clear();
    this.sectionMemory.clear();
  }
}

export const focusStore = new FocusStore();

/**
 * 1. Reactive React hook (for text/icon swaps or apps without Reanimated)
 */
export function useIsItemFocused(itemId?: string) {
  const { routeId, sectionId } = useSectionContext();
  const contextItemId = useContext(ItemContext);
  const resolvedItemId = itemId ?? contextItemId;

  if (!resolvedItemId) {
    throw new Error(
      'useIsItemFocused() must be called inside <FocusableItem> or receive an itemId.'
    );
  }

  const key = `${routeId}:${sectionId}:${resolvedItemId}`;

  const subscribe = useCallback(
    (cb: () => void) => focusStore.subscribeItem(key, cb),
    [key]
  );

  return useSyncExternalStore(subscribe, () =>
    focusStore.getItemState(routeId, sectionId, resolvedItemId)
  );
}

export const FocusManager = {
  setNextSection: (nextElement: NextElement) => {
    NavigationMaster.setNextSection(nextElement);
  },
  restoreFocus: () => {
    //// dynamically focuses the item if any of its child takes the focus. Usefull with textinput onblur. dont do onblur. do this istead
    NavigationMaster.restoreFocus();
  },
  addEventListener: (
    key: string,
    event: 'focus' | 'blur',
    listener: () => void
  ) => focusStore.addItemEventListener(key, event, listener),
};

/**
 * 2. Optional Reanimated SharedValue hook (0 React re-renders on focus change!)
 * Returns a SharedValue<number> bitmask: (mask & 1) === 1 is focused, (mask & 2) === 2 is remembered
 */
// export function useItemFocusSharedValue(itemId: string) {
//   const { routeId, sectionId } = useSectionContext();
//   return focusStore.getOrCreateSharedState(routeId, sectionId, itemId);
// }

// ///focusStore.ts
// import { DeviceEventEmitter } from 'react-native';
// import { useSyncExternalStore } from 'react';
// import { createSharedValue, hasReanimated } from './reanimatedBridge';
// import { useSectionContext } from './RootNavigation';
// import { NavigationMaster } from './NativeNavigationMaster';
// import { remoteControlManager } from './remote/RemoteControlManager';

// interface FocusChangeEvent {
//   routeId: string;
//   activeSectionId: string | null;
//   activeItemId: string | null;
//   previousSectionId: string | null;
//   previousItemId: string | null;
// }

// type CallbackRef = {
//   current: {
//     onPress?: () => void;
//     onLongPress?: () => void;
//     onFocus?: () => void;
//     onBlur?: () => void;
//   };
// };

// type SectionCallbackRef = {
//   current: {
//     onFocus?: () => void;
//     onBlur?: () => void;
//   };
// };

// class FocusStore {
//   public activeRouteId: string | null = null;
//   private activeSectionId: string | null = null;
//   private activeItemId: string | null = null;
//   private sectionMemory = new Map<string, string>();

//   public routeStack = new Set<string>();

//   private pendingInitialFocusKey: string | null = null;

//   private itemListeners = new Map<string, Set<() => void>>();
//   private itemCallbacks = new Map<string, CallbackRef>();

//   private sectionCallbacks = new Map<string, SectionCallbackRef>();
//   private pendingInitialSectionKey: string | null = null;
//   // Lazy Reanimated SharedValues: 0 = idle, 1 = focused, 2 = remembered
//   private sharedStates = new Map<string, { value: number }>();

//   constructor() {
//     DeviceEventEmitter.addListener('onFocusChange', (event) => {
//       this.focusNative(event);
//     });

//     DeviceEventEmitter.addListener('onSectionFocusChange', (event) => {
//       this.sectionFocusChange(event);
//     });

//     DeviceEventEmitter.addListener(
//       'onItemPress',
//       ({ routeId, sectionId, itemId }) => {
//         this.itemCallbacks
//           .get(`${routeId}:${sectionId}:${itemId}`)
//           ?.current.onPress?.();
//       }
//     );

//     DeviceEventEmitter.addListener(
//       'onItemLongPress',
//       ({ routeId, sectionId, itemId }) => {
//         this.itemCallbacks
//           .get(`${routeId}:${sectionId}:${itemId}`)
//           ?.current.onLongPress?.();
//       }
//     );

//     DeviceEventEmitter.addListener('RandomEvent', (event) => {
//       console.log('RandomEvent', event);
//     });
//   }

//   private focusNative(event: FocusChangeEvent) {
//     const {
//       routeId,
//       activeSectionId,
//       activeItemId,
//       previousSectionId,
//       previousItemId,
//     } = event;
//     const prevRouteId = this.activeRouteId;
//     const prevKey =
//       prevRouteId && previousSectionId && previousItemId
//         ? `${prevRouteId}:${previousSectionId}:${previousItemId}`
//         : null;
//     const nextKey =
//       activeSectionId && activeItemId
//         ? `${routeId}:${activeSectionId}:${activeItemId}`
//         : null;

//     // if (isInitialFocused) {
//     //     this.initialFocusedKey = nextKey;
//     // }

//     const oldRememberedId = activeSectionId
//       ? this.sectionMemory.get(`${routeId}:${activeSectionId}`)
//       : undefined;

//     this.activeRouteId = routeId;
//     this.activeSectionId = activeSectionId;
//     this.activeItemId = activeItemId;

//     if (activeSectionId && activeItemId) {
//       this.sectionMemory.set(`${routeId}:${activeSectionId}`, activeItemId);
//     }

//     // Fire imperative onBlur / onFocus callbacks without re-rendering
//     if (prevKey && prevKey !== nextKey) {
//       this.itemCallbacks.get(prevKey)?.current.onBlur?.();
//     }
//     // if (nextKey && prevKey !== nextKey) {
//     //     this.itemCallbacks.get(nextKey)?.current.onFocus?.();
//     // }
//     if (nextKey && prevKey !== nextKey) {
//       const nextCallbacks = this.itemCallbacks.get(nextKey);
//       if (nextCallbacks) {
//         nextCallbacks.current.onFocus?.();
//         this.pendingInitialFocusKey = null;
//       } else {
//         // Item mounted natively and received initial focus slightly before JS useEffect ran
//         this.pendingInitialFocusKey = nextKey;
//       }
//     }

//     // Sync only affected items (Reanimated SharedValue + useSyncExternalStore)
//     const affected = new Set<string>();
//     if (prevKey) affected.add(prevKey);
//     if (nextKey) affected.add(nextKey);
//     if (activeSectionId && oldRememberedId) {
//       affected.add(`${routeId}:${activeSectionId}:${oldRememberedId}`);
//     }

//     affected.forEach((key) => this.syncKey(key));
//   }

//   private syncKey(key: string) {
//     const [r, s, i] = key.split(':');
//     if (!r || !s || !i) return;
//     const mask = this.getItemMask(r, s, i);
//     const sv = this.sharedStates.get(key);
//     if (sv) sv.value = mask;
//     this.itemListeners.get(key)?.forEach((fn) => fn());
//   }

//   private sectionFocusChange(event: FocusChangeEvent) {
//     const { routeId, activeSectionId, previousSectionId } = event;
//     const prevKey = previousSectionId
//       ? `${routeId}:${previousSectionId}`
//       : null;
//     const nextKey = activeSectionId ? `${routeId}:${activeSectionId}` : null;

//     if (prevKey && prevKey !== nextKey) {
//       this.sectionCallbacks.get(prevKey)?.current.onBlur?.();
//     }

//     if (nextKey && prevKey !== nextKey) {
//       const nextCb = this.sectionCallbacks.get(nextKey);
//       if (nextCb) {
//         nextCb.current.onFocus?.();
//         this.pendingInitialSectionKey = null;
//       } else {
//         // Section focused natively before JS useEffect attached callbacks
//         this.pendingInitialSectionKey = nextKey;
//       }
//     }
//     // const { routeId, activeSectionId, previousSectionId } = event;
//     // const prevKey = previousSectionId ? `${routeId}:${previousSectionId}` : null;
//     // const nextKey = activeSectionId ? `${routeId}:${activeSectionId}` : null;
//     // if (prevKey && prevKey !== nextKey) {
//     //     this.itemCallbacks.get(prevKey)?.current.onBlur?.();
//     // }
//     // if (nextKey && prevKey !== nextKey) {
//     //     this.itemCallbacks.get(nextKey)?.current.onFocus?.();
//     // }
//   }

//   registerCallbacks(key: string, ref: CallbackRef) {
//     this.itemCallbacks.set(key, ref);
//     if (this.pendingInitialFocusKey === key) {
//       this.pendingInitialFocusKey = null;
//       ref.current.onFocus?.();
//       NavigationMaster.onNativeItemFocused(
//         this.activeRouteId,
//         this.activeSectionId,
//         this.activeItemId
//       );
//     }
//     return () => {
//       this.itemCallbacks.delete(key);
//       if (!this.itemListeners.has(key)) {
//         this.sharedStates.delete(key);
//       }
//       // this.itemCallbacks.delete(key);
//     };
//   }

//   registerSectionCallbacks(key: string, ref: SectionCallbackRef) {
//     this.sectionCallbacks.set(key, ref);

//     if (this.pendingInitialSectionKey === key) {
//       this.pendingInitialSectionKey = null;
//       ref.current.onFocus?.();
//     }

//     return () => {
//       this.sectionCallbacks.delete(key);
//     };
//   }

//   getOrCreateSharedState(routeId: string, sectionId: string, itemId: string) {
//     if (!hasReanimated || !createSharedValue) {
//       throw new Error('react-native-reanimated is not installed.');
//     }
//     const key = `${routeId}:${sectionId}:${itemId}`;
//     let sv = this.sharedStates.get(key);
//     if (!sv) {
//       sv = createSharedValue(this.getItemMask(routeId, sectionId, itemId));
//       this.sharedStates.set(key, sv);
//     }
//     return sv;
//   }

//   subscribeItem(key: string, fn: () => void) {
//     let set = this.itemListeners.get(key);
//     if (!set) {
//       set = new Set();
//       this.itemListeners.set(key, set);
//     }
//     set.add(fn);
//     return () => {
//       set?.delete(fn);
//       if (set?.size === 0) this.itemListeners.delete(key);
//     };
//   }

//   getItemMask(routeId: string, sectionId: string, itemId: string): number {
//     const isRouteActive = this.activeRouteId === routeId;
//     const isFocused =
//       isRouteActive &&
//       this.activeSectionId === sectionId &&
//       this.activeItemId === itemId;
//     const isRemembered =
//       isRouteActive &&
//       this.sectionMemory.get(`${routeId}:${sectionId}`) === itemId;
//     return (isFocused ? 1 : 0) | (isRemembered ? 2 : 0);
//   }

//   reset(): void {
//     remoteControlManager.reset();
//     this.routeStack.clear();
//     this.activeRouteId = null;
//     this.activeSectionId = null;
//     this.activeItemId = null;
//     this.pendingInitialFocusKey = null;
//     this.pendingInitialSectionKey = null;
//     this.sectionCallbacks.clear();
//     this.itemCallbacks.clear();
//     this.itemListeners.clear();
//     this.sharedStates.clear();
//     this.sectionMemory.clear();
//   }
// }

// export const focusStore = new FocusStore();

// /**
//  * 1. Reactive React hook (for text/icon swaps or apps without Reanimated)
//  */
// export function useIsItemFocused(itemId: string) {
//   const { routeId, sectionId } = useSectionContext();
//   const key = `${routeId}:${sectionId}:${itemId}`;

//   const mask = useSyncExternalStore(
//     (cb) => focusStore.subscribeItem(key, cb),
//     () => focusStore.getItemMask(routeId, sectionId, itemId)
//   );

//   return {
//     isFocused: (mask & 1) === 1,
//     isSectionRemembered: (mask & 2) === 2,
//   };
// }

// /**
//  * 2. Optional Reanimated SharedValue hook (0 React re-renders on focus change!)
//  * Returns a SharedValue<number> bitmask: (mask & 1) === 1 is focused, (mask & 2) === 2 is remembered
//  */
// export function useItemFocusSharedValue(itemId: string) {
//   const { routeId, sectionId } = useSectionContext();
//   return focusStore.getOrCreateSharedState(routeId, sectionId, itemId);
// }

// import { DeviceEventEmitter } from 'react-native';
// import { useSyncExternalStore } from 'react';
// import { createSharedValue, hasReanimated } from './reanimatedBridge';
// import { useSectionContext } from './RootNavigation';

// type CallbackRef = {
//     current: {
//         onPress?: () => void;
//         onFocus?: () => void;
//         onBlur?: () => void;
//     };
// };

// class FocusStore {
//     private activeRouteId: string | null = null;
//     private activeSectionId: string | null = null;
//     private activeItemId: string | null = null;
//     private sectionMemory = new Map<string, string>();

//     private itemListeners = new Map<string, Set<() => void>>();
//     private itemCallbacks = new Map<string, CallbackRef>();
//     // Lazy Reanimated SharedValues: 0 = idle, 1 = focused, 2 = remembered
//     private sharedStates = new Map<string, { value: number }>();

//     constructor() {
//         DeviceEventEmitter.addListener('onFocusChange', (event) => {
//             const { routeId, activeSectionId, activeItemId, previousSectionId, previousItemId } = event;
//             const prevRouteId = this.activeRouteId;
//             const prevKey =
//                 prevRouteId && previousSectionId && previousItemId
//                     ? `${prevRouteId}:${previousSectionId}:${previousItemId}`
//                     : null;
//             const nextKey =
//                 activeSectionId && activeItemId
//                     ? `${routeId}:${activeSectionId}:${activeItemId}`
//                     : null;

//             const oldRememberedId = activeSectionId
//                 ? this.sectionMemory.get(`${routeId}:${activeSectionId}`)
//                 : undefined;

//             this.activeRouteId = routeId;
//             this.activeSectionId = activeSectionId;
//             this.activeItemId = activeItemId;

//             if (activeSectionId && activeItemId) {
//                 this.sectionMemory.set(`${routeId}:${activeSectionId}`, activeItemId);
//             }

//             // Fire imperative onBlur / onFocus callbacks without re-rendering
//             if (prevKey && prevKey !== nextKey) {
//                 this.itemCallbacks.get(prevKey)?.current.onBlur?.();
//             }
//             if (nextKey && prevKey !== nextKey) {
//                 this.itemCallbacks.get(nextKey)?.current.onFocus?.();
//             }

//             // Sync only affected items (Reanimated SharedValue + useSyncExternalStore)
//             const affected = new Set<string>();
//             if (prevKey) affected.add(prevKey);
//             if (nextKey) affected.add(nextKey);
//             if (activeSectionId && oldRememberedId) {
//                 affected.add(`${routeId}:${activeSectionId}:${oldRememberedId}`);
//             }

//             affected.forEach((key) => {
//                 const [r, s, i] = key.split(':');
//                 const mask = this.getItemMask(r, s, i);
//                 const sv = this.sharedStates.get(key);
//                 if (sv) sv.value = mask; // Zero-rerender UI thread update!
//                 this.itemListeners.get(key)?.forEach((fn) => fn());
//             });
//         });

//         DeviceEventEmitter.addListener('onItemPress', ({ routeId, sectionId, itemId }) => {
//             this.itemCallbacks.get(`${routeId}:${sectionId}:${itemId}`)?.current.onPress?.();
//         });
//     }

//     registerCallbacks(key: string, ref: CallbackRef) {
//         this.itemCallbacks.set(key, ref);
//         return () => {
//             this.itemCallbacks.delete(key);
//         };
//     }

//     getOrCreateSharedState(routeId: string, sectionId: string, itemId: string) {
//         if (!hasReanimated || !createSharedValue) {
//             throw new Error('react-native-reanimated is not installed.');
//         }
//         const key = `${routeId}:${sectionId}:${itemId}`;
//         let sv = this.sharedStates.get(key);
//         if (!sv) {
//             sv = createSharedValue(this.getItemMask(routeId, sectionId, itemId));
//             this.sharedStates.set(key, sv);
//         }
//         return sv;
//     }

//     // Inside FocusStore (focusStore.ts)
//     registerItemRef(key: string, ref: React.RefObject<View>) {
//         this.itemRefs.set(key, ref);

//         // Fulfill deferred focus if this item mounted asynchronously after a route/section transition
//         if (this.pendingFocusKey === key) {
//             this.pendingFocusKey = null;
//             requestAnimationFrame(() => ref.current?.focus?.());
//         }

//         return () => {
//             // Only delete if another recycled cell hasn't already overwritten this key
//             if (this.itemRefs.get(key) === ref) {
//                 this.itemRefs.delete(key);
//             }
//             // Free Reanimated SharedValue once the virtualized item unmounts
//             if (!this.itemListeners.has(key)) {
//                 this.sharedStates.delete(key);
//             }
//         };
//     }

//     subscribeItem(key: string, fn: () => void) {
//         let set = this.itemListeners.get(key);
//         if (!set) {
//             set = new Set();
//             this.itemListeners.set(key, set);
//         }
//         set.add(fn);
//         return () => {
//             set?.delete(fn);
//             if (set?.size === 0) this.itemListeners.delete(key);
//         };
//     }

//     getItemMask(routeId: string, sectionId: string, itemId: string): number {
//         const isRouteActive = this.activeRouteId === routeId;
//         const isFocused =
//             isRouteActive && this.activeSectionId === sectionId && this.activeItemId === itemId;
//         const isRemembered =
//             isRouteActive && this.sectionMemory.get(`${routeId}:${sectionId}`) === itemId;
//         return (isFocused ? 1 : 0) | (isRemembered ? 2 : 0);
//     }
// }

// export const focusStore = new FocusStore();

// /**
//  * 1. Reactive React hook (for text/icon swaps or apps without Reanimated)
//  */
// export function useIsItemFocused(itemId: string) {
//     const { routeId, sectionId } = useSectionContext();
//     const key = `${routeId}:${sectionId}:${itemId}`;

//     const mask = useSyncExternalStore(
//         (cb) => focusStore.subscribeItem(key, cb),
//         () => focusStore.getItemMask(routeId, sectionId, itemId)
//     );

//     return {
//         isFocused: (mask & 1) === 1,
//         isSectionRemembered: (mask & 2) === 2,
//     };
// }

// /**
//  * 2. Optional Reanimated SharedValue hook (0 React re-renders on focus change!)
//  * Returns a SharedValue<number> bitmask: (mask & 1) === 1 is focused, (mask & 2) === 2 is remembered
//  */
// export function useItemFocusSharedValue(itemId: string) {
//     const { routeId, sectionId } = useSectionContext();
//     return focusStore.getOrCreateSharedState(routeId, sectionId, itemId);
// }
