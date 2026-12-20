/* 서울결 JSP 버전 — 화면 동작 (바닐라 JS). 데이터 변경은 모두 REST API(JSON)를 fetch 로 호출한다. */
(function () {
  'use strict';

  var MEMO_MAX = 500;

  /** JSON 요청 도우미: { status, data } 를 돌려준다. 네트워크 오류면 status 0. */
  function api(url, method, body) {
    var opts = { method: method, credentials: 'same-origin', headers: { 'Accept': 'application/json' } };
    if (body !== undefined) {
      opts.headers['Content-Type'] = 'application/json; charset=UTF-8';
      opts.body = JSON.stringify(body);
    }
    return fetch(url, opts).then(function (res) {
      return res.json().catch(function () { return {}; }).then(function (data) {
        return { status: res.status, data: data };
      });
    }).catch(function () {
      return { status: 0, data: { error: '네트워크 연결을 확인해 주세요.' } };
    });
  }

  function qs(root, sel) { return root.querySelector(sel); }

  function show(el, text) {
    if (!el) return;
    el.textContent = text || '';
    if (el.hasAttribute('hidden') !== !text) {
      if (text) el.removeAttribute('hidden'); else el.setAttribute('hidden', '');
    }
  }

  function codePoints(s) { return Array.from(s).length; }

  /* 포스터 이미지 로드 실패 시 대체 이미지 표시 (인라인 onerror 대신 이벤트 위임 대신 캡처) */
  document.addEventListener('error', function (e) {
    var img = e.target;
    if (img && img.tagName === 'IMG' && img.hasAttribute('data-poster')) {
      img.setAttribute('hidden', '');
      var fb = img.nextElementSibling;
      if (fb) fb.removeAttribute('hidden');
    }
  }, true);

  /* 최신 데이터 가져오기 (서울 API → MySQL 수집) */
  var syncBtn = document.getElementById('sync-btn');
  if (syncBtn) {
    syncBtn.addEventListener('click', function () {
      var msg = document.getElementById('sync-msg');
      syncBtn.disabled = true;
      syncBtn.textContent = '서울시에서 가져오는 중…';
      msg.textContent = '';
      msg.classList.remove('text-danger');
      api(syncBtn.getAttribute('data-sync-url'), 'POST').then(function (r) {
        syncBtn.disabled = false;
        syncBtn.textContent = '최신 행사 데이터 가져오기';
        if (r.status === 200) {
          msg.textContent = r.data.message;
          if (!r.data.skipped) setTimeout(function () { location.reload(); }, 1200);
        } else {
          msg.classList.add('text-danger');
          msg.textContent = r.data.error || '최신 데이터를 가져오지 못했습니다.';
        }
      });
    });
  }

  /* 일정 폼 (등록 / 수정 공용) */
  function setupPlanForm(form) {
    var mode = form.getAttribute('data-plan-form');
    var memo = qs(form, '[name=memo]');
    var counter = qs(form, '[data-count-for=memo]');
    var min = form.getAttribute('data-min');
    var max = form.getAttribute('data-max');

    function updateCount() {
      var n = codePoints(memo.value);
      counter.textContent = n + ' / ' + MEMO_MAX + '자';
    }
    memo.addEventListener('input', updateCount);
    updateCount();

    function fieldError(name, text) { show(qs(form, '[data-error-for=' + name + ']'), text); }

    form.addEventListener('submit', function (e) {
      e.preventDefault();
      var visitDate = qs(form, '[name=visitDate]').value;
      var memoText = memo.value.trim();
      fieldError('visitDate', '');
      fieldError('memo', '');
      show(qs(form, '[data-form-error]'), '');

      // 서버가 다시 검증하지만, 빠른 안내를 위해 브라우저에서도 확인한다.
      var bad = false;
      if (visitDate && (visitDate < min || visitDate > max)) {
        fieldError('visitDate', '방문일은 행사 기간(' + min + ' ~ ' + max + ') 안이어야 합니다.');
        bad = true;
      }
      if (codePoints(memoText) > MEMO_MAX) {
        fieldError('memo', '메모는 ' + MEMO_MAX + '자 이하로 입력해 주세요. (현재 ' + codePoints(memoText) + '자)');
        bad = true;
      }
      if (bad) return;

      var btn = qs(form, 'button[type=submit]');
      btn.disabled = true;
      var request;
      if (mode === 'create') {
        request = api(form.getAttribute('data-api'), 'POST',
          { eventId: Number(form.getAttribute('data-event-id')), visitDate: visitDate, memo: memoText });
      } else {
        var item = form.closest('[data-plan-id]');
        request = api(item.getAttribute('data-api'), 'PUT', { visitDate: visitDate, memo: memoText });
      }
      request.then(function (r) {
        if (r.status === 200 || r.status === 201) {
          location.reload();
          return;
        }
        btn.disabled = false;
        var errors = r.data.errors || {};
        if (errors.visitDate) fieldError('visitDate', errors.visitDate);
        if (errors.memo) fieldError('memo', errors.memo);
        if (r.status === 401) {
          location.href = document.querySelector('.sg-brand').getAttribute('href') + 'login?reason=protected';
          return;
        }
        if (!errors.visitDate && !errors.memo) show(qs(form, '[data-form-error]'), errors.form || r.data.error || '저장하지 못했습니다.');
      });
    });
  }
  document.querySelectorAll('form[data-plan-form]').forEach(setupPlanForm);

  /* 행사 상세: 일정 담기 폼 열고 닫기 */
  var openBtn = document.getElementById('plan-open');
  var wrap = document.getElementById('plan-form-wrap');
  if (openBtn && wrap) {
    openBtn.addEventListener('click', function () {
      wrap.removeAttribute('hidden');
      openBtn.setAttribute('hidden', '');
      qs(wrap, 'input').focus();
    });
    document.getElementById('plan-cancel').addEventListener('click', function () {
      wrap.setAttribute('hidden', '');
      openBtn.removeAttribute('hidden');
    });
  }

  /* 별점 입력: 별 버튼을 누르면 data-value 와 표시를 갱신한다 */
  document.querySelectorAll('[data-stars]').forEach(function (group) {
    group.addEventListener('click', function (e) {
      var star = e.target.closest('.sg-star');
      if (!star) return;
      var value = Number(star.getAttribute('data-value'));
      group.setAttribute('data-value', String(value));
      group.querySelectorAll('.sg-star').forEach(function (s) {
        var n = Number(s.getAttribute('data-value'));
        s.classList.toggle('on', n <= value);
        s.setAttribute('aria-checked', String(n === value));
      });
    });
  });

  /* 찜 토글 (행사 상세) */
  var favBtn = document.getElementById('fav-btn');
  if (favBtn) {
    favBtn.addEventListener('click', function () {
      var favId = favBtn.getAttribute('data-fav-id');
      var err = document.getElementById('fav-error');
      show(err, '');
      favBtn.disabled = true;
      var request = favId
        ? api(favBtn.getAttribute('data-api') + '/' + favId, 'DELETE')
        : api(favBtn.getAttribute('data-api'), 'POST', { eventId: Number(favBtn.getAttribute('data-event-id')) });
      request.then(function (r) {
        if (r.status === 200 || r.status === 201) { location.reload(); return; }
        favBtn.disabled = false;
        show(err, r.data.error || '찜 상태를 바꾸지 못했습니다.');
      });
    });
  }

  /* 내 찜 목록: 찜 해제 */
  document.querySelectorAll('[data-fav-item]').forEach(function (item) {
    item.addEventListener('click', function (e) {
      var btn = e.target.closest('[data-action=remove-fav]');
      if (!btn) return;
      btn.disabled = true;
      api(item.getAttribute('data-api'), 'DELETE').then(function (r) {
        if (r.status === 200) { location.reload(); return; }
        btn.disabled = false;
        show(qs(item, '[data-action-error]'), r.data.error || '찜을 해제하지 못했습니다.');
      });
    });
  });

  /* 후기: 작성 폼 열고 닫기 (행사 상세) */
  var reviewOpen = document.getElementById('review-open');
  var reviewWrap = document.getElementById('review-form-wrap');
  if (reviewOpen && reviewWrap) {
    reviewOpen.addEventListener('click', function () {
      reviewWrap.removeAttribute('hidden');
      reviewOpen.setAttribute('hidden', '');
    });
    qs(reviewWrap, '[data-action=review-cancel]').addEventListener('click', function () {
      reviewWrap.setAttribute('hidden', '');
      reviewOpen.removeAttribute('hidden');
    });
  }

  /* 후기 폼 (작성 / 수정 공용): 브라우저에서 먼저 검증하고 REST API 로 저장한다 */
  var REVIEW_MAX = 300;
  document.querySelectorAll('form[data-review-form]').forEach(function (form) {
    var mode = form.getAttribute('data-review-form');
    var comment = qs(form, '[name=comment]');
    var counter = qs(form, '[data-count-for=comment]');
    var stars = qs(form, '[data-stars]');
    function updateCount() { counter.textContent = codePoints(comment.value) + ' / ' + REVIEW_MAX + '자'; }
    comment.addEventListener('input', updateCount);
    updateCount();

    form.addEventListener('submit', function (e) {
      e.preventDefault();
      var rating = Number(stars.getAttribute('data-value'));
      var text = comment.value.trim();
      show(qs(form, '[data-error-for=rating]'), '');
      show(qs(form, '[data-error-for=comment]'), '');
      show(qs(form, '[data-form-error]'), '');
      var bad = false;
      if (!(rating >= 1 && rating <= 5)) {
        show(qs(form, '[data-error-for=rating]'), '별점을 1~5점 중에서 선택해 주세요.');
        bad = true;
      }
      if (codePoints(text) > REVIEW_MAX) {
        show(qs(form, '[data-error-for=comment]'), '한줄평은 ' + REVIEW_MAX + '자 이하로 입력해 주세요. (현재 ' + codePoints(text) + '자)');
        bad = true;
      }
      if (bad) return;

      var btn = qs(form, 'button[type=submit]');
      btn.disabled = true;
      var request = mode === 'create'
        ? api(form.getAttribute('data-api'), 'POST', { eventId: Number(form.getAttribute('data-event-id')), rating: rating, comment: text })
        : api(form.closest('[data-review-id]').getAttribute('data-api'), 'PUT', { rating: rating, comment: text });
      request.then(function (r) {
        if (r.status === 200 || r.status === 201) { location.reload(); return; }
        btn.disabled = false;
        var errors = r.data.errors || {};
        if (errors.rating) show(qs(form, '[data-error-for=rating]'), errors.rating);
        if (errors.comment) show(qs(form, '[data-error-for=comment]'), errors.comment);
        if (!errors.rating && !errors.comment) show(qs(form, '[data-form-error]'), errors.form || r.data.error || '후기를 저장하지 못했습니다.');
      });
    });
  });

  /* 후기 항목: 수정 / 삭제 (행사 상세, 내 후기 목록 공용) */
  document.querySelectorAll('[data-review-id]').forEach(function (item) {
    var view = qs(item, '[data-view]');
    var wrap = qs(item, '[data-edit-wrap]');
    var confirmBox = qs(item, '[data-confirm]');
    var err = qs(item, '[data-action-error]');
    if (!view || !wrap || !confirmBox) return;

    function mode(name) {
      view.toggleAttribute('hidden', name !== 'view');
      wrap.toggleAttribute('hidden', name !== 'edit');
      confirmBox.toggleAttribute('hidden', name !== 'confirm');
      show(err, '');
    }

    item.addEventListener('click', function (e) {
      var btn = e.target.closest('[data-action]');
      if (!btn) return;
      var action = btn.getAttribute('data-action');
      if (action === 'edit') mode('edit');
      else if (action === 'cancel-edit' || action === 'cancel-delete') mode('view');
      else if (action === 'ask-delete') mode('confirm');
      else if (action === 'delete') {
        btn.disabled = true;
        api(item.getAttribute('data-api'), 'DELETE').then(function (r) {
          if (r.status === 200) { location.reload(); return; }
          btn.disabled = false;
          mode('view');
          show(err, r.data.error || '후기를 삭제하지 못했습니다.');
        });
      }
    });
  });

  /* 내 일정: 수정 / 상태 변경 / 삭제 */
  document.querySelectorAll('[data-plan-id]').forEach(function (item) {
    var view = qs(item, '[data-view]');
    var form = qs(item, 'form[data-plan-form=edit]');
    var confirmBox = qs(item, '[data-confirm]');
    var err = qs(item, '[data-action-error]');
    var url = item.getAttribute('data-api');

    function mode(name) {
      view.toggleAttribute('hidden', name !== 'view');
      form.toggleAttribute('hidden', name !== 'edit');
      confirmBox.toggleAttribute('hidden', name !== 'confirm');
      show(err, '');
    }

    item.addEventListener('click', function (e) {
      var btn = e.target.closest('[data-action]');
      if (!btn) return;
      var action = btn.getAttribute('data-action');

      if (action === 'edit') mode('edit');
      else if (action === 'cancel-edit') mode('view');
      else if (action === 'ask-delete') mode('confirm');
      else if (action === 'cancel-delete') mode('view');
      else if (action === 'toggle') {
        btn.disabled = true;
        api(url, 'PUT', { status: btn.getAttribute('data-next') }).then(function (r) {
          if (r.status === 200) { location.reload(); return; }
          btn.disabled = false;
          show(err, r.data.error || '상태를 바꾸지 못했습니다.');
        });
      } else if (action === 'delete') {
        btn.disabled = true;
        api(url, 'DELETE').then(function (r) {
          if (r.status === 200) { location.reload(); return; }
          btn.disabled = false;
          mode('view');
          show(err, r.data.error || '삭제하지 못했습니다.');
        });
      }
    });
  });
})();
