# react-native-navigation-master

High-performance spatial navigation, D-pad focus management, and remote key interception for **React Native on Android TV**.

Built with native Kotlin (`FocusEngine`, `FocusRouteView`, `FocusItemView`, `ActivityKeyInterceptor`) so D-pad traversal, section boundary jumps, directional locking, and hardware key interception execute synchronously on the Android UI thread with zero bridge latency.

## Features

- **Native UI-Thread Focus Engine:** Synchronous D-pad focus resolution in Kotlin without JS bridge hops or `TouchableOpacity` wrapper overhead.
- **Declarative Section Routing:** Group screens into `<FocusRoute>` and navigable zones into `<RootNavigation>` with explicit boundary links (`leftElement`, `rightElement`, `upElement`, `downElement`).
- **Per-Item Directional Locking:** Dynamically block D-pad directions on specific `FlatList` cells using `useBlockFocus` and bitmask flags (`FocusDirection`).
- **Hardware Remote & Back Interception:** Unified remote key handling (`remote`), long-press detection, route-scoped Back handlers (`BackEvent`), and customizable root exit flows (`setOnBeforeExit`).
- **Low-End TV Hardware Ready:** Direct native view registration and $O(1)$ bitmask checks designed for memory-constrained Android TV devices.

## Platform Support

| Platform | Supported |
| :--- | :--- |
| **Android TV / Google TV** | Yes (minSdk 21+) |
| **iOS / tvOS / Web** | No (Android-only native views) |

---

## Installation

```sh
npm install react-native-navigation-master
```

or with Yarn:

```sh
yarn add react-native-navigation-master
```

### Android Setup

React Native autolinking automatically registers `NavigationMasterPackage`. Ensure your `MainActivity` extends `ReactActivity` (or `ComponentActivity`) so `ActivityKeyInterceptor` can attach to the window and lifecycle callbacks automatically.

*(If you run a bare workflow without autolinking, verify `react-native-navigation-master` is included in `android/settings.gradle` and `MainApplication.kt`.)*

---

## Quick Start

Wrap each screen in a `<FocusRoute>`, divide focusable zones with `<RootNavigation>`, and wrap interactive elements in `<FocusableItem>`:

```tsx
import React, { useEffect } from 'react';
import { Text, FlatList, StyleSheet } from 'react-native';
import {
  FocusRoute,
  RootNavigation,
  FocusableItem,
  useBlockFocus,
  remote,
  createDoubleBackExitHandler,
} from 'react-native-navigation-master';

const MOVIES = [
  { id: '1', title: 'Movie 1', lockRight: false },
  { id: '2', title: 'Movie 2', lockRight: true },
  { id: '3', title: 'Movie 3', lockRight: false },
];

function MovieCard({ movie }: { movie: (typeof MOVIES)[number] }) {
  // Dynamically lock D-pad Right only on items matching your condition
  useBlockFocus(movie.id, { right: movie.lockRight });

  return (
    <FocusableItem
      itemId={movie.id}
      onPress={() => console.log('Selected:', movie.title)}
      style={styles.card}
    >
      <Text style={styles.cardText}>{movie.title}</Text>
    </FocusableItem>
  );
}

export default function HomeScreen() {
  useEffect(() => {
    // Customize root Back behavior (e.g., double-back to exit)
    return remote.setOnBeforeExit(
      createDoubleBackExitHandler(2000, () => {
        console.log('Press Back again to exit');
      })
    );
  }, []);

  return (
    <FocusRoute style={styles.container}>
      {/* Left Sidebar Section */}
      <RootNavigation
        name="sidebar"
        rightElement="content"
        style={styles.sidebar}
      >
        <FocusableItem itemId="nav_home" onPress={() => {}}>
          <Text style={styles.navText}>Home</Text>
        </FocusableItem>
        <FocusableItem itemId="nav_search" onPress={() => {}}>
          <Text style={styles.navText}>Search</Text>
        </FocusableItem>
      </RootNavigation>

      {/* Main Content Section */}
      <RootNavigation
        name="content"
        leftElement="sidebar"
        onSectionChange={(event) => console.log('Section transition:', event)}
        style={styles.content}
      >
        <FlatList
          data={MOVIES}
          horizontal
          keyExtractor={(item) => item.id}
          renderItem={({ item }) => <MovieCard movie={item} />}
        />
      </RootNavigation>
    </FocusRoute>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, flexDirection: 'row', backgroundColor: '#0f0f0f' },
  sidebar: { width: 220, padding: 16, gap: 12 },
  content: { flex: 1, padding: 16 },
  navText: { color: '#ffffff', fontSize: 18 },
  card: {
    width: 180,
    height: 240,
    marginRight: 16,
    backgroundColor: '#222',
    justifyContent: 'center',
    alignItems: 'center',
  },
  cardText: { color: '#ffffff' },
});
```

---

## API Reference

### `<FocusRoute>`

Top-level container representing a navigable screen in the focus stack.

| Prop | Type | Default | Description |
| :--- | :--- | :--- | :--- |

| `children` | `React.ReactNode` | — | Child `<RootNavigation>` sections and UI elements. |
| `style` | `StyleProp<ViewStyle>` | — | Standard React Native view styles. |

---

### `<RootNavigation>`

Defines a spatial focus section within a `<FocusRoute>` and configures cross-section boundary jumps.

| Prop | Type | Default | Description |
| :--- | :--- | :--- | :--- |
| `name` | `string` | **Required** | Unique section identifier within the current route. |
| `leftElement` | `string` | — | Target section `name` when pressing D-pad Left at the section edge. |
| `rightElement` | `string` | — | Target section `name` when pressing D-pad Right at the section edge. |
| `upElement` | `string` | — | Target section `name` when pressing D-pad Up at the section edge. |
| `downElement` | `string` | — | Target section `name` when pressing D-pad Down at the section edge. |
| `blockDirections` | `number` | `0` | Bitmask (`FocusDirection`) blocking boundary exits from this section. |
| `onSectionChange` | `(event: SectionBoundaryEvent) => void` | — | Fired when focus transitions across a section boundary. |

---

### `<FocusableItem>`

Native focusable leaf node backed by `FocusItemView`.

| Prop | Type | Default | Description |
| :--- | :--- | :--- | :--- |
| `itemId` | `string` | **Required** | Unique item identifier within its parent `<RootNavigation>`. |
| `disabled` | `boolean` | `false` | Prevents the item from receiving D-pad focus. |
| `onPress` | `() => void` | — | Triggered on `DPAD_CENTER` / `ENTER` click. |
| `onLongPress` | `() => void` | — | Triggered on sustained `DPAD_CENTER` / `ENTER` press. |
| `onFocus` | `() => void` | — | Triggered when native focus enters the item. |
| `onBlur` | `() => void` | — | Triggered when native focus leaves the item. |

---

### `useBlockFocus(itemId, blocked)`

Opt-in hook for conditionally locking D-pad directions on an individual item (such as a specific `FlatList` cell) without adding bridge overhead to sibling items.

```tsx
import { useBlockFocus, FocusDirection } from 'react-native-navigation-master';

// Boolean flags
useBlockFocus(item.id, { right: isLastUnlockedItem, down: isLocked });

// Or bitmask flags
useBlockFocus(
  item.id,
  isLocked ? FocusDirection.LEFT | FocusDirection.RIGHT : FocusDirection.NONE
);
```

#### `FocusDirection` Flags

| Constant | Value | Description |
| :--- | :--- | :--- |
| `FocusDirection.NONE` | `0` | No directions blocked |
| `FocusDirection.UP` | `1 << 0` | Block D-pad Up |
| `FocusDirection.DOWN` | `1 << 1` | Block D-pad Down |
| `FocusDirection.LEFT` | `1 << 2` | Block D-pad Left |
| `FocusDirection.RIGHT` | `1 << 3` | Block D-pad Right |
| `FocusDirection.ALL` | `15` | Block all 4 D-pad directions |

---

### Remote & Back Handling (`remote`)

Customize hardware Back behavior and exit confirmation on the root route:

```tsx
// Intercept root exit with a custom modal
const unsubscribe = remote.setOnBeforeExit(() => {
  setShowExitModal(true);
  return true; // Return true to prevent immediate exit
});

// Programmatically close the Android Activity when confirmed
remote.exitApp();
```

---

## Contributing

See the [contributing guide](CONTRIBUTING.md) to learn how to contribute to the repository and the development workflow.

```sh
yarn install
yarn typecheck
yarn lint
```

## License

MIT















<!-- # react-native-navigation-master

This manages focus for tv

## Installation


```sh
npm install react-native-navigation-master
```


## Usage


```js
import { multiply } from 'react-native-navigation-master';

// ...

const result = multiply(3, 7);
```


## Contributing

- [Development workflow](CONTRIBUTING.md#development-workflow)
- [Sending a pull request](CONTRIBUTING.md#sending-a-pull-request)
- [Code of conduct](CODE_OF_CONDUCT.md)

## License

MIT

---

Made with [create-react-native-library](https://github.com/callstack/react-native-builder-bob) -->
