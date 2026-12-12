#!/usr/bin/env python3
"""Non-destructive, bounded checks on the disposable local E2E API only."""
import argparse,json,requests
parser=argparse.ArgumentParser();parser.add_argument('--confirm-e2e-db',action='store_true')
if not parser.parse_args().confirm_e2e_db:parser.error('Confirmer la base isolée reserva_e2e sur localhost:8092')
base='http://127.0.0.1:8092';s=requests.Session();checks=[]
def assert_status(name,response,expected):
 if response.status_code!=expected:raise AssertionError(f'{name}: HTTP {response.status_code} != {expected}')
 checks.append({'test':name,'status':response.status_code})
 return response
assert_status('administration anonyme',s.get(base+'/api/admin/users',timeout=5),401)
assert_status('notifications anonymes',s.get(base+'/api/notifications',timeout=5),401)
c=s.get(base+'/api/csrf',timeout=5).json()
assert_status('role admin interdit à inscription',s.post(base+'/api/auth/register',headers={c['headerName']:c['token']},json={'email':'reject-admin@example.test','password':'Fictif12345!','role':'ADMIN'},timeout=5),400)
assert_status('connexion avec mauvais mot de passe',s.post(base+'/api/auth/login',headers={c['headerName']:c['token']},data={'username':'client@example.test','password':'faux'},timeout=5),401)
c=s.get(base+'/api/csrf',timeout=5).json()
login=assert_status('connexion fictive',s.post(base+'/api/auth/login',headers={c['headerName']:c['token']},data={'username':'client@example.test','password':'DemoClient123!'},timeout=5),204)
assert_status('client vers administration',s.get(base+'/api/admin/users',timeout=5),403)
assert_status('client vers services prestataire',s.get(base+'/api/provider/services',timeout=5),403)
assert_status('boîte de récupération interdite',s.get(base+'/api/admin/demo-mailbox',params={'email':'client@example.test'},timeout=5),403)
assert_status('écriture sans CSRF',s.post(base+'/api/notifications/read-all',timeout=5),403)
c=s.get(base+'/api/csrf',timeout=5).json();h={c['headerName']:c['token']}
assert_status('notification inconnue',s.post(base+'/api/notifications/9223372036854775807/read',headers=h,timeout=5),404)
assert_status('type identifiant invalide',s.post(base+'/api/bookings/not-an-id/cancel',headers=h,timeout=5),400)
me=assert_status('identité sans mot de passe',s.get(base+'/api/auth/me',timeout=5),200)
if 'password' in me.text.lower() or 'DemoClient123!' in me.text:raise AssertionError('Donnée sensible dans réponse identité')
checks.append({'test':'réponse identité sans secret','status':'ok'})
health=s.get(base+'/api/health',timeout=5)
for key,value in [('X-Content-Type-Options','nosniff'),('X-Frame-Options','DENY')]:
 if health.headers.get(key,'').lower()!=value.lower():raise AssertionError(f'{key} absent ou incorrect')
 checks.append({'test':f'en-tête {key}','status':'ok'})
print(json.dumps({'scope':'localhost:8092 / reserva_e2e / tests non destructifs ciblés','checks':checks},ensure_ascii=False,indent=2))
