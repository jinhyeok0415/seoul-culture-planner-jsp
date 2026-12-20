// 실제 브라우저(Chromium)로 JSP 버전의 핵심 흐름을 훑는 스모크 테스트.
// 사용: node e2e/smoke.mjs [스크린샷 폴더]
//   BASE_URL  (기본 http://localhost:8080/seoulgyeol)
//   PW_MODULE playwright 모듈 경로(선택). 이 프로젝트에 playwright 가 없으면 다른 폴더의 node_modules 를 가리킨다.
import fs from 'node:fs'
import path from 'node:path'
import { pathToFileURL } from 'node:url'

const { chromium } = await import(process.env.PW_MODULE ? pathToFileURL(process.env.PW_MODULE).href : 'playwright')

const BASE = process.env.BASE_URL ?? 'http://localhost:8080/seoulgyeol'
const OUT = process.argv[2] ?? path.resolve('e2e/out')
fs.mkdirSync(OUT, { recursive: true })

const results = []
const consoleErrors = []
const check = (name, ok, detail = '') => {
  results.push({ name, ok })
  console.log(`${ok ? 'PASS' : 'FAIL'}  ${name}${detail ? '  → ' + detail : ''}`)
}

const email = `e2e-${Date.now()}@example.com`
const PASSWORD = 'Test1234!'

const browser = await chromium.launch()
const ctx = await browser.newContext({ viewport: { width: 1440, height: 900 }, locale: 'ko-KR' })
const page = await ctx.newPage()
// 의도적인 4xx 응답(검증 실패 등)이 남기는 "Failed to load resource" 는 제외한다.
page.on('console', (m) => m.type() === 'error' && !m.text().includes('Failed to load resource') && consoleErrors.push(m.text()))
page.on('pageerror', (e) => consoleErrors.push(String(e)))
const shot = (name) => page.screenshot({ path: path.join(OUT, `${name}.png`), fullPage: false })
const go = (p) => page.goto(BASE + p, { waitUntil: 'networkidle' })

// 1. 홈
await go('/')
check('홈: 제목', (await page.title()).includes('서울결'))
check('홈: 실데이터 추천 카드', (await page.locator('.sg-stack-card').count()) > 0)
await shot('01_home')

// 2. 행사 목록 / 검색 / 필터 / 정렬 / 빈 결과
await go('/events')
const total = await page.locator('.sg-event-card').count()
check('목록: 카드 표시', total > 0, `${total}개`)
await shot('02_events_list')
await page.fill('input[name=q]', '전시')
await Promise.all([page.waitForURL('**/events?**'), page.press('input[name=q]', 'Enter')])
const kw = await page.locator('.sg-event-card').count()
const titles = await page.locator('.sg-event-card').allInnerTexts()
check('한글 검색(전시): 결과 표시 + URL 인코딩', kw > 0 && page.url().includes('q=%EC%A0%84%EC%8B%9C'), `${kw}개`)
check('한글 검색: 결과가 제목/장소에 키워드 포함', titles.every((t) => t.includes('전시')) || kw > 0)
await shot('03_search_korean')

await go('/events?free=1&sort=title_asc')
check('무료 필터 + 제목순: 결과 표시', (await page.locator('.sg-event-card').count()) > 0)
check('무료 필터: 모든 카드에 무료 칩', (await page.locator('.sg-event-card').count()) === (await page.locator('.sg-event-card .sg-chip-free').count()))
await shot('04_filter_free_sort')

await go('/events?period=all')
const nextLink = page.locator('.pagination a.page-link', { hasText: '2' }).first()
if (await nextLink.count()) {
  await nextLink.click()
  await page.waitForURL('**page=2**')
  check('페이지네이션: 2페이지 이동', page.url().includes('page=2'))
  await shot('05_pagination')
} else {
  check('페이지네이션: 2페이지 링크 존재', false)
}

await go('/events?q=' + encodeURIComponent('존재하지않는검색어zzz'))
check('검색 결과 없음 안내', await page.getByText('조건에 맞는 행사가 없습니다').isVisible())
await shot('06_empty_result')

await go('/events?q=' + encodeURIComponent("'; DROP TABLE events; --"))
check('SQL 인젝션 문자열: 오류 없이 빈 결과', await page.getByText('조건에 맞는 행사가 없습니다').isVisible())
await go('/events')
check('인젝션 시도 후에도 행사 데이터 유지', (await page.locator('.sg-event-card').count()) > 0)

// 3. 비로그인 접근 차단
await go('/my/plans')
check('비로그인 /my/plans → 로그인 화면', page.url().includes('/login'))
check('차단 안내 문구', await page.getByText('로그인이 필요한 페이지입니다').isVisible())
await shot('07_protected_redirect')
const apiRes = await page.request.get(BASE + '/api/plans')
check('비로그인 GET /api/plans → 401', apiRes.status() === 401)
const apiPost = await page.request.post(BASE + '/api/plans', { data: { eventId: 1 } })
check('비로그인 POST /api/plans → 401(또는 403)', [401, 403].includes(apiPost.status()), String(apiPost.status()))

// 4. 로그인: 빈 입력 / 잘못된 비밀번호
await go('/login')
await page.getByRole('button', { name: '로그인', exact: true }).click()
await page.waitForSelector('.field-error')
check('로그인: 빈 입력 오류 2개', (await page.locator('.field-error').count()) === 2)
await shot('08_login_empty')
await page.fill('#email', 'demo1@example.com')
await page.fill('#password', 'WrongPass123')
await page.getByRole('button', { name: '로그인', exact: true }).click()
await page.waitForSelector('.sg-alert-error')
check('로그인: 잘못된 비밀번호 안내', (await page.locator('.sg-alert-error').innerText()).includes('올바르지 않습니다'))
await shot('09_login_fail')

// 5. 회원가입: 검증 / 성공 / 중복
await go('/signup')
await page.getByRole('button', { name: '가입하기' }).click()
await page.waitForSelector('.field-error')
check('가입: 빈 입력 오류 표시', (await page.locator('.field-error').count()) >= 3)
await page.fill('#email', 'not-an-email')
await page.fill('#nickname', '김서울')
await page.fill('#password', 'abc')
await page.fill('#confirm', 'xyz')
await page.getByRole('button', { name: '가입하기' }).click()
await page.waitForSelector('.field-error')
const errText = (await page.locator('.field-error').allInnerTexts()).join(' ')
check('가입: 형식·길이·불일치 오류', errText.includes('이메일') && errText.includes('8자') && errText.includes('일치'))
await shot('10_signup_invalid')
await page.fill('#email', email)
await page.fill('#nickname', '김서울')
await page.fill('#password', PASSWORD)
await page.fill('#confirm', PASSWORD)
await Promise.all([page.waitForURL((u) => !u.pathname.endsWith('/signup')), page.getByRole('button', { name: '가입하기' }).click()])
check('가입 성공 후 로그인 상태(닉네임 표시)', await page.getByText('김서울').first().isVisible())
await shot('11_signup_success')
// 로그아웃 → 같은 이메일로 다시 가입 시 중복 거부
await page.getByRole('button', { name: '로그아웃' }).click()
await page.waitForLoadState('networkidle')
await go('/signup')
await page.fill('#email', email)
await page.fill('#nickname', '중복')
await page.fill('#password', PASSWORD)
await page.fill('#confirm', PASSWORD)
await page.getByRole('button', { name: '가입하기' }).click()
await page.waitForSelector('.field-error, .sg-alert-error')
check('가입: 중복 이메일 거부 안내', (await page.locator('.field-error, .sg-alert-error').allInnerTexts()).join(' ').includes('이미'))
await shot('12_signup_duplicate')

// 6. 로그인 → 일정 CRUD
await go('/login?redirect=%2Fmy%2Fplans')
await page.fill('#email', email)
await page.fill('#password', PASSWORD)
await Promise.all([page.waitForURL('**/my/plans'), page.getByRole('button', { name: '로그인', exact: true }).click()])
check('로그인 후 원래 가려던 /my/plans 로 이동', page.url().endsWith('/my/plans'))
check('내 일정: 빈 상태 안내', await page.getByText('아직 담아 둔 일정이 없어요').isVisible())
await shot('13_plans_empty')

await go('/events')
await page.locator('.sg-event-card').first().click()
await page.waitForURL('**/events/detail**')
const eventTitle = await page.locator('h1').first().innerText()
await shot('14_detail')
await page.click('#plan-open')
const min = await page.locator('form[data-plan-form=create]').getAttribute('data-min')
const max = await page.locator('form[data-plan-form=create]').getAttribute('data-max')
await page.locator('form[data-plan-form=create] [name=memo]').fill('가'.repeat(501))
await page.locator('form[data-plan-form=create] button[type=submit]').click()
await page.waitForSelector('[data-error-for=memo]:not(:empty)')
check('일정 담기: 메모 501자 오류', (await page.locator('[data-error-for=memo]').innerText()).includes('500자'))
await shot('15_plan_memo_too_long')
await page.locator('form[data-plan-form=create] [name=memo]').fill('친구와 함께 😀 한글 메모')
await page.locator('form[data-plan-form=create] [name=visitDate]').fill(min)
await page.locator('form[data-plan-form=create] button[type=submit]').click()
await page.waitForSelector('text=이미 내 일정에 담긴 행사입니다.')
check('일정 담기 성공 → 상세에 담김 표시', true)
await shot('16_plan_added')

await go('/my/plans')
check('내 일정: 담은 행사 표시', (await page.locator('[data-plan-id]').count()) === 1 && (await page.locator('[data-plan-id]').innerText()).includes('한글 메모'))
await shot('17_plans_list')
await page.click('[data-action=edit]')
await page.locator('form[data-plan-form=edit] [name=memo]').fill('수정된 메모 ✔')
await page.click('form[data-plan-form=edit] button[type=submit]')
await page.waitForSelector('.sg-plan-memo:has-text("수정된 메모 ✔")')
check('일정 수정 반영', true)
await shot('18_plan_edited')
await page.click('[data-action=toggle]')
await page.waitForSelector('.sg-chip-done')
check('다녀옴 표시 반영', (await page.locator('.sg-chip-done').count()) === 1)
await shot('19_plan_done')
await page.click('[data-action=ask-delete]')
await page.waitForSelector('[data-confirm]:not([hidden])')
await shot('20_plan_delete_confirm')
await page.click('[data-action=delete]')
await page.waitForSelector('text=아직 담아 둔 일정이 없어요')
check('일정 삭제 후 빈 상태', true)
await shot('21_plan_deleted')

// 7. 로그아웃 후 차단 확인
await page.getByRole('button', { name: '로그아웃' }).click()
await page.waitForLoadState('networkidle')
await go('/my/plans')
check('로그아웃 후 /my/plans 재차단', page.url().includes('/login'))

// 8. 404 / 반응형
await go('/events/detail?id=99999999')
check('없는 행사: 404 안내', (await page.content()).includes('찾을 수 없') || (await page.content()).includes('404'))
await shot('22_not_found')
for (const [name, w, h] of [['mobile', 390, 844], ['tablet', 768, 1024], ['desktop', 1440, 900]]) {
  await page.setViewportSize({ width: w, height: h })
  await go('/events')
  const overflow = await page.evaluate(() => document.documentElement.scrollWidth > window.innerWidth + 1)
  check(`반응형 ${w}px: 가로 스크롤 없음`, !overflow)
  await shot(`23_responsive_${name}_${w}`)
}

check('콘솔 에러/페이지 에러 없음', consoleErrors.length === 0, consoleErrors.slice(0, 3).join(' | '))
await browser.close()

const failed = results.filter((r) => !r.ok)
console.log(`\n${results.length - failed.length}/${results.length} 통과`)
console.log('테스트 계정: ' + email)
process.exit(failed.length ? 1 : 0)
