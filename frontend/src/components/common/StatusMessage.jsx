function StatusMessage({ loading, error, empty }) {
  if (loading) {
    return <p role="status" className="py-6 text-center text-sm text-muted">Đang tải...</p>
  }
  if (error) {
    return <p role="alert" className="py-6 text-center text-sm text-red-400">{error}</p>
  }
  if (empty) {
    return <p className="py-6 text-center text-sm text-muted">{empty}</p>
  }
  return null
}

export default StatusMessage
