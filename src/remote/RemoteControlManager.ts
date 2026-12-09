import { DeviceEventEmitter } from 'react-native';
import { NavigationMaster } from '../NativeNavigationMaster';
import { eventEmitter } from './CustomEventEmitter';
import {
  KeyAction,
  TVKey,
  type BaseKeys,
  type Keys,
  type LongKeys,
  type SupportedKeys,
} from './SupportedKeys';
import { BackEvent, type BackHandler } from './BackEvent';
import { KeyDispatcher, type KeyHandler } from './KeyDispatcher';

// export type BeforeExitHandler = () => boolean | void;

function mapRawKey(keyCode: number): BaseKeys | undefined {
  switch (keyCode) {
    case 21:
      return 'Left';
    case 22:
      return 'Right';
    case 19:
      return 'Up';
    case 20:
      return 'Down';
    case 23:
    case 66:
      return 'Enter';
    case 4:
    case 67:
      return 'Back';
    default:
      return undefined;
  }
}

function mapKey(keyCode: number, action: KeyAction): SupportedKeys | undefined {
  const base = mapRawKey(keyCode);
  if (!base) return undefined;

  if (action === KeyAction.LONG_DOWN || action === KeyAction.LONG_UP) {
    return `Long${base}`;
  }
  return base;
}

class RemoteControlManager {
  keyDispatcher: KeyDispatcher;
  backEvent: BackEvent;
  private lockNavigation = false;

  // private beforeExitHandler: BackHandler | null = null;

  constructor() {
    this.keyDispatcher = new KeyDispatcher();
    this.backEvent = new BackEvent();
    DeviceEventEmitter.addListener('TVKeyEvent', this.handleNativeKey);
  }

  reset() {
    this.lockNavigation = false;
    this.keyDispatcher.reset();
    this.backEvent.reset();
  }

  Lock = () => {
    if (this.lockNavigation) return;
    this.lockNavigation = true;
    NavigationMaster.lockNavigation();
  };

  Unlock = () => {
    if (!this.lockNavigation) return;
    this.lockNavigation = false;
    NavigationMaster.unlockNavigation();
  };

  isLock = () => this.lockNavigation;

  private remoteEmit = (key: SupportedKeys) => {
    if (this.lockNavigation) return;
    eventEmitter.emit('keyDown', key);
  };

  private handleNativeKey = (evt: {
    key: number;
    action: number;
    repeatCount?: number;
  }) => {
    const action = evt.action as KeyAction;
    const mappedKey = mapKey(evt.key, action);
    if (!mappedKey) return;

    // console.log('mappedKey', mappedKey, action, evt);

    // 1. Back button handling (works regardless of lockNavigation)
    if (mappedKey === 'Back' && action === KeyAction.DOWN) {
      const shouldConsume = this.backEvent.handleBack();
      if (!shouldConsume) {
        NavigationMaster.goBack();
      }
      return;
    }

    // 2. Unlocked mode: emit simple keyDown stream
    if (!this.lockNavigation) {
      this.remoteEmit(mappedKey);
      return;
    }

    // 3. Locked mode (e.g. Video Player): dispatch short, long-down, and long-up events
    if (action === KeyAction.DOWN) {
      this.keyDispatcher.dispatch({
        action: 'down',
        key: mappedKey,
        repeatCount: evt.repeatCount,
        isLongPress: false,
      });
      return;
    }

    if (action === KeyAction.LONG_UP) {
      this.keyDispatcher.release(mappedKey as LongKeys);
      return;
    }

    if (action === KeyAction.LONG_DOWN) {
      this.keyDispatcher.dispatch({
        action: 'down',
        key: mappedKey,
        repeatCount: evt.repeatCount,
        isLongPress: true,
      });
    }
  };

  suppressAction(action: KeyAction) {
    NavigationMaster.suppressAction(action);
  }

  suppressKeyAction(key: TVKey, action: KeyAction) {
    NavigationMaster.suppressKeyAction(key, action);
  }

  releaseKeyAction(key: TVKey, action: KeyAction) {
    NavigationMaster.unsuppressKeyAction(key, action);
  }

  releaseAction(action: KeyAction) {
    NavigationMaster.unsuppressAction(action);
  }

  clearAllSuppression() {
    NavigationMaster.clearAllSuppression();
  }

  addKeydownListener = (listener: (event: SupportedKeys) => unknown) => {
    eventEmitter.on('keyDown', listener);
    return listener;
  };

  removeKeydownListener = (listener: (event: SupportedKeys) => unknown) => {
    eventEmitter.off('keyDown', listener);
  };
}

export const remoteControlManager = new RemoteControlManager();

export type RemoteControlManagerInstance = InstanceType<
  typeof RemoteControlManager
>;

export const remote = {
  isLock: remoteControlManager.isLock,
  Lock: remoteControlManager.Lock,
  Unlock: remoteControlManager.Unlock,
  registerKey: (id: string, keys: Keys | Keys[], handler: KeyHandler) =>
    remoteControlManager.keyDispatcher.registerKeyAction(id, keys, handler),
  registerBack: (id: string, handler: BackHandler, priority?: number) =>
    remoteControlManager.backEvent.registerBackHandler(id, handler, priority),
  onBeforeExit: (handler: BackHandler) =>
    remoteControlManager.backEvent.setOnBeforeExit(handler),
};
