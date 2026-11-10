import { Navigate } from 'react-router-dom'
import useAuthStore from '@/store/authSlice'

function PrivateRoute({ children }) {
  const accessToken = useAuthStore((s) => s.accessToken)
  const initialized = useAuthStore((s) => s.initialized)

  if (!initialized) {
    return null
  }

  if (!accessToken) {
    return <Navigate to="/login" replace />
  }

  return children
}

export default PrivateRoute
