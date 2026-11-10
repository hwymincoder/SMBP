function Logo({ size = 40 }) {
  return (
    <span
      className="grid shrink-0 place-items-center rounded-full bg-brand font-extrabold text-white"
      style={{ width: size, height: size, fontSize: size * 0.5 }}
      aria-label="SMBP"
    >
      S
    </span>
  )
}

export default Logo
