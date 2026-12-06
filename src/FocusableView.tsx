///FocusableView.tsx
import React, { useEffect, useRef, memo } from 'react';
import { requireNativeComponent, type ViewProps } from 'react-native';
import { useSectionContext } from './RootNavigation';
import { focusStore } from './focusStore';

interface NativeFocusItemProps extends ViewProps {
  routeId: string;
  sectionId: string;
  itemId: string;
  disabled?: boolean;
}

const NativeFocusItemView =
  requireNativeComponent<NativeFocusItemProps>('FocusItemView');

export interface FocusableViewProps extends ViewProps {
  itemId: string;
  disabled?: boolean;
  onPress?: () => void;
  onLongPress?: () => void;
  onFocus?: () => void;
  onBlur?: () => void;
  children?: React.ReactNode;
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

  // Keep latest callbacks without triggering re-renders or native prop updates
  const callbacksRef = useRef({ onPress, onFocus, onBlur, onLongPress });
  callbacksRef.current = { onPress, onFocus, onBlur, onLongPress };

  useEffect(() => {
    return focusStore.registerCallbacks(
      `${routeId}:${sectionId}:${itemId}`,
      callbacksRef
    );
  }, [routeId, sectionId, itemId]);

  return (
    <NativeFocusItemView
      routeId={routeId}
      sectionId={sectionId}
      itemId={itemId}
      disabled={disabled}
      collapsable={false}
      {...rest}
    >
      {children}
    </NativeFocusItemView>
  );
}

export default memo(FocusableView);

// import { View, type StyleProp, type ViewProps, type ViewStyle, TouchableOpacity } from "react-native";

// export interface FocusableViewProps extends Omit<ViewProps, 'style' | 'children'> {
//     itemId: string;
//     disabled?: boolean;
//     onPress?: () => void;
//     onLongPress?: () => void;
//     onFocus?: () => void;
//     onBlur?: () => void;
//     children: React.ReactNode
// }

// export function FocusableView({
//     itemId,
//     disabled = false,
//     onPress,
//     onLongPress,
//     onFocus,
//     onBlur,
//     children
// }: FocusableViewProps) {
//     return (
//         <TouchableOpacity
//             focusable={!disabled}
//             onPress={onPress}
//             onLongPress={onLongPress}
//             onFocus={onFocus}
//             onBlur={onBlur}
//         >
//             {children}
//         </TouchableOpacity>
//     );
// }
