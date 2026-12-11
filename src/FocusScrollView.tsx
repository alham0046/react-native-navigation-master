import { forwardRef, memo } from 'react';
import {
  requireNativeComponent,
  ScrollView,
  type ScrollViewProps,
  View,
} from 'react-native';

export type FocusScrollAlign = 'snap-start' | 'center' | 'nearest';

export interface FocusScrollViewProps extends ScrollViewProps {
  scrollAlign?: FocusScrollAlign;
  focusOffset?: number;
  bottomInset?: number;
}

const NativeFocusScrollView =
  requireNativeComponent<FocusScrollViewProps>('FocusScrollView');

const FocusScrollView = forwardRef<ScrollView, FocusScrollViewProps>(
  (
    {
      scrollAlign = 'snap-start',
      focusOffset = 0,
      bottomInset = 0,
      contentContainerStyle,
      children,
      ...rest
    },
    ref
  ) => {
    return (
      <NativeFocusScrollView
        ref={ref as any}
        scrollAlign={scrollAlign}
        focusOffset={focusOffset}
        bottomInset={bottomInset}
        removeClippedSubviews={false}
        {...rest}
      >
        <View style={contentContainerStyle} collapsable={false}>
          {children}
        </View>
      </NativeFocusScrollView>
    );
  }
);

export default memo(FocusScrollView);
