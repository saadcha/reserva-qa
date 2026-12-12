#!/usr/bin/env python3
"""Small, bounded smoke checks; run only on local isolated reserva_e2e with demo profile."""
import argparse
import concurrent.futures
import datetime
import json
import statistics
import time
from zoneinfo import ZoneInfo
import requests

BASE = 'http://127.0.0.1:8092'
p = argparse.ArgumentParser()
p.add_argument('--confirm-e2e-db', action='store_true', help='Confirm API on localhost:8092 uses disposable reserva_e2e and demo profile')
args = p.parse_args()
if not args.confirm_e2e_db:
    p.error('Confirm the API is running against the isolated local reserva_e2e database')

def check(response, expected, name):
    if response.status_code != expected:
        raise AssertionError(f'{name}: expected {expected}, got {response.status_code}')
    return {'check': name, 'http': response.status_code}

session = requests.Session()
security = []
security.append(check(session.get(BASE+'/api/admin/users', timeout=5), 401, 'anonymous admin denied'))
security.append(check(session.get(BASE+'/api/dashboard', timeout=5), 401, 'anonymous dashboard denied'))
csrf = session.get(BASE+'/api/csrf', timeout=5).json()
security.append(check(session.post(BASE+'/api/auth/register', json={'email':'no-admin@example.test','password':'Fictif12345!','role':'ADMIN'}, headers={csrf['headerName']:csrf['token']}, timeout=5), 400, 'self-registration as admin denied'))
security.append(check(session.post(BASE+'/api/auth/login', data={'username':'client@example.test','password':'DemoClient123!'}, headers={csrf['headerName']:csrf['token']}, timeout=5), 204, 'client login'))
security.append(check(session.get(BASE+'/api/admin/users', timeout=5), 403, 'client admin denied'))
security.append(check(session.post(BASE+'/api/notifications/read-all', timeout=5), 403, 'csrf required'))
security.append(check(session.get(BASE+'/api/admin/demo-mailbox', params={'email':'client@example.test'}, timeout=5), 403, 'client mailbox denied'))
services = session.get(BASE+'/api/services', timeout=5).json()
if not services:
    raise RuntimeError('Demo catalog is empty')
day=(datetime.datetime.now(ZoneInfo('Africa/Casablanca')).date()+datetime.timedelta(days=14)).isoformat()
url=f"{BASE}/api/services/{services[0]['id']}/slots"
def sample(_):
    started=time.perf_counter()
    r=requests.get(url,params={'date':day,'step':1},timeout=15)
    return (r.status_code,(time.perf_counter()-started)*1000)
# Small capped run, never a capacity or production benchmark.
with concurrent.futures.ThreadPoolExecutor(max_workers=4) as pool:
    samples=list(pool.map(sample, range(60)))
latencies=sorted(x[1] for x in samples)
result={'target':'isolated local reserva_e2e, 1-minute slot search', 'security_checks':security,
        'performance':{'requests':len(samples),'concurrency':4,'errors':sum(status!=200 for status,_ in samples),
        'median_ms':round(statistics.median(latencies),2),'p95_ms':round(latencies[int(.95*(len(latencies)-1))],2),'max_ms':round(max(latencies),2)}}
print(json.dumps(result,ensure_ascii=False,indent=2))
if result['performance']['errors']:
    raise SystemExit(1)
