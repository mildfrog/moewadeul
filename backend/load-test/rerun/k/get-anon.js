// 로그인하지 않고 GET 경로 하나를 반복 조회한다(TS-046 글 목록). 환경 변수: BASE_URL, GET_PATH, VUS(기본 300), DURATION(기본 2m)
// 요청마다 1~3초 무작위로 쉰다(#526의 spot-detail-one.js와 같은 모양).
import http from 'k6/http';
import { check, sleep } from 'k6';
const BASE_URL = (__ENV.BASE_URL || 'http://localhost:8080').replace(/\/$/, '');
export const options = {
    scenarios: { get: { executor: 'constant-vus', vus: Number(__ENV.VUS || 300), duration: __ENV.DURATION || '2m' } },
    thresholds: { 'http_req_duration{name:target}': ['max>=0'] },
};
export default function () {
    const res = http.get(`${BASE_URL}${__ENV.GET_PATH}`, { tags: { name: 'target' } });
    check(res, { '200': (r) => r.status === 200 });
    sleep(1 + Math.random() * 2);
}
