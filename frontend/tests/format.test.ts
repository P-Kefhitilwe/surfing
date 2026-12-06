import { describe, expect, it } from 'vitest'
import { fmtBytes } from '../src/utils/format'

describe('fmtBytes', () => {
  it('formats bytes', () => {
    expect(fmtBytes(0)).toBe('0 B')
    expect(fmtBytes(1024)).toBe('1.0 KB')
    expect(fmtBytes(1536)).toBe('1.5 KB')
  })
})
