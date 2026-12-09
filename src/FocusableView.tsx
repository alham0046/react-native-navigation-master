///FocusableView.tsx
import React, {
  useRef,
  memo,
  useContext,
  createContext,
  useId,
  useEffect,
} from 'react';
import { requireNativeComponent, type ViewProps } from 'react-native';
import { useSectionContext } from './RootNavigation';
import { focusStore } from './focusStore';

interface NativeFocusItemProps extends ViewProps {
  routeId: string;
  sectionId: string;
  itemId: string;
  disabled?: boolean;
}

export interface ItemContextValue {
  routeId: string;
  sectionId: string;
  itemId: string;
}

const NativeFocusItemView =
  requireNativeComponent<NativeFocusItemProps>('FocusItemView');

// const ItemContext = createContext<ItemContextValue | null>(null);
export const ItemContext = createContext<string | null>(null);

export const useItemId = () => {
  const ctx = useContext(ItemContext);
  if (!ctx) throw new Error('FocusableItem must be inside <RootNavigation>');
  return ctx;
  // return hasReanimated ? focusStore.getOrCreateSharedState(ctx.routeId, ctx.sectionId, ctx.itemId) : null
};

export interface FocusableViewProps extends ViewProps {
  itemId?: string;
  disabled?: boolean;
  onPress?: () => void;
  onLongPress?: () => void;
  onFocus?: () => void;
  onBlur?: () => void;
  children: React.ReactNode;
}

function FocusableView({
  itemId,
  disabled = false,
  onPress,
  onLongPress,
  onFocus,
  onBlur,
  children,
  ...rest
}: FocusableViewProps) {
  const { routeId, sectionId } = useSectionContext();
  const autoId = useId();
  const resolvedId = itemId ?? autoId;

  // Keep latest callbacks without triggering re-renders or native prop updates
  const callbacksRef = useRef({ onPress, onFocus, onBlur, onLongPress });
  callbacksRef.current = { onPress, onFocus, onBlur, onLongPress };

  useEffect(() => {
    return focusStore.registerCallbacks(
      `${routeId}:${sectionId}:${resolvedId}`,
      callbacksRef
    );
  }, [routeId, sectionId, resolvedId]);

  // const itemContext = useRef<{ itemId: string, routeId: string, sectionId: string, sharedValue: { value: number } | null } | null>(null)

  // if (itemContext.current === null) {
  //   focusStore.registerCallbacks(`${routeId}:${sectionId}:${resolvedId}`, callbacksRef);
  //   itemContext.current = { itemId: resolvedId, routeId, sectionId, sharedValue: hasReanimated ? focusStore.getOrCreateSharedState(routeId, sectionId, resolvedId) : null }
  // }

  return (
    <ItemContext.Provider value={resolvedId}>
      <NativeFocusItemView
        routeId={routeId}
        sectionId={sectionId}
        itemId={resolvedId}
        disabled={disabled}
        collapsable={false}
        {...rest}
      >
        {children}
      </NativeFocusItemView>
    </ItemContext.Provider>
  );
}

// return (
//   <NativeFocusItemView
//     routeId={routeId}
//     sectionId={sectionId}
//     itemId={itemId}
//     disabled={disabled}
//     collapsable={false}
//     {...rest}
//   >
//     {children}
//   </NativeFocusItemView>
// );
// }

export default memo(FocusableView);

// ///FocusableView.tsx
// import React, { useEffect, useRef, memo, useContext, createContext } from 'react';
// import { requireNativeComponent, type ViewProps } from 'react-native';
// import { useSectionContext } from './RootNavigation';
// import { focusStore } from './focusStore';
// import { hasReanimated } from './reanimatedBridge';

// interface NativeFocusItemProps extends ViewProps {
//   routeId: string;
//   sectionId: string;
//   itemId: string;
//   disabled?: boolean;
// }

// export interface ItemContextValue {
//   routeId: string;
//   sectionId: string;
//   itemId: string;
// }

// const NativeFocusItemView =
//   requireNativeComponent<NativeFocusItemProps>('FocusItemView');

// const ItemContext = createContext<ItemContextValue | null>(null);

// export const useItemSharedValue = () => {
//   const ctx = useContext(ItemContext);
//   if (!ctx) throw new Error('FocusableItem must be inside <RootNavigation>');
//   // return ctx;
//   return hasReanimated ? focusStore.getOrCreateSharedState(ctx.routeId, ctx.sectionId, ctx.itemId) : null
// };

// export interface FocusableViewProps extends ViewProps {
//   itemId: string;
//   disabled?: boolean;
//   onPress?: () => void;
//   onLongPress?: () => void;
//   onFocus?: () => void;
//   onBlur?: () => void;
//   children?: React.ReactNode;
// }

// function FocusableView({
//   itemId,
//   disabled = false,
//   onPress,
//   onLongPress,
//   onFocus,
//   onBlur,
//   children,
//   ...rest
// }: FocusableViewProps) {
//   const { routeId, sectionId } = useSectionContext();

//   // Keep latest callbacks without triggering re-renders or native prop updates
//   const callbacksRef = useRef({ onPress, onFocus, onBlur, onLongPress });
//   callbacksRef.current = { onPress, onFocus, onBlur, onLongPress };

//   const itemContext = useRef<{itemId : string, routeId: string, sectionId: string, sharedValue: number | null} | null>(null)

//   useEffect(() => {
//     return focusStore.registerCallbacks(
//       `${routeId}:${sectionId}:${itemId}`,
//       callbacksRef
//     );
//   }, [routeId, sectionId, itemId]);

//   return (
//     <NativeFocusItemView
//       routeId={routeId}
//       sectionId={sectionId}
//       itemId={itemId}
//       disabled={disabled}
//       collapsable={false}
//       {...rest}
//     >
//       {children}
//     </NativeFocusItemView>
//   );
// }

// export default memo(FocusableView);
