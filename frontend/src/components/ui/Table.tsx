import type { MouseEvent, ReactNode } from 'react'

export type Column<T> = {
  header: string
  cell: (row: T) => ReactNode
  align?: 'right'
}

type Props<T> = {
  columns: Column<T>[]
  rows: T[]
  rowKey: (row: T) => string
  onRowClick?: (row: T) => void
}

export default function Table<T>({ columns, rows, rowKey, onRowClick }: Props<T>) {
  function clickRow(event: MouseEvent, row: T) {
    // Links and buttons in the row keep their own behaviour, e.g. Ctrl+click opens a new tab.
    if (onRowClick && !(event.target as HTMLElement).closest('a, button')) {
      onRowClick(row)
    }
  }

  return (
    <div className="overflow-x-auto rounded-lg border border-slate-200 bg-white">
      <table className="w-full text-left text-sm">
        <thead className="border-b border-slate-200 text-slate-500">
          <tr>
            {columns.map((column) => (
              <th
                key={column.header}
                className={`px-4 py-3 font-medium ${column.align === 'right' ? 'text-right' : ''}`}
              >
                {column.header}
              </th>
            ))}
          </tr>
        </thead>
        <tbody className="divide-y divide-slate-100">
          {rows.map((row) => (
            <tr
              key={rowKey(row)}
              onClick={(event) => clickRow(event, row)}
              className={`hover:bg-slate-50 ${onRowClick ? 'cursor-pointer' : ''}`}
            >
              {columns.map((column) => (
                <td key={column.header} className={`px-4 py-3 ${column.align === 'right' ? 'text-right' : ''}`}>
                  {column.cell(row)}
                </td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
