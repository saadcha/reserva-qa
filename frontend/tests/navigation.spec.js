import {test,expect} from '@playwright/test';
test('routes catalogue et espace : le service choisi survit au rechargement et à la connexion',async({page,request})=>{
 test.setTimeout(120_000);
 const data=await (await request.get('/api/catalog/services?city=Rabat&category=Beaut%C3%A9')).json();const service=data.items.find(s=>s.name==='Soin visage');expect(service).toBeTruthy();
 await page.goto('/catalogue');await expect(page.getByRole('navigation',{name:'Navigation principale'}).getByRole('link',{name:'Les services'})).toHaveAttribute('aria-current','page');
 await expect(page.locator('#login-email')).toHaveCount(0);
 const card=page.locator('.service-card').filter({hasText:'Soin visage'});await card.getByRole('button',{name:'Voir le service'}).click();await page.getByRole('button',{name:/Choisir ce service pour réserver/}).click();
 await expect(page).toHaveURL(new RegExp(`/espace\\?service=${service.id}#reserver`));await expect(page.locator('#login-email')).toBeVisible();await page.reload();
 await page.locator('#login-email').fill('client@example.test');await page.locator('#login-password').fill('DemoClient123!');await page.getByRole('button',{name:'Se connecter'}).click();await expect(page.locator('#service')).toHaveValue(String(service.id));
});
test('route personnelle avec service inconnu et navigation mobile',async({browser})=>{
 const context=await browser.newContext({viewport:{width:390,height:844},isMobile:true,hasTouch:true});try{
  const page=await context.newPage();await page.goto('/espace?service=999999999');await page.locator('#login-email').fill('client@example.test');await page.locator('#login-password').fill('DemoClient123!');await page.getByRole('button',{name:'Se connecter'}).click();
  await expect(page.getByText('Le service choisi n’est plus disponible.',{exact:false})).toBeVisible();await expect(page.locator('#service')).toHaveValue('');
  const nav=page.getByRole('navigation',{name:'Navigation mobile'});await expect(nav.getByRole('link',{name:'Services'})).toBeVisible();await nav.getByRole('link',{name:'Services'}).click();await expect(page).toHaveURL(/\/catalogue$/);await expect(page.locator('#catalogue')).toBeVisible();
  await page.goto('/cette-page-nexiste-pas');await expect(page.getByRole('heading',{name:'Page introuvable'})).toBeVisible();
 }finally{await context.close();}
});
