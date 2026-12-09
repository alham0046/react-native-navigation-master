import { Text } from 'react-native';
// import React from 'react'
import {
  FocusableItem,
  FocusManager,
  remote,
  useIsItemFocused,
} from 'react-native-navigation-master';
import { styles } from './App';
import type { FC } from 'react';

const TestButton: FC<{ id: string; label: string }> = ({ id, label }) => {
  const focusState = useIsItemFocused(id);
  console.log('the focused state is', focusState, label);
  const handleNextSection = () => {
    if (id === 'tab_2') {
      FocusManager.setNextSection({ nextDown: null });
    } else {
      FocusManager.setNextSection({ nextDown: 'grid' });
    }
  };
  return (
    <FocusableItem
      itemId={id}
      onPress={() => {
        console.log('Pressed:', id);
        remote.Lock();
      }}
      onFocus={handleNextSection}
      // onBlur={() => console.log('lock status', remote.isLock())}
      // onLongPress={() => console.log('Long pressed')}
      // onFocus={() => console.log("focused:", id)}
      style={[
        styles.box,
        focusState === 1 && styles.focused,
        focusState === 2 && styles.remembered,
      ]}
    >
      <Text style={styles.text}>{label}</Text>
    </FocusableItem>
  );
};

export default TestButton;

// import { Text } from 'react-native'
// // import React from 'react'
// import { FocusableItem, remote, useIsItemFocused } from 'react-native-navigation-master';
// import { styles } from './App';
// import type { FC } from 'react';

// const TestButton : FC<{ id: string; label: string }> = ({ id, label }) => {
//     const focusState = useIsItemFocused(id);
//     console.log("the focused state is", focusState, label)
//     return (
//         <FocusableItem
//             itemId={id}
//             onPress={() => {
//                 console.log('Pressed:', id);
//                 remote.Lock();
//             }}
//             onBlur={() => console.log('lock status', remote.isLock())}
//             onLongPress={() => console.log('Long pressed')}
//             // onFocus={() => console.log("focused:", id)}
//             style={[
//                 styles.box,
//                 focusState === 1 && styles.focused,
//                 focusState === 2 && styles.remembered,
//             ]}
//         >
//             <Text style={styles.text}>{label}</Text>
//         </FocusableItem>
//     )
// }

// export default TestButton
