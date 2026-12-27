export const inputClass =
  'w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm placeholder:text-slate-400 focus:border-slate-500 focus:outline-none'

const buttonVariants = {
  primary: 'bg-slate-900 px-4 py-2 font-medium text-white hover:bg-slate-800',
  secondary: 'border border-slate-300 bg-white px-3 py-1.5 hover:bg-slate-50',
}

export type ButtonVariant = keyof typeof buttonVariants

export function buttonClass(variant: ButtonVariant = 'primary') {
  return `inline-block rounded-md text-sm disabled:opacity-60 ${buttonVariants[variant]}`
}
