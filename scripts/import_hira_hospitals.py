#!/usr/bin/env python3
"""
건강보험심사평가원 병원정보서비스로 우리 병원(산재 지정의료기관)에 종별·진료과목을 붙이는 SQL 을 만든다.

    # 1) 우리 병원 목록을 TSV 로 뽑는다 (컬럼: institution_code name postal_code address phone latitude longitude)
    # 2) 실행 → build/hira/hira_import.sql 생성
    python3 scripts/import_hira_hospitals.py hospitals.tsv
    # 3) 만든 SQL 을 DB 에 적용 (다시 돌려도 같은 결과 — 전부 지우고 새로 넣는다)

- 인증키는 프로젝트 루트의 `.hira-key` (커밋 금지). Encoding/Decoding 키 어느 쪽이든 된다.
- 심평원 응답은 build/hira/ 에 캐시한다. 새로 받으려면 --refresh.
- 매칭 기준 (틀리게 붙이느니 비워 둔다)
  1. 이름이 같고 1km 이내
  2. 전화번호가 같고 1km 이내이며 이름도 비슷함
  3. 고유 이름(정형외과의원 같은 꼬리 제외)이 비슷하고 300m 이내, 또는 한쪽 이름이 다른 쪽에 포함되고 500m 이내
  4. 좌표가 없으면 이름 + 우편번호
  - 한방·치과·요양·정신 여부가 다르면 후보에서 뺀다
  - 심평원 병원 하나에 우리 병원 여러 곳이 붙으면 가장 확실한 하나만 남긴다
- 진료과목 목록은 HospitalFilters.SPECIALTIES 와 같아야 한다.
"""
import collections
import csv
import difflib
import json
import math
import os
import re
import sys
import time
import urllib.parse
import urllib.request

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "build", "hira")
API = "https://apis.data.go.kr/B551182/hospInfoServicev2/getHospBasisList"

SPECIALTIES = {  # HospitalFilters.SPECIALTIES 와 같게
    "05": "정형외과", "06": "신경외과", "21": "재활의학과", "09": "마취통증의학과",
    "02": "신경과", "04": "외과", "01": "내과", "23": "가정의학과",
    "24": "응급의학과", "25": "직업환경의학과", "16": "영상의학과", "13": "이비인후과",
    "12": "안과", "14": "피부과", "08": "성형외과", "07": "흉부외과", "03": "정신건강의학과",
}


def service_key():
    path = os.path.join(ROOT, ".hira-key")
    lines = [l.strip() for l in open(path, encoding="utf-8") if l.strip() and not l.strip().startswith("#")]
    if not lines:
        sys.exit(".hira-key 에 인증키가 없습니다.")
    return urllib.parse.unquote(lines[0])  # Encoding 키도 원래대로 푼다


def fetch_all(key, params, cache, refresh):
    path = os.path.join(OUT, cache)
    if os.path.exists(path) and not refresh:
        return json.load(open(path, encoding="utf-8"))
    rows, page = [], 1
    while True:
        q = urllib.parse.urlencode({"serviceKey": key, "_type": "json", "pageNo": page, "numOfRows": 5000, **params})
        for attempt in range(3):
            try:
                with urllib.request.urlopen(API + "?" + q, timeout=120) as r:
                    body = json.loads(r.read())["response"]["body"]
                break
            except Exception:
                if attempt == 2:
                    raise
                time.sleep(3)
        items = body["items"]["item"] if body.get("items") else []
        items = items if isinstance(items, list) else [items]
        rows += items
        if not items or len(rows) >= body["totalCount"]:
            break
        page += 1
    json.dump(rows, open(path, "w", encoding="utf-8"), ensure_ascii=False)
    return rows


STRIP = ["의료사회복지법인", "사회복지법인", "의료법인", "재단법인", "학교법인", "의료재단", "주식회사"]
SUFFIX = re.compile(
    r"(가정의학과|내과|외과|정형외과|신경외과|재활의학과|마취통증의학과|이비인후과|안과|피부과|비뇨의학과|비뇨기과|산부인과"
    r"|소아청소년과|신경과|영상의학과|흉부외과|성형외과|정신건강의학과)?"
    r"(상급종합병원|종합병원|요양병원|한방병원|치과병원|치과의원|한의원|정신병원|의원|병원|의료원|치과|센터)$")


def norm(name):
    n = re.sub(r"\(.*?\)", "", name or "")
    for s in STRIP:
        n = n.replace(s, "")
    return re.sub(r"[\s·.,\-'\"()]", "", n)


def core(n):
    return SUFFIX.sub("", n)


def kind(name):
    pats = {"한방": r"한방|한의원", "치과": r"치과", "요양": r"요양", "정신": r"정신병원|정신건강의학과의원"}
    return frozenset(k for k, p in pats.items() if re.search(p, name or ""))


def digits(p):
    return re.sub(r"\D", "", p or "")


def dist(a1, o1, a2, o2):
    if None in (a1, o1, a2, o2):
        return 9e9
    x = math.radians(o2 - o1) * math.cos(math.radians((a1 + a2) / 2))
    return 6371000 * math.hypot(x, math.radians(a2 - a1))


def sim(a, b):
    return difflib.SequenceMatcher(None, a, b).ratio()


def to_float(v):
    try:
        return float(v)
    except (TypeError, ValueError):
        return None


def match(ours, hira):
    grid, by_name = collections.defaultdict(list), collections.defaultdict(list)
    for h in hira:
        h["_n"], h["_t"], h["_k"] = norm(h["yadmNm"]), digits(h.get("telno")), kind(h["yadmNm"])
        h["_c"] = core(h["_n"])
        h["_lat"], h["_lng"] = to_float(h.get("YPos")), to_float(h.get("XPos"))
        if h["_lat"] is not None and h["_lng"] is not None:
            grid[(round(h["_lat"] * 100), round(h["_lng"] * 100))].append(h)
        by_name[h["_n"]].append(h)

    result = {}
    for o in ours:
        lat, lng = to_float(o["latitude"]), to_float(o["longitude"])
        n, t, k = norm(o["name"]), digits(o["phone"]), kind(o["name"])
        c = core(n)
        d = lambda h: dist(lat, lng, h["_lat"], h["_lng"])
        cands = []
        if lat is not None and lng is not None:
            key = (round(lat * 100), round(lng * 100))
            cands = [h for dx in (-1, 0, 1) for dy in (-1, 0, 1) for h in grid.get((key[0] + dx, key[1] + dy), [])
                     if h["_k"] == k]
        pick = rank = None
        exact = [h for h in cands if h["_n"] == n and d(h) < 1000]
        if exact:
            pick, rank = min(exact, key=d), 1
        if not pick and t:
            tel = [h for h in cands if h["_t"] == t and d(h) < 1000
                   and (sim(c, h["_c"]) >= 0.5 or c in h["_n"] or h["_c"] in n)]
            if tel:
                pick, rank = min(tel, key=d), 2
        if not pick:
            s = [(sim(c, h["_c"]), h) for h in cands if d(h) < 300 and c and h["_c"]]
            s = [x for x in s if x[0] >= 0.8]
            if s:
                pick, rank = max(s, key=lambda x: (x[0], -d(x[1])))[1], 3
        if not pick:
            cont = [h for h in cands if len(c) >= 2 and len(h["_c"]) >= 2 and (c in h["_n"] or h["_c"] in n) and d(h) < 500]
            if cont:
                pick, rank = min(cont, key=d), 3
        if not pick and lat is None:
            same = [h for h in by_name.get(n, []) if h.get("postNo") == (o["postal_code"] or "").zfill(5)]
            if len(same) == 1:
                pick, rank = same[0], 4
        if pick:
            result[o["institution_code"]] = (pick, rank, d(pick) if lat is not None else 0)

    by_ykiho = collections.defaultdict(list)
    for code, (h, rank, dd) in result.items():
        by_ykiho[h["ykiho"]].append((rank, dd, code))
    for items in by_ykiho.values():
        for _, _, code in sorted(items)[1:]:
            del result[code]
    return result


def q(v):
    return "'" + str(v).replace("\\", "\\\\").replace("'", "''") + "'"


def batched(rows, n=1000):
    for i in range(0, len(rows), n):
        yield rows[i:i + n]


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    if not args:
        sys.exit(__doc__)
    refresh = "--refresh" in sys.argv
    os.makedirs(OUT, exist_ok=True)
    key = service_key()

    ours = list(csv.DictReader(open(args[0], encoding="utf-8"), delimiter="\t"))
    hira = fetch_all(key, {}, "basis.json", refresh)
    print(f"심평원 병원 {len(hira):,}곳 / 우리 병원 {len(ours):,}곳")
    matched = match(ours, hira)
    ykihos = {h["ykiho"] for h, _, _ in matched.values()}
    print(f"매칭 {len(matched):,}곳 ({len(matched) / len(ours) * 100:.1f}%)")

    spec_rows = []
    for code, name in SPECIALTIES.items():
        rows = fetch_all(key, {"dgsbjtCd": code}, f"dgsbjt_{code}.json", refresh)
        hit = {r["ykiho"] for r in rows} & ykihos
        spec_rows += [(y, code, name) for y in sorted(hit)]
        print(f"  {code} {name:<8} 심평원 {len(rows):>6,}곳 중 우리 병원 {len(hit):>5,}곳")

    sql = ["SET NAMES utf8mb4;", "START TRANSACTION;",
           "DROP TEMPORARY TABLE IF EXISTS tmp_hira_map;",
           "CREATE TEMPORARY TABLE tmp_hira_map (institution_code VARCHAR(20) PRIMARY KEY, hospital_type VARCHAR(30), ykiho VARCHAR(120));"]
    map_rows = [(code, h["clCdNm"], h["ykiho"]) for code, (h, _, _) in matched.items()]
    for b in batched(map_rows):
        sql.append("INSERT INTO tmp_hira_map VALUES " + ",".join(f"({q(a)},{q(b2)},{q(c)})" for a, b2, c in b) + ";")
    sql += ["DROP TEMPORARY TABLE IF EXISTS tmp_hira_spec;",
            "CREATE TEMPORARY TABLE tmp_hira_spec (ykiho VARCHAR(120), code VARCHAR(4), name VARCHAR(30), INDEX (ykiho));"]
    for b in batched(spec_rows):
        sql.append("INSERT INTO tmp_hira_spec VALUES " + ",".join(f"({q(a)},{q(b2)},{q(c)})" for a, b2, c in b) + ";")
    sql += [
        "DELETE FROM hospital_specialties;",
        "UPDATE hospitals SET hospital_type = NULL, hira_ykiho = NULL;",
        "UPDATE hospitals h JOIN tmp_hira_map m ON m.institution_code = h.institution_code "
        "SET h.hospital_type = m.hospital_type, h.hira_ykiho = m.ykiho;",
        "INSERT INTO hospital_specialties (hospital_id, code, name) "
        "SELECT h.id, s.code, s.name FROM tmp_hira_spec s JOIN hospitals h ON h.hira_ykiho = s.ykiho;",
        "COMMIT;",
        "SELECT COUNT(*) AS typed_hospitals FROM hospitals WHERE hospital_type IS NOT NULL;",
        "SELECT COUNT(*) AS specialty_rows, COUNT(DISTINCT hospital_id) AS hospitals_with_specialty FROM hospital_specialties;",
    ]
    path = os.path.join(OUT, "hira_import.sql")
    open(path, "w", encoding="utf-8").write("\n".join(sql) + "\n")
    print(f"진료과목 행 {len(spec_rows):,}개 → {os.path.relpath(path, ROOT)}")


if __name__ == "__main__":
    main()
