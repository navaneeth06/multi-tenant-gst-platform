import { Link } from 'react-router'
import { PAGE_SIZES, pageNumbers } from '@/lib/pagination'
import { buttonClass } from './styles'

type Props = {
  page: number
  size: number
  totalPages: number
  totalElements: number
  shownOnPage: number
  pageHref: (page: number) => string
  onSizeChange: (size: number) => void
}

export default function Pagination({
  page,
  size,
  totalPages,
  totalElements,
  shownOnPage,
  pageHref,
  onSizeChange,
}: Props) {
  const first = (page - 1) * size + 1

  return (
    <div className="flex flex-wrap items-center justify-between gap-3 text-sm text-slate-600">
      <div className="flex items-center gap-3">
        <label className="flex items-center gap-2 whitespace-nowrap">
          Rows per page
          <select
            value={size}
            onChange={(e) => onSizeChange(Number(e.target.value))}
            className="rounded-md border border-slate-300 bg-white px-2 py-1 text-sm"
          >
            {PAGE_SIZES.map((option) => (
              <option key={option} value={option}>
                {option}
              </option>
            ))}
          </select>
        </label>
        <span>
          {first}–{first + shownOnPage - 1} of {totalElements}
        </span>
      </div>

      {totalPages > 1 && (
        <nav aria-label="Pagination" className="flex items-center gap-1">
          <PageLink to={pageHref(page - 1)} disabled={page <= 1}>
            Previous
          </PageLink>
          {pageNumbers(page, totalPages).map((number, index) =>
            number === '…' ? (
              <span key={`gap-${index}`} className="px-2">
                …
              </span>
            ) : (
              <PageLink key={number} to={pageHref(number)} current={number === page}>
                {String(number)}
              </PageLink>
            ),
          )}
          <PageLink to={pageHref(page + 1)} disabled={page >= totalPages}>
            Next
          </PageLink>
        </nav>
      )}
    </div>
  )
}

type PageLinkProps = { to: string; disabled?: boolean; current?: boolean; children: string }

function PageLink({ to, disabled, current, children }: PageLinkProps) {
  if (disabled) {
    return <span className={`${buttonClass('secondary')} opacity-50`}>{children}</span>
  }
  if (current) {
    return (
      <span
        aria-current="page"
        className="inline-block rounded-md border border-slate-900 bg-slate-900 px-3 py-1.5 text-sm text-white"
      >
        {children}
      </span>
    )
  }
  return (
    <Link to={to} className={buttonClass('secondary')}>
      {children}
    </Link>
  )
}
