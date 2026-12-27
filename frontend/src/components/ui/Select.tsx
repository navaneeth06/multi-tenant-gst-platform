import type { ComponentProps } from 'react'
import ChevronDown from './ChevronDown'
import { inputClass } from './styles'

export default function Select({ className = '', ...props }: ComponentProps<'select'>) {
  const placeholderShown = props.value === ''
  return (
    <div className="relative">
      <select
        className={`${inputClass} appearance-none pr-9 ${placeholderShown ? 'text-slate-400' : 'text-slate-900'} ${className}`}
        {...props}
      />
      <ChevronDown />
    </div>
  )
}
