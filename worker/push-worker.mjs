import pg from 'pg'
import webpush from 'web-push'

const { Client } = pg
const SITE = process.env.SITE_URL || 'https://mora05-tech.github.io/tabadel/'

webpush.setVapidDetails(process.env.VAPID_SUBJECT, process.env.VAPID_PUBLIC, process.env.VAPID_PRIVATE)

const client = new Client({ connectionString: process.env.DATABASE_URL, ssl: { rejectUnauthorized: false } })
await client.connect()

const pending = (await client.query(`
  select n.id, n.user_id, n.type, n.data, p.is_suspended
  from notifications n
  join profiles p on p.id = n.user_id
  where n.pushed_at is null and n.created_at > now() - interval '6 hours'
  order by n.created_at asc
  limit 300`)).rows

if (!pending.length) {
  console.log('nothing pending')
  await client.end()
  process.exit(0)
}

const exIds = [...new Set(pending.map((n) => n.data?.exchange_id).filter(Boolean))]
const exRows = exIds.length ? (await client.query('select id, status from exchanges where id = any($1::uuid[])', [exIds])).rows : []
const exMap = new Map(exRows.map((r) => [r.id, r.status]))

const msgIds = [...new Set(pending.map((n) => n.data?.message_id).filter(Boolean))]
const msgRows = msgIds.length ? (await client.query('select id from messages where id = any($1::uuid[])', [msgIds])).rows : []
const msgSet = new Set(msgRows.map((r) => r.id))

function copy(n) {
  const ex = n.data?.exchange_id
  const exUrl = ex ? `${SITE}#/exchange/${ex}` : `${SITE}#/notifications`
  switch (n.type) {
    case 'message':
      return { title: 'رسالة جديدة', body: 'عندك رسالة جديدة في تبادل جاري.', url: exUrl, tag: `ex-${ex}` }
    case 'exchange_request':
      return { title: 'طلب تبادل جديد', body: 'حد بعتلك طلب تبادل. افتحه وقرر.', url: `${SITE}#/inbox`, tag: 'inbox' }
    case 'exchange_rejected':
      return { title: 'تم رفض طلب التبادل', body: 'الطلب اتقفل. تقدر تجرب حد تاني.', url: `${SITE}#/inbox`, tag: 'inbox' }
    case 'exchange_accepted':
      return { title: 'تم قبول طلبك', body: 'مساحة التبادل جاهزة. ابدأوا.', url: exUrl, tag: `ex-${ex}` }
    case 'exchange_status':
      return { title: 'تحديث في التبادل', body: 'حالة التبادل اتغيرت. افتحها.', url: exUrl, tag: `ex-${ex}` }
    case 'exchange_confirmation':
      return { title: 'الطرف التاني أكّد الإتمام', body: 'محتاج تأكيدك انت كمان.', url: exUrl, tag: `ex-${ex}` }
    case 'exchange_completed':
      return { title: 'التبادل اكتمل', body: 'يمكنكم تقييم بعض الآن.', url: exUrl, tag: `ex-${ex}` }
    case 'exchange_ended':
      return { title: 'تم إنهاء التبادل', body: 'التبادل اتقفل. التفاصيل في الإشعارات.', url: exUrl, tag: `ex-${ex}` }
    case 'moderation':
      return {
        title: 'إجراء على حسابك',
        body: n.data?.moderation === 'suspend' ? 'حسابك موقوف. راجع الإشعارات.' : 'فيه تحذير على حسابك. راجع الإشعارات.',
        url: `${SITE}#/notifications`,
        tag: 'moderation',
      }
    default:
      return { title: 'تبادل', body: 'عندك تحديث جديد.', url: `${SITE}#/notifications`, tag: 'tabadel' }
  }
}

function stale(n) {
  const ex = n.data?.exchange_id
  if (ex && !exMap.has(ex)) return 'exchange-gone'
  const mid = n.data?.message_id
  if (mid && !msgSet.has(mid)) return 'message-gone'
  if (n.type === 'message' && ex && exMap.get(ex) === 'cancelled') return 'exchange-cancelled'
  if (n.is_suspended) return 'suspended'
  return null
}

const users = [...new Set(pending.map((n) => n.user_id))]
const subs = (await client.query(
  'select id, user_id, endpoint, p256dh, auth from push_subscriptions where user_id = any($1::uuid[]) and failed_at is null',
  [users],
)).rows
const byUser = new Map()
for (const s of subs) {
  if (!byUser.has(s.user_id)) byUser.set(s.user_id, [])
  byUser.get(s.user_id).push(s)
}

let sent = 0, dead = 0, skipped = 0
const done = []

for (const n of pending) {
  const why = stale(n)
  if (why) {
    console.log(`skip ${n.id} (${n.type}): ${why}`)
    skipped++
    done.push(n.id)
    continue
  }
  const list = byUser.get(n.user_id) || []
  if (!list.length) { done.push(n.id); continue }

  const payload = JSON.stringify(copy(n))
  for (const s of list) {
    try {
      await webpush.sendNotification({ endpoint: s.endpoint, keys: { p256dh: s.p256dh, auth: s.auth } }, payload, { TTL: 3600, urgency: 'high' })
      sent++
      await client.query('update push_subscriptions set last_ok_at = now() where id = $1', [s.id])
    } catch (e) {
      const code = e?.statusCode
      if (code === 404 || code === 410) {
        dead++
        await client.query('delete from push_subscriptions where id = $1', [s.id])
      } else {
        console.log(`push error ${code || ''} ${e?.body || e?.message}`.slice(0, 200))
        if (code === 403) await client.query('update push_subscriptions set failed_at = now() where id = $1', [s.id])
      }
    }
  }
  done.push(n.id)
}

if (done.length) {
  await client.query('update notifications set pushed_at = now() where id = any($1::uuid[])', [done])
}

console.log(`notifications=${pending.length} pushed=${sent} skipped=${skipped} dead_subscriptions=${dead}`)
await client.end()
