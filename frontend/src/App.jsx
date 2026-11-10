import { useEffect } from 'react'
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import useAuthStore from './store/authSlice'
import PrivateRoute from './routes/PrivateRoute'
import AppLayout from './components/layout/AppLayout'

import Login from './pages/auth/Login'
import Register from './pages/auth/Register'
import VerifyEmail from './pages/auth/VerifyEmail'
import ForgotPassword from './pages/auth/ForgotPassword'
import ResetPassword from './pages/auth/ResetPassword'

import Home from './pages/dashboard/Home'
import PostDetail from './pages/posts/PostDetail'
import Profile from './pages/users/Profile'
import UserSearch from './pages/users/UserSearch'
import Friends from './pages/friends/Friends'
import Notifications from './pages/notifications/Notifications'
import FeaturePage from './pages/explore/FeaturePage'
import Messages from './pages/explore/Messages'
import Settings from './pages/explore/Settings'

function App() {
  const initialize = useAuthStore((s) => s.initialize)

  useEffect(() => {
    initialize()
  }, [initialize])

  return (
    <BrowserRouter>
      <Routes>
        <Route path="/login" element={<Login />} />
        <Route path="/register" element={<Register />} />
        <Route path="/verify-email" element={<VerifyEmail />} />
        <Route path="/forgot-password" element={<ForgotPassword />} />
        <Route path="/reset-password" element={<ResetPassword />} />

        <Route element={<PrivateRoute><AppLayout /></PrivateRoute>}>
          <Route path="/" element={<Home />} />
          <Route path="/posts/:postId" element={<PostDetail />} />
          <Route path="/profile" element={<Profile />} />
          <Route path="/users/search" element={<UserSearch />} />
          <Route path="/users/:userId" element={<Profile />} />
          <Route path="/friends" element={<Friends />} />
          <Route path="/notifications" element={<Notifications />} />
          <Route path="/messages" element={<Messages />} />
          <Route path="/settings" element={<Settings />} />
          {['watch', 'marketplace', 'groups', 'events', 'memories', 'saved', 'pages'].map((name) => (
            <Route key={name} path={`/${name}`} element={<FeaturePage key={name} name={name} />} />
          ))}
        </Route>

        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </BrowserRouter>
  )
}

export default App
