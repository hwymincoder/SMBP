function SectionTitle({ children, action }) {
  return (
    <div className="flex items-center justify-between">
      <h2 className="text-[15px] font-bold">{children}</h2>
      {action}
    </div>
  )
}

export default SectionTitle
