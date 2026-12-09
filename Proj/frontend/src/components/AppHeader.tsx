import type { ReactNode } from 'react'
import { Link } from 'react-router'

// Sticky top bar: the brand on the left, a breadcrumb next to it, page actions pushed to the right.
export function AppHeader({ crumbs, actions }: { crumbs?: ReactNode; actions?: ReactNode }) {
  return (
    <header className="sticky top-0 z-20 flex h-14 items-center gap-5 border-b border-rule-2 bg-[image:var(--header-bg)] shadow-[0_1px_0_rgba(79,209,255,0.12),0_8px_24px_-12px_rgba(0,0,0,0.7)] px-5 backdrop-blur">
      <Link to="/" className="flex items-center gap-2.5 font-num text-[22px] leading-none font-semibold text-ink no-underline">
        <svg width="26" height="26" viewBox="0 0 26 26" aria-hidden="true">
          <circle cx="13" cy="13" r="9" fill="none" stroke="currentColor" strokeWidth="2" />
          <circle cx="13" cy="13" r="3.2" fill="currentColor" />
          <circle cx="21.4" cy="9" r="2.8" fill="var(--signal)" />
        </svg>
        <span className="max-sm:hidden">Space Mission Planner</span>
      </Link>
      {crumbs && <nav aria-label="Breadcrumb" className="flex min-w-0 items-center gap-2 text-ink-3">{crumbs}</nav>}
      {actions && <div className="ml-auto flex items-center gap-2">{actions}</div>}
    </header>
  )
}
