import type { ComponentProps } from 'react'
import { buttonClass, type ButtonVariant } from './styles'

type Props = ComponentProps<'button'> & { variant?: ButtonVariant }

export default function Button({ variant = 'primary', className = '', ...props }: Props) {
  return <button className={`${buttonClass(variant)} ${className}`} {...props} />
}
