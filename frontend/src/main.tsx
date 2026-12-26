import '@fontsource-variable/sofia-sans'
import '@fontsource-variable/sofia-sans-extra-condensed'
import './styles.css'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { MotionConfig } from 'motion/react'
import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router'
import { App } from './App'
import { ApiError, setLoggedOutHandler } from './lib/api'
import { ToastProvider } from './ui/Toast'

const cache = new QueryClient({
  defaultOptions: { queries: { staleTime: 15_000, retry: (n, e) => n < 1 && !(e instanceof ApiError && e.status > 0) } },
})
setLoggedOutHandler(() => cache.setQueryData(['me'], null))

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <QueryClientProvider client={cache}>
      <MotionConfig reducedMotion="user">
        <ToastProvider><BrowserRouter><App /></BrowserRouter></ToastProvider>
      </MotionConfig>
    </QueryClientProvider>
  </StrictMode>,
)
