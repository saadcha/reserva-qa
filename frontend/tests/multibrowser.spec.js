import {test,expect,firefox,webkit} from '@playwright/test';
for (const [name,engine] of [['Firefox',firefox],['WebKit',webkit]]) {
 test(`${name} : connexion et tableau de bord`,async()=>{
  const browser=await engine.launch();
  try{
   const page=await browser.newPage();await page.goto('http://127.0.0.1:5179/');
   await page.locator('#login-email').fill('client@example.test');await page.locator('#login-password').fill('DemoClient123!');
   await page.getByRole('button',{name:'Se connecter'}).click();
   await expect(page.getByRole('heading',{name:'Tableau de bord'})).toBeVisible();
   await expect(page.locator('#search-step')).toBeVisible();
  }finally{await browser.close();}
 });
}
