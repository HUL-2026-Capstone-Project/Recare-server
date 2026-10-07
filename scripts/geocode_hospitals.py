#!/usr/bin/env python3
"""
병원 주소를 카카오 로컬 API 로 지오코딩해 latitude/longitude 를 채운다.

한 번에 맞히지 못하는 주소가 있어 단계적으로 시도한다.
  1) 원본 주소 그대로
  2) 괄호 제거            "... 4 (신평동, 2~4층)"  -> "... 4"
  3) 층·호·동 토큰 제거    "... 72-1 901호"        -> "... 72-1"
  4) 병원명 키워드 검색     주소로 못 찾는 신축·이전 건물 대비
어떤 방법으로 찾았는지 함께 기록해 품질을 점검할 수 있게 한다.

사용:
  python3 scripts/geocode_hospitals.py --limit 100 --dry-run   # 샘플 측정
  python3 scripts/geocode_hospitals.py                         # 전체 적용
"""
import argparse, json, os, re, sys, time, urllib.parse, urllib.request
from collections import Counter

import subprocess

KEY_FILE = os.path.join(os.path.dirname(__file__), "..", ".kakao-key")
ADDR_URL = "https://dapi.kakao.com/v2/local/search/address.json"
KEYWORD_URL = "https://dapi.kakao.com/v2/local/search/keyword.json"

# "(신평동, 2~4층)" 같은 괄호 블록
PAREN = re.compile(r"\s*\([^)]*\)")
# 끝에 붙는 층·호·관 등
TAIL = re.compile(r"\s*\S*\d+\s*(층|호|동|관|빌딩|타워|센터)\s*$")


def variants(address: str, name: str):
    """시도 순서대로 (방법, 질의) 를 내놓는다."""
    yield "원본", address
    no_paren = PAREN.sub("", address).strip()
    if no_paren != address:
        yield "괄호제거", no_paren
    trimmed = TAIL.sub("", no_paren).strip()
    if trimmed != no_paren:
        yield "꼬리제거", trimmed
    # 도로명 + 건물번호까지만 (앞 4토큰)
    head = " ".join(trimmed.split()[:4])
    if head and head != trimmed:
        yield "앞부분", head
    yield "병원명", name


def call(url, query, key, retries=3):
    req = urllib.request.Request(
        f"{url}?{urllib.parse.urlencode({'query': query, 'size': 1})}",
        headers={"Authorization": f"KakaoAK {key}"},
    )
    for attempt in range(retries):
        try:
            with urllib.request.urlopen(req, timeout=10) as r:
                return json.load(r).get("documents", [])
        except Exception as e:
            if attempt == retries - 1:
                return None
            time.sleep(1.5 * (attempt + 1))
    return None


def geocode(address, name, key, stats):
    for method, q in variants(address, name):
        if not q.strip():
            continue
        docs = call(KEYWORD_URL if method == "병원명" else ADDR_URL, q, key)
        if docs is None:
            stats["api오류"] += 1
            return None
        if docs:
            d = docs[0]
            return method, float(d["y"]), float(d["x"])
        time.sleep(0.03)
    return None


def mysql(sql, db_args):
    p = subprocess.run(db_args + ["-N", "-e", sql], capture_output=True, text=True)
    return p.stdout


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--limit", type=int, default=0, help="처리할 건수 (0=전체)")
    ap.add_argument("--dry-run", action="store_true", help="DB 를 쓰지 않고 성공률만 측정")
    ap.add_argument("--out", default="", help="UPDATE 문을 파일로 저장")
    args = ap.parse_args()

    key = open(KEY_FILE).read().strip()
    # -i 가 없으면 stdin 이 컨테이너로 전달되지 않아 UPDATE 가 조용히 무시된다
    # (종료코드는 0 이라 실패를 알아채기 어렵다)
    db = ["docker", "exec", "-i", "recare-mysql", "mysql", "-urecare", "-precare", "recare",
          "--default-character-set=utf8mb4"]

    where = "WHERE latitude IS NULL"
    order = "ORDER BY RAND()" if args.dry_run else "ORDER BY id"
    limit = f"LIMIT {args.limit}" if args.limit else ""
    rows = mysql(
        f"SELECT id, name, address FROM hospitals {where} {order} {limit};", db
    ).strip().split("\n")
    rows = [r.split("\t") for r in rows if r.strip()]
    print(f"대상 {len(rows)}건\n", flush=True)

    stats = Counter()
    updates = []
    pending = []
    t0 = time.time()
    for i, (hid, name, address) in enumerate(rows, 1):
        got = geocode(address, name, key, stats)
        if got:
            method, lat, lng = got
            stats[method] += 1
            sql_line = f"UPDATE hospitals SET latitude={lat:.7f}, longitude={lng:.7f} WHERE id={hid};"
            updates.append(sql_line)
            pending.append(sql_line)
        else:
            stats["실패"] += 1
            if stats["실패"] <= 10:
                print(f"  실패: {name} | {address}", flush=True)
        # 중간에 끊겨도 진행분이 남도록 200건마다 DB 에 반영한다.
        # 대상을 latitude IS NULL 로 뽑으므로 다시 실행하면 남은 것부터 이어서 한다.
        if i % 200 == 0 or i == len(rows):
            el = time.time() - t0
            if not args.dry_run and pending:
                r = subprocess.run(db, input="\n".join(pending), capture_output=True, text=True)
                if r.returncode != 0:
                    print("  DB 반영 실패:", r.stderr.strip()[:200], flush=True)
                    sys.exit(1)
                pending.clear()
            print(f"  {i}/{len(rows)}  ({el:.0f}초, {i/max(el,1):.1f}건/초)", flush=True)

    total = len(rows)
    ok = total - stats["실패"] - stats["api오류"]
    print(f"\n성공 {ok}/{total} ({100*ok/max(total,1):.1f}%)")
    for m, c in stats.most_common():
        print(f"  {m:8} {c:5}건  ({100*c/max(total,1):.1f}%)")

    if args.out and updates:
        with open(args.out, "w") as f:
            f.write("\n".join(updates) + "\n")
        print(f"\nUPDATE {len(updates)}건 → {args.out}")

    if not args.dry_run:
        print(f"로컬 DB 적용 완료 ({len(updates)}건)")


if __name__ == "__main__":
    main()
