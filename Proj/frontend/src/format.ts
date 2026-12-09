const number = new Intl.NumberFormat('en-US', { maximumFractionDigits: 1 })

// Every number on screen goes through this: at most one decimal, thousands separator.
export const fmt = (n: number): string => number.format(n)
