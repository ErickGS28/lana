export default function Logo({ size = 34 }) {
  return (
    <svg viewBox="0 0 32 32" width={size} height={size} aria-hidden="true">
      <circle cx="16" cy="16" r="15" fill="#F2B705" />
      <circle cx="16" cy="16" r="11.5" fill="none" stroke="#0E0D0A" strokeWidth="1.6" opacity=".35" />
      <path d="M12 8v13.5h9" fill="none" stroke="#0E0D0A" strokeWidth="3.2" strokeLinecap="round" strokeLinejoin="round" />
    </svg>
  )
}