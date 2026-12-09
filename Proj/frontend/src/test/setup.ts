import '@testing-library/jest-dom/vitest'
import { afterEach, vi } from 'vitest'
import { useUiStore } from '../store/ui'

afterEach(() => {
  vi.unstubAllGlobals()
  useUiStore.setState(useUiStore.getInitialState(), true)
})
