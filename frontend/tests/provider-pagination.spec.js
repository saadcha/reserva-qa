import {test,expect} from '@playwright/test';
test('navigation et actualisation des pages de rendez-vous prestataire',async({page})=>{
 test.setTimeout(120_000);
 const calls=[]; const item=id=>({id,serviceId:1,start:`2031-01-${String(id).padStart(2,'0')}T10:00:00Z`,end:'2031-01-31T11:00:00Z',expiresAt:'2030-01-01T00:00:00Z',status:'CONFIRMED',serviceName:`Service ${id}`,priceMad:'150.00'});
 await page.route('**/api/provider/bookings/page?*',async route=>{
  const u=new URL(route.request().url());calls.push(u.searchParams.get('beforeId'));
  if(u.searchParams.get('status')==='CANCELLED'){await route.fulfill({status:200,contentType:'application/json',body:JSON.stringify({items:[],hasMore:false})});return;}
  await route.fulfill({status:200,contentType:'application/json',body:JSON.stringify(u.searchParams.has('beforeId')?{items:[item(1)],hasMore:false}:{items:Array.from({length:10},(_,i)=>item(11-i)),hasMore:true})});
 });
 await page.goto('/');await page.locator('#login-email').fill('prestataire@example.test');await page.locator('#login-password').fill('DemoPrestataire123!');await page.getByRole('button',{name:'Se connecter'}).click();
 const section=page.getByRole('heading',{name:'Mes rendez-vous'}).locator('xpath=../..');
 await expect(section.getByText('Service 11',{exact:true})).toBeVisible({timeout:30_000});await expect(section.getByText('Page 1',{exact:true})).toBeVisible();
 await section.getByRole('button',{name:'Rendez-vous suivants →'}).click();await expect(section.getByText('Page 2',{exact:true})).toBeVisible();await expect(section.getByText('Service 1',{exact:true})).toBeVisible();expect(calls).toContain('2');
 await expect(section.getByRole('button',{name:'Rendez-vous suivants →'})).toBeDisabled();await section.getByRole('button',{name:'← Rendez-vous précédents'}).click();await expect(section.getByText('Page 1',{exact:true})).toBeVisible();
 await section.getByRole('button',{name:'Rendez-vous suivants →'}).click();await expect(section.getByText('Page 2',{exact:true})).toBeVisible();await section.getByRole('button',{name:'Actualiser les rendez-vous ↻'}).click();await expect(section.getByText('Page 1',{exact:true})).toBeVisible();await expect(section.getByText('Service 11',{exact:true})).toBeVisible({timeout:30_000});
 await section.getByLabel('Filtrer les rendez-vous').selectOption('CANCELLED');await expect(section.getByText('Aucun rendez-vous sur cette page.')).toBeVisible();
});
