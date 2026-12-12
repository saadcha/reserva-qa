import {test,expect} from '@playwright/test';
test('API : contrôle des droits, CSRF et recherche',async({request})=>{
  expect((await request.get('/api/dashboard')).status()).toBe(401);
  expect((await request.post('/api/auth/login',{form:{username:'client@example.test',password:'DemoClient123!'}})).status()).toBe(403);
  const csrf=await (await request.get('/api/csrf')).json();
  const invalidRole=await request.post('/api/auth/register',{headers:{[csrf.headerName]:csrf.token},data:{email:'bad-role@example.test',password:'Fictif12345!',role:'ADMIN'}});
  expect(invalidRole.status()).toBe(400);
  const login=await request.post('/api/auth/login',{headers:{[csrf.headerName]:csrf.token},form:{username:'client@example.test',password:'DemoClient123!'}});
  expect(login.status()).toBe(204);expect((await request.get('/api/dashboard')).status()).toBe(200);
  expect((await request.post('/api/notifications/1/read')).status()).toBe(403);
  expect((await request.get('/api/admin/users')).status()).toBe(403);
  const services=await (await request.get('/api/services')).json();expect(services.length).toBeGreaterThan(0);
  const now=new Date();now.setUTCDate(now.getUTCDate()+10);const day=now.toISOString().slice(0,10);
  expect((await request.get(`/api/services/${services[0].id}/slots?date=${day}&step=7`)).status()).toBe(400);
  expect((await request.get(`/api/services/${services[0].id}/slots?date=${day}&step=5`)).status()).toBe(200);
});
