/// FocusRoute.tsx
import React, {
  createContext,
  useContext,
  useRef,
  useState,
  useLayoutEffect,
  memo,
} from 'react';
import {
  requireNativeComponent,
  findNodeHandle,
  StyleSheet,
  type ViewProps,
} from 'react-native';
import { focusStore } from './focusStore';

interface NativeFocusRouteProps extends ViewProps {
  initialSection?: string;
  initialItem?: string;
}

const NativeFocusRouteView =
  requireNativeComponent<NativeFocusRouteProps>('FocusRouteView');

const FocusRouteContext = createContext<string | null>(null);

export const useFocusRouteId = () => {
  const routeId = useContext(FocusRouteContext);
  if (!routeId) {
    throw new Error('<RootNavigation> must be rendered inside a <FocusRoute>');
  }
  return routeId;
};

export interface FocusRouteProps {
  initialSection?: string;
  initialItem?: string;
  children: React.ReactNode;
}

function FocusRoute({
  initialSection,
  initialItem,
  children,
}: FocusRouteProps) {
  // console.log('Rendering FocusRoute')
  const nativeRef = useRef(null);
  const [routeId, setRouteId] = useState<string | null>(null);

  // useEffect(() => {

  // }, [])

  useLayoutEffect(() => {
    const tag = findNodeHandle(nativeRef.current);
    let id = '';
    if (tag != null) {
      id = `route_${tag}`;
      focusStore.routeStack.add(id);
      setRouteId(id);
    }
    return () => {
      if (id) {
        focusStore.routeStack.delete(id);
      }
    };
  }, []);

  return (
    <NativeFocusRouteView
      ref={nativeRef}
      style={styles.container}
      initialSection={initialSection}
      initialItem={initialItem}
      collapsable={false} // CRITICAL: Prevents Android view flattening from stripping this ViewGroup
    >
      {routeId ? (
        <FocusRouteContext.Provider value={routeId}>
          {children}
        </FocusRouteContext.Provider>
      ) : null}
    </NativeFocusRouteView>
  );
}

export default memo(FocusRoute);

const styles = StyleSheet.create({
  container: {
    flex: 1,
  },
});

// // FocusRoute.tsx
// import React, { createContext, useContext, useLayoutEffect } from 'react';
// import { NativeModules } from 'react-native';
// import { useRoute, useNavigation } from '@react-navigation/native';

// const { NavigationMaster } = NativeModules;

// interface RouteContextValue {
//   routeId: string;
// }

// const FocusRouteContext = createContext<RouteContextValue | null>(null);

// export const useFocusRouteId = () => {
//   const ctx = useContext(FocusRouteContext);
//   if (!ctx) throw new Error('RootNavigation must be wrapped inside <FocusRoute>');
//   return ctx.routeId;
// };

// interface FocusRouteProps {
//   initialSection?: string;
//   initialItem?: string;
//   children: React.ReactNode;
// }

// export function FocusRoute({ initialSection, initialItem, children }: FocusRouteProps) {
//   const route = useRoute();
//   const navigation = useNavigation();
//   const routeId = route.key; // Unique per stack instance

//   useLayoutEffect(() => {
//     // 1. Push route synchronously before child sections mount
//     NavigationMaster.pushRoute(routeId, initialSection ?? null, initialItem ?? null);

//     // 2. Pop route immediately when screen is removed from stack
//     const unsubscribe = navigation.addListener('beforeRemove', () => {
//       NavigationMaster.popRoute(routeId);
//     });

//     return () => {
//       unsubscribe();
//       // Fallback cleanup if unmounted without beforeRemove
//       NavigationMaster.popRoute(routeId);
//     };
//   }, [routeId]);

//   return (
//     <FocusRouteContext.Provider value={{ routeId }}>
//       {children}
//     </FocusRouteContext.Provider>
//   );
// }
