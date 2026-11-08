import { Outlet } from 'react-router-dom'
import Toast from '@/components/common/Toast'
import useNotificationStream from '@/hooks/useNotificationStream'
import Header from './Header'
import LeftSidebar from './LeftSidebar'
import MobileNav from './MobileNav'

function AppLayout() {
  useNotificationStream()

  return (
    <div className="min-h-screen bg-app">
      <Header />
      <LeftSidebar />
      <main className="lg:pl-[280px]">
        <Outlet />
      </main>
      <MobileNav />
      <Toast />
    </div>
  )
}

export default AppLayout
