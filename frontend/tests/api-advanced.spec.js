import {test, expect, request as apiRequest} from '@playwright/test';

async function login(email){
 const ctx=await apiRequest.newContext({baseURL:'http://127.0.0.1:5179'});
 const initial=await (await ctx.get('/api/csrf')).json();
 expect((await ctx.post('/api/auth/login',{headers:{[initial.headerName]:initial.token},form:{username:email,password:'DemoClient123!'}})).status()).toBe(204);
 const csrf=await (await ctx.get('/api/csrf')).json();return {ctx,headers:{[csrf.headerName]:csrf.token}};
}
function futureWeekday(){
 const today=new Intl.DateTimeFormat('en-CA',{timeZone:'Africa/Casablanca',year:'numeric',month:'2-digit',day:'2-digit'}).format(new Date());
 const d=new Date(`${today}T12:00:00Z`);d.setUTCDate(d.getUTCDate()+41);
 while([0,6].includes(d.getUTCDay()))d.setUTCDate(d.getUTCDate()+1);
 return d.toISOString().slice(0,10);
}
test('API concurrence, droits, report refusé, tarif figé et annulation',async()=>{
 const a=await login('client@example.test'),b=await login('client2@example.test');
 try{
  const services=await (await a.ctx.get('/api/services')).json();const service=services.find(s=>s.name==='Consultation découverte');expect(service).toBeTruthy();
  const slots=await (await a.ctx.get(`/api/services/${service.id}/slots?date=${futureWeekday()}&step=30`)).json();
  const first=slots.find(s=>slots.some(x=>Date.parse(x.start)===Date.parse(s.start)+3*3600000)&&slots.some(x=>Date.parse(x.start)===Date.parse(s.start)+6*3600000));expect(first).toBeTruthy();
  const occupied=new Date(Date.parse(first.start)+3*3600000).toISOString();const free=new Date(Date.parse(first.start)+6*3600000).toISOString();
  const [x,y]=await Promise.all([a.ctx.post('/api/bookings',{headers:a.headers,data:{serviceId:service.id,start:first.start}}),b.ctx.post('/api/bookings',{headers:b.headers,data:{serviceId:service.id,start:first.start}})]);
  expect([x.status(),y.status()].sort()).toEqual([201,409]);
  const owner=x.status()===201?a:b,other=x.status()===201?b:a;const booking=await (x.status()===201?x:y).json();
  expect(booking.priceMad).toBe(service.priceMad);expect(booking.serviceName).toBe(service.name);
  expect((await other.ctx.post(`/api/bookings/${booking.id}/cancel`,{headers:other.headers})).status()).toBe(404);
  const collision=await other.ctx.post('/api/bookings',{headers:other.headers,data:{serviceId:service.id,start:occupied}});expect(collision.status()).toBe(201);
  expect((await owner.ctx.patch(`/api/bookings/${booking.id}/reschedule`,{headers:owner.headers,data:{start:occupied}})).status()).toBe(409);
  let saved=(await (await owner.ctx.get('/api/bookings/me')).json()).find(v=>v.id===booking.id);expect(Date.parse(saved.start)).toBe(Date.parse(first.start));
  const move=await owner.ctx.patch(`/api/bookings/${booking.id}/reschedule`,{headers:owner.headers,data:{start:free}});expect(move.status()).toBe(200);expect((await move.json()).priceMad).toBe(service.priceMad);
  expect((await owner.ctx.post(`/api/bookings/${booking.id}/cancel`,{headers:owner.headers})).status()).toBe(204);
  saved=(await (await owner.ctx.get('/api/bookings/me')).json()).find(v=>v.id===booking.id);expect(saved.status).toBe('CANCELLED');
 }finally{await a.ctx.dispose();await b.ctx.dispose();}
});
