// src/useFocusState.ts
import { useItemId } from './FocusableView';
import { useSectionContext } from './RootNavigation';
import { focusStore, type FocusStateValue } from './focusStore';
import { hasReanimated } from './reanimatedBridge';

export function useFocusState(): { value: FocusStateValue } | null {
  if (!hasReanimated) return null;

  // eslint-disable-next-line react-hooks/rules-of-hooks
  const { routeId, sectionId } = useSectionContext();
  // eslint-disable-next-line react-hooks/rules-of-hooks
  const itemId = useItemId();

  return focusStore.getOrCreateSharedState(routeId, sectionId, itemId);
}

export const useItemKey = () => {
  const { routeId, sectionId } = useSectionContext();
  const itemId = useItemId();
  return `${routeId}:${sectionId}:${itemId}`;
};
