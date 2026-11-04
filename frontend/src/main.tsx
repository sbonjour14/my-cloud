import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './index.css'
import './themes/nature.css'
import './themes/matcha.css'
import App from './App'
import { Toaster } from './components/ui/toast'
import { BrowserRouter } from 'react-router-dom'
import { QueryClientProvider } from '@tanstack/react-query'
import { queryClient } from './lib/queryClient'


createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <QueryClientProvider client={queryClient}>
      <Toaster>
          <BrowserRouter>
            <App />
          </BrowserRouter>
      </Toaster>
    </QueryClientProvider>
  </StrictMode>,
)
