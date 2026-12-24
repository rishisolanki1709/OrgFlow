export function calculateFeeSummary({ totalFee, discount = 0, amountPaid = 0 }) {
  const totalCents = Math.round(Number(totalFee) * 100)
  const discountCents = Math.round(Number(discount) * 100)
  const paidCents = Math.round(Number(amountPaid) * 100)
  const netCents = totalCents - discountCents

  if (![totalCents, discountCents, paidCents].every(Number.isSafeInteger)) {
    throw new TypeError('Fee amounts must be valid numbers.')
  }
  if (totalCents < 0 || discountCents < 0 || paidCents < 0 || discountCents > totalCents) {
    throw new RangeError('Fee amounts must be non-negative and discount cannot exceed total fees.')
  }

  return {
    netPayable: netCents / 100,
    amountPaid: paidCents / 100,
    pendingAmount: (netCents - paidCents) / 100,
  }
}
