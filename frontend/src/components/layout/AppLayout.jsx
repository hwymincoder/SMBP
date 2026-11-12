import { Outlet } from 'react-router-dom'
import ChatDock from '@/components/chat/ChatDock'
import Toast from '@/components/common/Toast'
import useNotificationStream from '@/hooks/useNotificationStream'
import Header from './Header'
import LeftSidebar from './LeftSidebar'
import MobileNav from './MobileNav'

function AppLayout() {
  useNotificationStream()

  return (
    <div className="min-h-screen bg-app">
      <a href="#main" className="sr-only z-50 rounded-lg bg-brand px-4 py-2 font-semibold text-white focus:not-sr-only focus:fixed focus:top-3 focus:left-3">
        Bỏ qua tới nội dung
      </a>
      <Header />
      <LeftSidebar />
      <main id="main" className="pb-20 lg:pb-0 lg:pl-[280px]">
        <Outlet />
      </main>
      <MobileNav />
      <ChatDock />
      <Toast />
    </div>
  )
}

export default AppLayout
