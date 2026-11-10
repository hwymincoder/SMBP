import { cn } from '@/lib/utils'

function Tabs({ tabs, active, onChange }) {
  return (
    <div role="tablist" className="flex h-14 overflow-x-auto border-b border-line">
      {tabs.map((tab) => (
        <button
          key={tab.value}
          type="button"
          role="tab"
          aria-selected={active === tab.value}
          onClick={() => onChange(tab.value)}
          className={cn(
            'relative flex h-full min-w-[110px] flex-1 items-center justify-center gap-2 px-3 text-sm font-medium transition-colors hover:text-white sm:text-base',
            active === tab.value
              ? 'text-brand after:absolute after:inset-x-0 after:bottom-0 after:h-0.5 after:bg-brand hover:text-brand'
              : 'text-ink',
          )}
        >
          {tab.label}
          {tab.count > 0 && <span className="rounded-full bg-surface-2 px-2 text-xs leading-5">{tab.count}</span>}
        </button>
      ))}
    </div>
  )
}

export default Tabs
