import { forwardRef, memo } from 'react';
import {
  View,
  requireNativeComponent,
  type ScrollViewProps,
  type ViewStyle,
  type StyleProp,
} from 'react-native';

type NativeScrollableViewProps = Omit<ScrollViewProps, 'contentContainerStyle'>;

const NativeScrollableView =
  requireNativeComponent<NativeScrollableViewProps>('ScrollableView');

interface Props extends ScrollViewProps {
  contentContainerStyle?: StyleProp<ViewStyle>;
}

const ScrollableView = forwardRef<any, Props>(
  ({ children, contentContainerStyle, ...rest }, ref) => {
    return (
      <NativeScrollableView {...rest} ref={ref}>
        <View style={contentContainerStyle}>{children}</View>
      </NativeScrollableView>
    );
  }
);

export default memo(ScrollableView);

// ScrollableView.displayName = 'ScrollableView';
