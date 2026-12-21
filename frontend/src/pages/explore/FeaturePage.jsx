import { useState } from 'react'
import { Play } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { FEATURES } from '@/data/features'
import { comingSoon } from '@/store/toastSlice'
import { cn } from '@/lib/utils'

function FeatureCard({ item, play, action, feature }) {
  return (
    <article className="card flex flex-col overflow-hidden">
      <div className="relative aspect-[16/10] overflow-hidden">
        <img src={item.image} alt="" loading="lazy" className="size-full object-cover transition-transform duration-300 hover:scale-105" />
        {play && (
          <span className="absolute inset-0 grid place-items-center">
            <span className="grid size-12 place-items-center rounded-full bg-black/55 text-white"><Play size={22} fill="currentColor" /></span>
          </span>
        )}
        {item.badge && (
          <span className={cn('absolute right-2 bottom-2 rounded-md px-1.5 py-0.5 text-xs font-semibold text-white', item.badge === 'TRỰC TIẾP' ? 'bg-danger' : 'bg-black/70')}>
            {item.badge}
          </span>
        )}
      </div>
      <div className="flex flex-1 flex-col p-3">
        <h2 className="line-clamp-2 font-semibold">{item.title}</h2>
        <p className="mt-1 text-sm text-muted">{item.meta}</p>
        {item.sub && <p className="text-sm text-muted">{item.sub}</p>}
        <Button variant="secondary" className="mt-3 w-full" onClick={() => comingSoon(feature)}>{action}</Button>
      </div>
    </article>
  )
}

function FeaturePage({ name }) {
  const feature = FEATURES[name]
  const [chip, setChip] = useState(feature.chips[0])
  const filtered = feature.items.filter((item) => item.tag === chip)
  const items = filtered.length > 0 ? filtered : feature.items

  return (
    <div className="mx-auto w-full max-w-[1020px] px-4 pt-6 pb-24">
      <h1 className="text-2xl font-bold">{feature.title}</h1>
      <p className="mt-1 text-muted">{feature.description}</p>

      <div className="mt-4 flex gap-2 overflow-x-auto pb-1">
        {feature.chips.map((value) => (
          <button
            key={value}
            type="button"
            onClick={() => setChip(value)}
            className={cn(
              'h-9 shrink-0 rounded-full px-4 text-sm font-semibold transition-colors',
              chip === value ? 'bg-brand/20 text-brand' : 'bg-surface text-ink hover:bg-hover',
            )}
          >
            {value}
          </button>
        ))}
      </div>

      <div className="mt-4 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {items.map((item) => (
          <FeatureCard key={item.title} item={item} play={feature.play} action={feature.action} feature={feature.title} />
        ))}
      </div>
    </div>
  )
}

export default FeaturePage
