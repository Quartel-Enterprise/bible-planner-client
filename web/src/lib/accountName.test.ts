import { describe, expect, it } from 'vitest'

import { messages } from '@/i18n/messages'
import { accountName, initials } from './accountName'

describe('account name', () => {
  it('takes up to two initials of the name', () => {
    expect(initials('ana maria souza')).toBe('AM')
    expect(initials('  Ana ')).toBe('A')
    expect(initials(null)).toBe('')
    expect(initials('😀 Ana')).toBe('😀A')
  })

  it('names an account without a name, or with a blank one, with the no name string', () => {
    const strings = messages.en.profile
    expect(accountName(' Ana ', strings)).toBe('Ana')
    expect(accountName('  ', strings)).toBe(strings.noName)
    expect(accountName(null, strings)).toBe(strings.noName)
  })
})
