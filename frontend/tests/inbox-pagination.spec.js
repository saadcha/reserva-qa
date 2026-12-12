import {test,expect} from '@playwright/test';
test('boîte fictive : pages suivantes et précédentes',async({page})=>{
 test.setTimeout(120_000);const seen=[];
 await page.route('**/api/simulated-emails/page?*',async route=>{const p=new URL(route.request().url()).searchParams;seen.push(p.get('beforeId'));const item=id=>({id,bookingId:id,kind:'CONFIRMED',createdAt:'2030-01-01T10:00:00Z',subject:`Message ${id}`,body:'Courrier fictif',read:true,reconstructed:false});await route.fulfill({status:200,contentType:'application/json',body:JSON.stringify(p.has('beforeId')?{items:[item(1)],hasMore:false}:{items:Array.from({length:20},(_,i)=>item(21-i)),hasMore:true})});});
 await page.goto('/');await page.locator('#login-email').fill('client@example.test');await page.locator('#login-password').fill('DemoClient123!');await page.getByRole('button',{name:'Se connecter'}).click();
 const box=page.locator('.simulated-inbox');await expect(box.getByText('Message 21',{exact:true})).toBeVisible({timeout:30_000});await box.getByRole('button',{name:'E-mails suivants →'}).click();await expect(box.getByText('Message 1',{exact:true})).toBeVisible();expect(seen).toContain('2');await box.getByRole('button',{name:'← E-mails précédents'}).click();await expect(box.getByText('Message 21',{exact:true})).toBeVisible();
});
