import { useEffect, useState } from 'react'
import { useSearchParams } from 'react-router'
import { PAGE_SIZES } from './pagination'
import { useDebouncedValue } from './useDebouncedValue'

// Search, page and page size live in the URL, so a refresh or a shared link shows the same rows.
export function useListParams() {
  const [params, setParams] = useSearchParams()
  const search = params.get('search') ?? ''
  const page = Math.max(Number(params.get('page')) || 1, 1)
  const requestedSize = Number(params.get('size'))
  const size = PAGE_SIZES.includes(requestedSize) ? requestedSize : 10

  const [input, setInput] = useState(search)
  const typed = useDebouncedValue(input.trim(), 300)

  useEffect(() => {
    if (typed !== search) {
      setParams(
        (current) => {
          const next = new URLSearchParams(current)
          next.delete('page')
          if (typed) next.set('search', typed)
          else next.delete('search')
          return next
        },
        { replace: true },
      )
    }
  }, [typed, search, setParams])

  function pageHref(target: number) {
    const next = new URLSearchParams(params)
    next.set('page', String(target))
    return `?${next}`
  }

  function changeSize(newSize: number) {
    const next = new URLSearchParams(params)
    next.delete('page')
    next.set('size', String(newSize))
    setParams(next)
  }

  return { search, page, size, input, setInput, pageHref, changeSize }
}
