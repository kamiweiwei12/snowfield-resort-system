import { Button } from 'antd'
import { useEffect, useState } from 'react'
import { getQuote } from '../../api/booking'
import { AppError } from '../../api/client'
import { formatCny } from '../../app/money'
import { addDays, buildLodgingSelection, shiftStay, type StaySearchValues } from '../../app/staySearch'
import type { DailyPriceResponse } from '../../types/api'

interface Props {
  resourceId: string
  search: StaySearchValues
  onSelect: (values: StaySearchValues) => void
}

export function StayCalendar({ resourceId, search, onSelect }: Props) {
  const [offset, setOffset] = useState(0)
  const [prices, setPrices] = useState<DailyPriceResponse[] | null>(null)
  const [failed, setFailed] = useState(false)
  const [retry, setRetry] = useState(0)
  const start = addDays(search.arrivalDate, offset)

  useEffect(() => {
    let active = true
    async function readWeek(arrivalDate: string, length: number): Promise<DailyPriceResponse[]> {
      if (!active) return []
      const stay = { ...search, arrivalDate, departureDate: addDays(arrivalDate, length) }
      try {
        const quote = await getQuote({
          lodgingSelections: [buildLodgingSelection(resourceId, stay)],
          skiSelections: [], liftSelections: [], equipmentSelections: [], packageSelections: [],
        })
        return quote.items[0].dailyPrices
      } catch (error) {
        // A blocked night invalidates the entire range. Split only on availability errors.
        if (!(error instanceof AppError) || !['RESOURCE_NOT_OPEN', 'BOOKING_CONFLICT'].includes(error.code)) throw error
        if (length === 1) return []
        const half = Math.floor(length / 2)
        const left = await readWeek(arrivalDate, half)
        return left.concat(await readWeek(addDays(arrivalDate, half), length - half))
      }
    }
    void readWeek(start, 7).then(days => {
      if (active) setPrices(days)
    }).catch(() => { if (active) setFailed(true) })
    return () => { active = false }
  }, [resourceId, search, start, retry])

  function move(days: number) {
    setFailed(false)
    setPrices(null)
    if (days) setOffset(offset + days)
    else setRetry(value => value + 1)
  }

  return <section className="stay-week" aria-label="每晚价格">
    <header>
      <Button disabled={!offset} onClick={() => move(-7)}>前七天</Button>
      <strong aria-live="polite">{start} 起</strong>
      <Button onClick={() => move(7)}>后七天</Button>
    </header>
    <p>每晚参考价 · 选择新的到店日，保留原住宿晚数并重新报价。</p>
    {failed ? <p role="alert">比价暂不可用 <Button onClick={() => move(0)}>重试</Button></p>
      : !prices ? <p role="status">正在查询每晚价格…</p>
        : <div className="stay-days">
          {Array.from({ length: 7 }, (_, i) => {
            const date = addDays(start, i)
            const day = prices.find(item => item.serviceDate === date)
            const weekday = '日一二三四五六'[new Date(date).getUTCDay()]
            return <button type="button" key={date} disabled={!day} aria-pressed={date === search.arrivalDate}
              onClick={() => onSelect(shiftStay(search, offset + i))}>
              <time dateTime={date}>{date.slice(5).replace('-', '/')} <span>周{weekday}</span></time>
              <b>{day ? formatCny(day.amount).replace(/\.00$/, '') : '不可订'}</b>
              {day && <span>{day.explanation.split('（')[0]}</span>}
            </button>
          })}
        </div>}
  </section>
}
