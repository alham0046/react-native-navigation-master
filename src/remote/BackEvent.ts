import { focusStore } from '../focusStore';
import { NavigationMaster } from '../NativeNavigationMaster';
// import { remote } from './RemoteControlManager';

export type BackHandler = () => boolean | void;

interface BackRegistration {
  id: string;
  priority: number;
  handler: BackHandler;
}

export class BackEvent {
  private handlers = new Map<string, BackRegistration[]>();

  private beforeExitHandler: BackHandler | null = null;

  // constructor(private remoteManager: RemoteControlManagerInstance) {}

  registerBackHandler(id: string, handler: BackHandler, priority = 0) {
    let ActiveRouteId = NavigationMaster.getCurrentRouteId() || null;
    if (!ActiveRouteId) {
      ActiveRouteId = 'root';
    }

    let handlers = this.handlers.get(ActiveRouteId);
    if (!handlers) {
      handlers = [];
      this.handlers.set(ActiveRouteId, handlers);
    }
    const resolvedPriority =
      priority ??
      (handlers.length ? Math.max(...handlers.map((e) => e.priority)) + 1 : 0);
    handlers.push({ id, priority: resolvedPriority, handler });
    handlers.sort((a, b) => b.priority - a.priority);
    return () => {
      this.handlers.delete(ActiveRouteId);
    };
  }

  handleBack(): boolean {
    let activeRouteId = focusStore.activeRouteId || null;
    // const activeRouteId = NavigationMaster.getCurrentRouteId() || null;
    if (!activeRouteId) {
      activeRouteId = 'root';
      // return false;
      // return this.onBeforeExit() || false;
    }

    const candidates = this.handlers.get(activeRouteId);

    if (candidates && candidates.length > 0) {
      for (const candidate of candidates) {
        if (candidate.handler()) {
          return true;
        }
      }
    }

    return focusStore.routeStack.size <= 1 ? this.onBeforeExit() : false;
  }

  // handleBack(): boolean {
  //   const activeRouteId = NavigationMaster.getCurrentRouteId() || null;
  //   if (!activeRouteId) {
  //     throw new Error("No active route");
  //   }
  //   const shouldExit = focusStore.routeStack.size <= 1;
  //   // const routeSize = focusStore.routeStack.size;
  //   // console.log('routeSize1', routeSize, this.beforeExitHandler)
  //   // if (routeSize <= 1) {
  //     // console.log('routeSize2', routeSize, this.beforeExitHandler)
  //     // return this.onBeforeExit()
  //   // }

  //   // Filter handlers matching the active route (or global handlers with routeId === null)
  //   const candidates = this.handlers.get(activeRouteId)

  //   // console.log('candidates', candidates)
  //   if (!candidates) {
  //     if (shouldExit) {
  //       return this.onBeforeExit();
  //     }
  //     return false;
  //   }

  //   for (const candidate of candidates) {
  //     if (candidate.handler()) {
  //       return true;
  //     }
  //   }

  //   if (shouldExit) {
  //     return this.onBeforeExit();
  //   }
  //   return false;
  // }

  setOnBeforeExit(handler: BackHandler) {
    this.beforeExitHandler = handler;
  }

  private onBeforeExit() {
    // console.log('exitApp1', this.beforeExitHandler)
    // this.beforeExitHandler = handler
    if (this.beforeExitHandler) {
      // console.log('exitApp2', this.beforeExitHandler)
      const handled = this.beforeExitHandler();
      if (handled) {
        return true;
      }
    }
    this.exitApp();
    return false;
  }

  private exitApp(): void {
    // console.log('exitApp3', this.beforeExitHandler)
    // this.beforeExitHandler = null
    focusStore.reset();
    // this.reset();
    NavigationMaster.exitApp();
    // RNBackHandler.exitApp();
  }

  reset() {
    this.handlers.clear();
    this.beforeExitHandler = null;
  }
}

// export type BackHandler = () => boolean | void;

// interface BackRegistration {
//   id: string;
//   routeId: string | null;
//   priority: number;
//   handler: BackHandler;
// }

// export class BackEvent {
//   private handlers = new Map<string, BackRegistration>();

//   constructor(private getActiveRouteId: () => string | null) {}

//   registerBackHandler(
//     id: string,
//     handler: BackHandler,
//     priority = 0,
//     routeId: string | null = this.getActiveRouteId()
//   ) {
//     this.handlers.set(id, { id, routeId, priority, handler });
//     return () => {
//       this.handlers.delete(id);
//     };
//   }

//   handleBack(): boolean {
//     const activeRoute = this.getActiveRouteId();

//     // Filter handlers matching the active route (or global handlers with routeId === null)
//     const candidates = Array.from(this.handlers.values())
//       .filter((h) => h.routeId === null || h.routeId === activeRoute)
//       .sort((a, b) => b.priority - a.priority);

//     for (const item of candidates) {
//       const consumed = item.handler();
//       if (consumed === true) {
//         return true;
//       }
//     }
//     return false;
//   }
// }
