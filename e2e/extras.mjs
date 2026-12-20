// 추가 기능(F4 찜, F5 후기) 검증: ① 두 사용자 간 REST 격리 ② 브라우저 화면 흐름.
// 사용: node e2e/extras.mjs [스크린샷 폴더]
//   BASE_URL  (기본 http://localhost:8080/seoulgyeol),  PW_MODULE (playwright 모듈 경로, 선택)
import fs from 'node:fs'
import path from 'node:path'
import { pathToFileURL } from 'node:url'

const { chromium } = await import(process.env.PW_MODULE ? pathToFileURL(process.env.PW_MODULE).href : 'playwright')

const BASE = process.env.BASE_URL ?? 'http://localhost:8080/seoulgyeol'
const ORIGIN = new URL(BASE).origin
const OUT = process.argv[2] ?? path.resolve('e2e/out-extras')
fs.mkdirSync(OUT, { recursive: true })

const results = []
const consoleErrors = []
const check = (name, ok, detail = '') => {
  results.push({ name, ok })
  console.log(`${ok ? 'PASS' : 'FAIL'}  ${name}${detail ? '  → ' + detail : ''}`)
}

const stamp = Date.now()
const PASSWORD = 'Test1234!'
const browser = await chromium.launch()

// 가입까지 마친 브라우저 컨텍스트
async function newUser(tag, nickname) {
  const ctx = await browser.newContext({ viewport: { width: 1440, height: 900 }, locale: 'ko-KR', extraHTTPHeaders: { Origin: ORIGIN } })
  const page = await ctx.newPage()
  page.on('console', (m) => m.type() === 'error' && !m.text().includes('Failed to load resource') && consoleErrors.push(m.text()))
  page.on('pageerror', (e) => consoleErrors.push(String(e)))
  const email = `${tag}${stamp}@example.com`
  await page.goto(`${BASE}/signup`)
  await page.fill('#email', email)
  await page.fill('#nickname', nickname)
  await page.fill('#password', PASSWORD)
  await page.fill('#confirm', PASSWORD)
  await Promise.all([page.waitForURL((u) => !u.pathname.endsWith('/signup')), page.getByRole('button', { name: '가입하기' }).click()])
  return { ctx, page, email }
}

const A = await newUser('xa', '에이')
const B = await newUser('xb', '비')
const eventsRes = await A.page.request.get(`${BASE}/api/events?size=1`)
const eventId = (await eventsRes.json()).items[0].id
const jsonHeaders = { 'Content-Type': 'application/json; charset=UTF-8' }

// ───────────── ① REST: 응답 코드와 사용자 격리 ─────────────
const favA = await A.page.request.post(`${BASE}/api/favorites`, { data: { eventId }, headers: jsonHeaders })
const favAJson = await favA.json()
check('A: POST /api/favorites → 201', favA.status() === 201 && favAJson.eventId === eventId)
check('A: 중복 찜 → 409', (await A.page.request.post(`${BASE}/api/favorites`, { data: { eventId }, headers: jsonHeaders })).status() === 409)
check('A: 없는 행사 찜 → 404', (await A.page.request.post(`${BASE}/api/favorites`, { data: { eventId: 99999999 }, headers: jsonHeaders })).status() === 404)
check('A: eventId 없는 본문 → 400', (await A.page.request.post(`${BASE}/api/favorites`, { data: {}, headers: jsonHeaders })).status() === 400)

const revA = await A.page.request.post(`${BASE}/api/reviews`, { data: { eventId, rating: 5, comment: 'A 의 비공개 후기' }, headers: jsonHeaders })
const revAJson = await revA.json()
check('A: POST /api/reviews → 201', revA.status() === 201 && revAJson.rating === 5)
check('A: 별점 9 → 400', (await A.page.request.post(`${BASE}/api/reviews`, { data: { eventId, rating: 9 }, headers: jsonHeaders })).status() === 400)
const dupRev = await A.page.request.post(`${BASE}/api/reviews`, { data: { eventId, rating: 4 }, headers: jsonHeaders })
check('A: 같은 행사 후기 중복 → 409', dupRev.status() === 409)

check('B: GET /api/favorites 에 A 의 찜이 없다', (await (await B.page.request.get(`${BASE}/api/favorites`)).json()).favorites.length === 0)
check('B: GET /api/reviews 에 A 의 후기가 없다', (await (await B.page.request.get(`${BASE}/api/reviews`)).json()).reviews.length === 0)
check('B: A 의 후기 조회 → 404', (await B.page.request.get(`${BASE}/api/reviews/${revAJson.id}`)).status() === 404)
check('B: A 의 후기 수정 → 404', (await B.page.request.put(`${BASE}/api/reviews/${revAJson.id}`, { data: { rating: 1, comment: '탈취' }, headers: jsonHeaders })).status() === 404)
check('B: A 의 후기 삭제 → 404', (await B.page.request.delete(`${BASE}/api/reviews/${revAJson.id}`)).status() === 404)
check('B: A 의 찜 해제 → 404', (await B.page.request.delete(`${BASE}/api/favorites/${favAJson.id}`)).status() === 404)
const stillRev = await (await A.page.request.get(`${BASE}/api/reviews/${revAJson.id}`)).json()
check('A 의 후기는 그대로 유지', stillRev.rating === 5 && stillRev.comment === 'A 의 비공개 후기')

const anon = await browser.newContext({ extraHTTPHeaders: { Origin: ORIGIN } })
check('비로그인 GET /api/favorites → 401', (await anon.request.get(`${BASE}/api/favorites`)).status() === 401)
check('비로그인 POST /api/reviews → 401', (await anon.request.post(`${BASE}/api/reviews`, { data: { eventId, rating: 5 }, headers: jsonHeaders })).status() === 401)
const anonPage = await anon.newPage()
await anonPage.goto(`${BASE}/my/favorites`)
check('비로그인 /my/favorites → 로그인 화면', anonPage.url().includes('/login'))
await anonPage.goto(`${BASE}/my/reviews`)
check('비로그인 /my/reviews → 로그인 화면', anonPage.url().includes('/login'))
await anon.close()

// A 의 데이터 정리 → 화면 시험은 깨끗한 상태에서
await A.page.request.delete(`${BASE}/api/favorites/${favAJson.id}`)
await A.page.request.delete(`${BASE}/api/reviews/${revAJson.id}`)
await B.ctx.close()

// ───────────── ② 화면 흐름 (사용자 A) ─────────────
const page = A.page
const shot = (name) => page.screenshot({ path: path.join(OUT, `${name}.png`) })

check('내비게이션에 내 찜·내 후기 메뉴', (await page.getByRole('link', { name: '내 찜' }).isVisible()) && (await page.getByRole('link', { name: '내 후기' }).isVisible()))
await page.getByRole('link', { name: '내 찜' }).click()
await page.getByText('아직 찜한 행사가 없어요').waitFor()
check('내 찜: 빈 상태 안내', true)
await shot('F4_01_favorites_empty')
await page.getByRole('link', { name: '내 후기' }).click()
await page.getByText('아직 남긴 후기가 없어요').waitFor()
check('내 후기: 빈 상태 안내', true)
await shot('F5_01_reviews_empty')

await page.goto(`${BASE}/events`)
await page.locator('.sg-event-card').first().click()
await page.waitForURL('**/events/detail**')
const title = await page.locator('h1').first().innerText()
await page.getByRole('button', { name: '♡ 찜하기' }).click()
await page.getByRole('button', { name: '♥ 찜한 행사' }).waitFor()
check('찜하기 → 찜한 상태로 전환(서버 저장 후 새로고침)', true)
await shot('F4_02_detail_favorited')

await page.getByRole('link', { name: '내 찜' }).click()
await page.waitForSelector('[data-fav-item]')
check('내 찜 목록에 행사 표시', (await page.locator('[data-fav-item]').innerText()).includes(title))
await shot('F4_03_favorites_list')

await page.goBack()
await page.click('#review-open')
await page.getByRole('button', { name: '후기 등록' }).click()
check('후기: 별점 없이 등록 → 오류', await page.getByText('별점을 1~5점 중에서 선택해 주세요.').isVisible())
await shot('F5_02_review_invalid')
await page.getByRole('radio', { name: '4점' }).click()
await page.fill('#comment-new', '가'.repeat(301))
await page.getByRole('button', { name: '후기 등록' }).click()
check('후기: 한줄평 301자 → 오류', await page.getByText(/300자 이하/).isVisible())
await page.fill('#comment-new', '분위기가 좋았어요 😀 한글 후기')
await page.getByRole('button', { name: '후기 등록' }).click()
await page.getByRole('img', { name: '별점 5점 만점에 4점' }).waitFor()
check('후기 등록 → 별점·한줄평 표시', await page.locator('.sg-plan-memo', { hasText: '분위기가 좋았어요 😀 한글 후기' }).isVisible())
await shot('F5_03_review_saved')

await page.getByRole('link', { name: '내 후기' }).click()
await page.waitForSelector('[data-review-id]')
check('내 후기 목록에 후기 표시', (await page.locator('[data-review-id]').innerText()).includes('분위기가 좋았어요'))
await shot('F5_04_reviews_list')
await page.getByRole('button', { name: '수정' }).click()
await page.getByRole('radio', { name: '5점' }).click()
await page.fill('textarea[name=comment]', '다시 가고 싶어요')
await page.getByRole('button', { name: '후기 수정' }).click()
await page.getByRole('img', { name: '별점 5점 만점에 5점' }).waitFor()
check('후기 수정 반영', await page.locator('.sg-plan-memo', { hasText: '다시 가고 싶어요' }).isVisible())
await shot('F5_05_review_edited')
await page.getByRole('button', { name: '삭제' }).first().click()
await page.getByRole('alertdialog').waitFor()
await shot('F5_06_review_delete_confirm')
await page.getByRole('alertdialog').getByRole('button', { name: '삭제' }).click()
await page.getByText('아직 남긴 후기가 없어요').waitFor()
check('후기 삭제 후 빈 상태', true)

await page.getByRole('link', { name: '내 찜' }).click()
await page.waitForSelector('[data-fav-item]')
await page.getByRole('button', { name: '찜 해제' }).click()
await page.getByText('아직 찜한 행사가 없어요').waitFor()
check('찜 해제 후 빈 상태', true)
await shot('F4_04_favorite_removed')

for (const [name, w, h] of [['mobile', 390, 844], ['tablet', 768, 1024]]) {
  await page.setViewportSize({ width: w, height: h })
  await page.goto(`${BASE}/events`)
  await page.locator('.sg-event-card').first().click()
  await page.waitForURL('**/events/detail**')
  const overflow = await page.evaluate(() => document.documentElement.scrollWidth > window.innerWidth + 1)
  check(`상세(찜·후기) ${w}px: 가로 스크롤 없음`, !overflow)
  await shot(`F45_responsive_${name}_${w}`)
}

check('콘솔 에러/페이지 에러 없음', consoleErrors.length === 0, consoleErrors.slice(0, 3).join(' | '))
await browser.close()

const failed = results.filter((r) => !r.ok)
console.log(`\n${results.length - failed.length}/${results.length} 통과`)
console.log('생성된 테스트 계정: ' + [A.email, B.email].join(', '))
process.exit(failed.length ? 1 : 0)
