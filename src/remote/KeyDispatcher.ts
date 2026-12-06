// import type { Keys, LongKeys, SupportedKeys } from './SupportedKeys';

import { focusStore } from '../focusStore';
import { NavigationMaster } from '../NativeNavigationMaster';
import type { Keys, LongKeys, SupportedKeys } from './SupportedKeys';

export type RemoteKeyEvent = {
  key: SupportedKeys;
  action: 'down' | 'up';
  repeatCount?: number;
  isLongPress?: boolean;
};

type RouteId = string;

export type KeyHandler = (event: RemoteKeyEvent) => Boolean | void;

interface KeyBinding {
  handler: KeyHandler;
  priority: number;
  enabled: boolean;
}

export class KeyDispatcher {
  // private bindings = new Map<string, KeyBinding>();
  private bindings = new Map<RouteId, Map<Keys, Map<string, KeyBinding>>>(); ///// routeId -> key -> id -> handler info ({ handler, priority, enabled })
  private activeHandlerId: string[] = [];
  // private priorityMap = new Map<RouteId, Set<number>>();

  registerKeyAction(
    id: string,
    keys: Keys | Keys[],
    handler: KeyHandler,
    priority = 0
  ) {
    let ActiveRouteId = NavigationMaster.getCurrentRouteId() || null;
    if (!ActiveRouteId) {
      ActiveRouteId = 'root';
    }

    let routeBindings = this.bindings.get(ActiveRouteId);
    if (!routeBindings) {
      routeBindings = new Map<Keys, Map<string, KeyBinding>>();
      this.bindings.set(ActiveRouteId, routeBindings);
    }

    const keyList = Array.isArray(keys) ? keys : [keys];

    for (const key of keyList) {
      let keyBindings = routeBindings.get(key);
      if (!keyBindings) {
        keyBindings = new Map<string, KeyBinding>();
        routeBindings.set(key, keyBindings);
      }

      // const resolvedPriority =
      //   priority ?? (
      //     keyBindings.size
      //       ? Math.max(...Array.from(keyBindings.values()).map(e => e.priority)) + 1
      //       : 0
      //   );
      keyBindings.set(id, { handler, priority: priority, enabled: true });

      // keyBindings.set(id, { handler, priority, enabled: true });
    }

    return () => {
      this.bindings.delete(ActiveRouteId);
    };
  }

  dispatch(event: RemoteKeyEvent) {
    let ActiveRouteId = focusStore.activeRouteId || null;
    if (!ActiveRouteId) {
      ActiveRouteId = 'root';
    }

    const routeBindings = this.bindings.get(ActiveRouteId);
    if (!routeBindings) {
      return;
    }

    const keyBindings = routeBindings.get(event.key);
    if (!keyBindings) {
      return;
    }

    for (const [id, binding] of keyBindings) {
      if (binding.enabled) {
        if (event.isLongPress) this.activeHandlerId.push(id);
        // binding.handler(event);
        if (binding.handler(event)) {
          return;
        }
      }
    }
  }

  release(longKey: LongKeys) {
    let ActiveRouteId = focusStore.activeRouteId || null;
    if (!ActiveRouteId) {
      ActiveRouteId = 'root';
    }
    const routeBindings = this.bindings.get(ActiveRouteId);
    if (!routeBindings) {
      return;
    }
    const keyBindings = routeBindings.get(longKey);
    if (!keyBindings) {
      return;
    }
    for (const id of this.activeHandlerId) {
      keyBindings.get(id)?.handler({ key: longKey, action: 'up' });
    }
    this.activeHandlerId = [];
  }

  setEnabled(id: string, enabled: boolean, key: Keys) {
    // const screen = focusStore.getCurrentScreen()
    let ActiveRouteId = NavigationMaster.getCurrentRouteId() || null;
    if (!ActiveRouteId) {
      ActiveRouteId = 'root';
    }

    const entry = this.bindings.get(ActiveRouteId)?.get(key)?.get(id);
    // const entry = this.handlers.get(screen)?.get(key)?.get(id)
    if (entry) entry.enabled = enabled;
  }

  reset() {
    this.bindings.clear();
    this.activeHandlerId = [];
  }
}

// import type { Keys, LongKeys, SupportedKeys } from "./SupportedKeys";

// export type RemoteKeyEvent = {
//   key: SupportedKeys;
//   action: 'down' | 'up';
//   repeatCount?: number;
//   isLongPress?: boolean;
// };

// export type KeyHandler = (event: RemoteKeyEvent) => void;

// interface KeyBinding {
//   id: string;
//   keys: Set<Keys>;
//   handler: KeyHandler;
// }

// export class KeyDispatcher {
//   private bindings = new Map<string, KeyBinding>();

//   registerKeyAction(id: string, keys: Keys | Keys[], handler: KeyHandler) {
//     const keyList = Array.isArray(keys) ? keys : [keys];
//     this.bindings.set(id, {
//       id,
//       keys: new Set(keyList),
//       handler,
//     });

//     return () => {
//       this.bindings.delete(id);
//     };
//   }

//   dispatch(event: RemoteKeyEvent) {
//     this.bindings.forEach((binding) => {
//       if (binding.keys.has(event.key)) {
//         binding.handler(event);
//       }
//     });
//   }

//   release(longKey: LongKeys) {
//     this.bindings.forEach((binding) => {
//       if (binding.keys.has(longKey)) {
//         binding.handler({
//           action: 'up',
//           key: longKey,
//           isLongPress: true,
//         });
//       }
//     });
//   }
// }
