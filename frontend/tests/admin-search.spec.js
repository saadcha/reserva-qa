import {test,expect} from '@playwright/test';
test('administration : recherche serveur et navigation',async({page})=>{
 test.setTimeout(120_000);const queries=[];
 await page.route('**/api/admin/users/page?*',async route=>{
  const params=new URL(route.request().url()).searchParams,q=params.get('q'),after=Number(params.get('afterId'));queries.push({q,after});
  const item=id=>({id,email:`compte-${id}@example.test`,role:'CLIENT',enabled:true});
  const result=q==='introuvable'?{items:[],hasMore:false}:q==='client-cible'?{items:[{...item(100),email:'client-cible@example.test'}],hasMore:false}:after?{items:[item(21)],hasMore:false}:{items:Array.from({length:20},(_,i)=>item(i+1)),hasMore:true};
  await route.fulfill({status:200,contentType:'application/json',body:JSON.stringify(result)});
 });
 await page.goto('/');await page.locator('#login-email').fill('admin@example.test');await page.locator('#login-password').fill('DemoAdmin123!');await page.getByRole('button',{name:'Se connecter'}).click();
 const nav=page.getByRole('navigation',{name:'Pages des comptes'});
 await expect(nav.getByText('Page 1')).toBeVisible({timeout:30_000});await expect(page.getByText('compte-1@example.test',{exact:true})).toBeVisible({timeout:30_000});
 await nav.getByRole('button',{name:'Comptes suivants →'}).click();await expect(nav.getByText('Page 2')).toBeVisible();await expect(page.getByText('compte-21@example.test',{exact:true})).toBeVisible();expect(queries.some(q=>q.after===20)).toBeTruthy();
 await nav.getByRole('button',{name:'← Comptes précédents'}).click();await expect(nav.getByText('Page 1')).toBeVisible();
 await page.locator('#admin-user-filter').fill('client-cible');await expect(page.getByText('client-cible@example.test',{exact:true})).toBeVisible();expect(queries.some(q=>q.q==='client-cible'&&q.after===0)).toBeTruthy();
 await page.locator('#admin-user-filter').fill('introuvable');await expect(page.getByText('Aucun compte correspondant.')).toBeVisible();
});
