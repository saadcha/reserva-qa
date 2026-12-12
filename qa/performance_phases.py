#!/usr/bin/env python3
"""Bounded phased GET load on the isolated localhost E2E service, not a production benchmark."""
import argparse, concurrent.futures, datetime, json, statistics, time
from collections import Counter
from zoneinfo import ZoneInfo
import requests

parser=argparse.ArgumentParser()
parser.add_argument('--confirm-e2e-db',action='store_true')
if not parser.parse_args().confirm_e2e_db:
    parser.error('Confirmer la base de test jetable reserva_e2e sur localhost:8092')
base='http://127.0.0.1:8092'
services=requests.get(base+'/api/services',timeout=5).json()
service=next(s for s in services if s['name']=='Consultation découverte')
date=datetime.datetime.now(ZoneInfo('Africa/Casablanca')).date()+datetime.timedelta(days=41)
while date.weekday()>4:date+=datetime.timedelta(days=1)
day=date.isoformat()
endpoints=[f"{base}/api/services/{service['id']}/slots?date={day}&step=1",base+'/api/services',f"{base}/api/services/{service['id']}/availability"]
def one(i):
 start=time.perf_counter()
 try:
  result=requests.get(endpoints[i%len(endpoints)],timeout=20)
  return result.status_code,(time.perf_counter()-start)*1000
 except requests.RequestException:
  return 0,(time.perf_counter()-start)*1000
phases=[]
# Closed-loop, bounded to 5 s and at most 1,200 requests per phase. Not a capacity test.
import threading
for workers in (2,5,10):
 start=time.perf_counter();deadline=start+5;guard=threading.Lock();counter=[0]
 def worker():
  result=[]
  while time.perf_counter()<deadline:
   with guard:
    if counter[0]>=1200:break
    i=counter[0];counter[0]+=1
   result.append(one(i))
  return result
 with concurrent.futures.ThreadPoolExecutor(max_workers=workers) as pool:
  groups=list(pool.map(lambda _:worker(),range(workers)))
 samples=[v for group in groups for v in group];elapsed=time.perf_counter()-start
 ms=sorted(t for _,t in samples);codes=Counter(c for c,_ in samples)
 phases.append({'workers':workers,'requests':len(ms),'elapsed_s':round(elapsed,2),'requests_per_s':round(len(ms)/elapsed,2),
  'errors':sum(v for k,v in codes.items() if k!=200),'p50_ms':round(statistics.median(ms),2),'p95_ms':round(ms[int(.95*(len(ms)-1))],2),'max_ms':round(max(ms),2)})
print(json.dumps({'target':'127.0.0.1:8092, disposable reserva_e2e', 'mix':'one-minute slot search / catalog / weekly windows, equal shares','phases':phases},ensure_ascii=False,indent=2))
if any(p['errors'] for p in phases):raise SystemExit(1)
