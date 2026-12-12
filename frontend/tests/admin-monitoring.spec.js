import {test,expect} from '@playwright/test';
test('administration : supervision des prestataires, services et réservations',async({page})=>{
 test.setTimeout(120_000);
 await page.goto('/');await page.locator('#login-email').fill('admin@example.test');await page.locator('#login-password').fill('DemoAdmin123!');await page.getByRole('button',{name:'Se connecter'}).click();
 const panel=page.locator('.admin-monitor');await expect(panel.getByRole('heading',{name:'Supervision de la plateforme'})).toBeVisible({timeout:30_000});
 await panel.getByLabel('Rechercher prestataires').fill('Atelier Lumière');await panel.getByRole('button',{name:'Rechercher dans prestataires'}).click();await expect(panel.getByText('Atelier Lumière',{exact:true})).toBeVisible();
 await panel.getByRole('button',{name:'Services',exact:true}).click();await panel.getByLabel('Rechercher services').fill('Soin visage');await panel.getByRole('button',{name:'Rechercher dans services'}).click();await expect(panel.getByText('Soin visage · 220.00 MAD')).toBeVisible();
 await panel.getByLabel('Filtrer par statut').selectOption('ARCHIVED');await expect(panel.getByText('Aucun résultat pour ces filtres.')).toBeVisible();
 await panel.getByRole('button',{name:'Réservations',exact:true}).click();await panel.getByLabel('Rechercher réservations').fill('ne-correspond-jamais');await panel.getByRole('button',{name:'Rechercher dans réservations'}).click();await expect(panel.getByText('Aucun résultat pour ces filtres.')).toBeVisible();
});
