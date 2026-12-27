import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { useState } from 'react'
import { describe, expect, it, vi } from 'vitest'
import SearchSelect from './SearchSelect'

type Fruit = { id: string; name: string }

const fruits: Fruit[] = [
  { id: '1', name: 'Apple' },
  { id: '2', name: 'Banana' },
]

function Fruits({ onSearch = () => {}, total = 2 }: { onSearch?: (search: string) => void; total?: number }) {
  const [selected, setSelected] = useState<Fruit | null>(null)
  const [search, setSearch] = useState('')
  return (
    <SearchSelect
      label="Fruit"
      placeholder="Search fruit"
      selected={selected}
      onSelect={setSelected}
      getKey={(fruit) => fruit.id}
      getLabel={(fruit) => fruit.name}
      search={search}
      onSearchChange={(value) => {
        setSearch(value)
        onSearch(value)
      }}
      options={fruits}
      total={total}
      loading={false}
    />
  )
}

describe('SearchSelect', () => {
  it('selects an option with the keyboard', async () => {
    render(<Fruits />)

    await userEvent.click(screen.getByRole('combobox', { name: 'Fruit' }))
    await userEvent.keyboard('{ArrowDown}{Enter}')

    expect(screen.queryByRole('listbox')).not.toBeInTheDocument()
    expect(screen.getByRole('combobox', { name: 'Fruit' })).toHaveValue('Banana')
  })

  it('selects an option with the mouse', async () => {
    render(<Fruits />)

    await userEvent.click(screen.getByRole('combobox', { name: 'Fruit' }))
    await userEvent.click(screen.getByRole('option', { name: 'Apple' }))

    expect(screen.getByRole('combobox', { name: 'Fruit' })).toHaveValue('Apple')
  })

  it('passes what is typed to the search and says when there are more matches', async () => {
    const onSearch = vi.fn()
    render(<Fruits onSearch={onSearch} total={30} />)

    await userEvent.type(screen.getByRole('combobox', { name: 'Fruit' }), 'ba')

    expect(onSearch).toHaveBeenLastCalledWith('ba')
    expect(screen.getByText('Showing 2 of 30. Type to narrow down.')).toBeInTheDocument()
  })
})
