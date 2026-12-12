import {test,expect} from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';

test('accessibilité automatique ciblée : inscription et espace client',async({page})=>{
 await page.goto('/');await page.getByRole('button',{name:'Créer un compte'}).click();
 const signup=await new AxeBuilder({page}).include('#reserver').withTags(['wcag2a','wcag21a']).analyze();
 expect(signup.violations.map(v=>v.id)).toEqual([]);
 await page.locator('#login-password').fill('DemoClient123!');await page.getByRole('button',{name:'Se connecter'}).click();
 await expect(page.getByRole('heading',{name:'Tableau de bord'})).toBeVisible();
 const client=await new AxeBuilder({page}).include('#reserver').withTags(['wcag2a','wcag21a']).analyze();
 expect(client.violations.map(v=>v.id)).toEqual([]);
});
