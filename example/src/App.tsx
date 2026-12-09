import { useEffect } from 'react';
import { View, StyleSheet } from 'react-native';
import {
  FocusRoute,
  RootNavigation,
  remote,
} from 'react-native-navigation-master';
import TestButton from './TestButton';

// function TestButton({ id, label }: { id: string; label: string }) {
//   const focusState = useIsItemFocused();
//   // console.log('state', isFocused, isSectionRemembered)
//   return (
//     <FocusableItem
//       itemId={id}
//       onPress={() => {
//         console.log('Pressed:', id);
//         remote.Lock();
//       }}
//       onBlur={() => console.log('lock status', remote.isLock())}
//       onLongPress={() => console.log('Long pressed')}
//       // onFocus={() => console.log("focused:", id)}
//       style={[
//         styles.box,
//         focusState === 1 && styles.focused,
//         focusState === 2 && styles.remembered,
//       ]}
//     >
//       <Text style={styles.text}>{label}</Text>
//     </FocusableItem>
//   );
// }

export default function App() {
  console.log('the lock status in app is', remote.isLock());
  useEffect(() => {
    remote.registerKey('unlock', 'Up', () => remote.Unlock());
    // remote.onBeforeExit(() => {console.log('exit app'); return true})
  }, []);
  return (
    <FocusRoute>
      <View style={styles.screen}>
        <RootNavigation
          name="top_tabs"
          // initialFocusItemId="tab_1"
          downElement="grid"
          onSectionChange={(dir, from, to) =>
            console.log(`Section change: ${from} -> ${to} (${dir})`)
          }
        >
          <View style={styles.row}>
            <TestButton id="tab_1" label="Movies" />
            <TestButton id="tab_2" label="Shows" />
          </View>
        </RootNavigation>

        <RootNavigation
          name="grid"
          onFocus={() => console.log('focused on grid')}
          initialActive={true}
          initialFocusItemId="card_5"
          upElement="top_tabs"
          onSectionChange={(dir, from, to) =>
            console.log(`Section change 12: ${from} -> ${to} (${dir})`)
          }
        >
          <View style={styles.row}>
            <TestButton id="card_1" label="Movie 1" />
            <TestButton id="card_2" label="Movie 2" />
            <TestButton id="card_3" label="Movie 3" />
            <TestButton id="card_4" label="Movie 4" />
            <TestButton id="card_5" label="Movie 5" />
            <TestButton id="card_6" label="Movie 6" />
            <TestButton id="card_7" label="Movie 7" />
            <TestButton id="card_8" label="Movie 8" />
          </View>
        </RootNavigation>
      </View>
    </FocusRoute>
  );
}

export const styles = StyleSheet.create({
  screen: { flex: 1, backgroundColor: '#111', padding: 40, gap: 40 },
  row: { flexDirection: 'row', gap: 20 },
  box: { padding: 20, borderWidth: 3, borderColor: '#333', borderRadius: 8 },
  focused: { borderColor: '#FFF', backgroundColor: '#2563EB' },
  remembered: { borderColor: '#60A5FA' },
  text: { color: '#FFF', fontSize: 18 },
});

// export default function App() {
//   console.log('the lock status in app is', remote.isLock());
//   useEffect(() => {
//     remote.registerKey('unlock', 'Up', () => remote.Unlock());
//     // remote.onBeforeExit(() => {console.log('exit app'); return true})
//   }, []);
//   return (
//     <FocusRoute initialSection="top_tabs" initialItem="tab_2">
//       <View style={styles.screen}>
//         <RootNavigation
//           name="top_tabs"
//           initialFocusItemId="tab_1"
//           downElement="grid"
//           onSectionChange={(dir, from, to) =>
//             console.log(`Section change: ${from} -> ${to} (${dir})`)
//           }
//         >
//           <View style={styles.row}>
//             <TestButton id="tab_1" label="Movies" />
//             <TestButton id="tab_2" label="Shows" />
//           </View>
//         </RootNavigation>

//         <RootNavigation
//           name="grid"
//           onFocus={() => console.log('focused on grid')}
//           initialFocusItemId="card_1"
//           upElement="top_tabs"
//           onSectionChange={(dir, from, to) =>
//             console.log(`Section change 12: ${from} -> ${to} (${dir})`)
//           }
//         >
//           <View style={styles.row}>
//             <TestButton id="card_1" label="Movie 1" />
//             <TestButton id="card_2" label="Movie 2" />
//             <TestButton id="card_3" label="Movie 3" />
//             <TestButton id="card_4" label="Movie 4" />
//             <TestButton id="card_5" label="Movie 5" />
//             <TestButton id="card_6" label="Movie 6" />
//             <TestButton id="card_7" label="Movie 7" />
//             <TestButton id="card_8" label="Movie 8" />
//           </View>
//         </RootNavigation>
//       </View>
//     </FocusRoute>
//   );
// }

// export const styles = StyleSheet.create({
//   screen: { flex: 1, backgroundColor: '#111', padding: 40, gap: 40 },
//   row: { flexDirection: 'row', gap: 20 },
//   box: { padding: 20, borderWidth: 3, borderColor: '#333', borderRadius: 8 },
//   focused: { borderColor: '#FFF', backgroundColor: '#2563EB' },
//   remembered: { borderColor: '#60A5FA' },
//   text: { color: '#FFF', fontSize: 18 },
// });
