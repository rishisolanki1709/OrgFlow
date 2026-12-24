import assert from 'node:assert/strict'
import test from 'node:test'
import { calculateFeeSummary } from './finance.js'

test('calculates payable and pending amounts in cents', () => {
  assert.deepEqual(calculateFeeSummary({ totalFee: 36000, discount: 1500, amountPaid: 12500.25 }), {
    netPayable: 34500,
    amountPaid: 12500.25,
    pendingAmount: 21999.75,
  })
})

test('rejects a discount that exceeds the total fee', () => {
  assert.throws(
    () => calculateFeeSummary({ totalFee: 100, discount: 101 }),
    { name: 'RangeError' },
  )
})
