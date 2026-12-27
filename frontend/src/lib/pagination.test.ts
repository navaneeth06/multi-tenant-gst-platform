import { describe, expect, it } from 'vitest'
import { pageNumbers } from './pagination'

describe('pageNumbers', () => {
  it('lists every page when there are few', () => {
    expect(pageNumbers(1, 4)).toEqual([1, 2, 3, 4])
  })

  it('keeps the first, last and nearby pages and fills gaps with …', () => {
    expect(pageNumbers(1, 13)).toEqual([1, 2, 3, 4, 5, '…', 13])
    expect(pageNumbers(7, 13)).toEqual([1, '…', 6, 7, 8, '…', 13])
    expect(pageNumbers(13, 13)).toEqual([1, '…', 9, 10, 11, 12, 13])
  })
})
