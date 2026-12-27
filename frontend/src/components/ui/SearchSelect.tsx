import { useEffect, useId, useRef, useState, type KeyboardEvent } from 'react'
import ChevronDown from './ChevronDown'
import { inputClass } from './styles'

type Props<T> = {
  label: string
  placeholder: string
  selected: T | null
  onSelect: (item: T) => void
  getKey: (item: T) => string
  getLabel: (item: T) => string
  getDetail?: (item: T) => string
  search: string
  onSearchChange: (search: string) => void
  options: T[] | undefined
  total: number | undefined
  loading: boolean
  error?: string
}

export default function SearchSelect<T>({
  label,
  placeholder,
  selected,
  onSelect,
  getKey,
  getLabel,
  getDetail,
  search,
  onSearchChange,
  options = [],
  total = 0,
  loading,
  error,
}: Props<T>) {
  const id = useId()
  const list = useRef<HTMLUListElement>(null)
  const [open, setOpen] = useState(false)
  const [active, setActive] = useState(0)

  useEffect(() => {
    list.current?.querySelector('[aria-selected="true"]')?.scrollIntoView({ block: 'nearest' })
  }, [active])

  function show() {
    if (!open) {
      onSearchChange('')
      setActive(0)
      setOpen(true)
    }
  }

  function choose(item: T) {
    onSelect(item)
    setOpen(false)
  }

  function onKeyDown(event: KeyboardEvent) {
    if (event.key === 'ArrowDown') {
      event.preventDefault()
      if (open) setActive((index) => Math.min(index + 1, options.length - 1))
      else show()
    } else if (event.key === 'ArrowUp') {
      event.preventDefault()
      setActive((index) => Math.max(index - 1, 0))
    } else if (event.key === 'Enter' && open) {
      event.preventDefault()
      if (options[active]) choose(options[active])
    } else if (event.key === 'Escape') {
      setOpen(false)
    }
  }

  let status = null
  if (error) status = error
  else if (options.length === 0) status = loading ? 'Loading...' : 'No matches'
  else if (total > options.length) status = `Showing ${options.length} of ${total}. Type to narrow down.`

  return (
    <div className="relative">
      <input
        role="combobox"
        aria-label={label}
        aria-expanded={open}
        aria-controls={`${id}-list`}
        aria-autocomplete="list"
        aria-activedescendant={open && options[active] ? `${id}-${active}` : undefined}
        value={open ? search : selected ? getLabel(selected) : ''}
        placeholder={placeholder}
        onFocus={show}
        onClick={show}
        onChange={(e) => {
          onSearchChange(e.target.value)
          setActive(0)
          setOpen(true)
        }}
        onBlur={() => setOpen(false)}
        onKeyDown={onKeyDown}
        className={`${inputClass} pr-9`}
      />
      <ChevronDown />

      {open && (
        <ul
          ref={list}
          id={`${id}-list`}
          role="listbox"
          className="absolute z-10 mt-1 max-h-64 w-full overflow-auto rounded-md border border-slate-200 bg-white py-1 text-sm shadow-lg"
        >
          {options.map((item, index) => (
            <li
              key={getKey(item)}
              id={`${id}-${index}`}
              role="option"
              aria-selected={index === active}
              // Keeps focus in the input, so its blur doesn't close the list before the click lands.
              onMouseDown={(e) => e.preventDefault()}
              onClick={() => choose(item)}
              onMouseEnter={() => setActive(index)}
              className={`flex cursor-pointer justify-between gap-3 px-3 py-2 ${index === active ? 'bg-slate-100' : ''}`}
            >
              <span>{getLabel(item)}</span>
              {getDetail && <span className="text-slate-500">{getDetail(item)}</span>}
            </li>
          ))}
          {status && <li className={`px-3 py-2 ${error ? 'text-red-600' : 'text-slate-500'}`}>{status}</li>}
        </ul>
      )}
    </div>
  )
}
