#!/usr/bin/env python3
"""TS-029 4초 잠금 회차의 신고 404가 어디서 나는지 응답으로 가른다. 사용: withlock.sh python3 probe404.py <검토 대기 장소 id> <ACTIVE 장소 id>.

검토 대기로 바뀐 장소와 ACTIVE 장소에 새 회원이 신고를 한 건씩 보내고, 장소 상태와 응답 본문을 함께 남긴다.
"""
import sys

import lt

lt.require_lock()
print(lt.restart_app('rerun-b108961f', False)['image_sha'])
csrf = lt.csrf_token()
for i, spot in enumerate(sys.argv[1:]):
    status = lt.sql(f"SELECT status FROM spot WHERE id = {spot}")
    session = lt.login(csrf, 'user%06d@loadtest.invalid' % (1001 + i))
    st, _, raw, _ = lt.request('POST', f'/api/bakjis/{spot}/reports', {'reason': 'CLOSED', 'content': 'probe404'}, session=session, csrf=csrf)
    print(f"spot {spot} status {status} -> {st} {raw[:300]}")
