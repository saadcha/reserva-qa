import {test,expect} from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';

test('mobile : champs utilisables et contrôle automatique WCAG A ciblé',async({browser})=>{
 const context=await browser.newContext({viewport:{width:390,height:844},isMobile:true,hasTouch:true});
 try{
  const page=await context.newPage();await page.goto('/');
  await page.locator('#login-email').focus();await expect(page.locator('#login-email')).toBeFocused();
  await page.keyboard.press('Tab');await expect(page.locator('#login-password')).toBeFocused();
  await expect(page.getByRole('button',{name:'Se connecter'})).toBeVisible();
  const overflow=await page.evaluate(()=>document.documentElement.scrollWidth>window.innerWidth+1);
  expect(overflow,'pas de débordement horizontal global à 390px').toBeFalsy();
  const results=await new AxeBuilder({page}).include('#reserver').withTags(['wcag2a','wcag21a']).analyze();
  expect(results.violations.map(v=>`${v.id}: ${v.help}`)).toEqual([]);
 }finally{await context.close();}
});
