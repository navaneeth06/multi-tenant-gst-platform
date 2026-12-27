export const PAGE_SIZES = [10, 20, 30, 50]

// First and last page always, the current page with its neighbours, and "…" for the gaps:
// 1 2 3 4 5 … 13, 1 … 6 7 8 … 13, 1 … 9 10 11 12 13.
export function pageNumbers(page: number, totalPages: number): (number | '…')[] {
  if (totalPages <= 7) {
    return Array.from({ length: totalPages }, (_, i) => i + 1)
  }
  if (page <= 4) {
    return [1, 2, 3, 4, 5, '…', totalPages]
  }
  if (page >= totalPages - 3) {
    return [1, '…', totalPages - 4, totalPages - 3, totalPages - 2, totalPages - 1, totalPages]
  }
  return [1, '…', page - 1, page, page + 1, '…', totalPages]
}
