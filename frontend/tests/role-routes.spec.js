import {test,expect} from '@playwright/test';
for(const [email,password,route] of [['client@example.test','DemoClient123!','client'],['prestataire@example.test','DemoPrestataire123!','prestataire'],['admin@example.test','DemoAdmin123!','administration']]){
 test(`espace ${route} reflète le rôle de la session`,async({page})=>{
  await page.goto('/espace');await page.locator('#login-email').fill(email);await page.locator('#login-password').fill(password);await page.getByRole('button',{name:'Se connecter'}).click();await expect(page).toHaveURL(new RegExp(`/espace/${route}$`));await page.reload();await expect(page).toHaveURL(new RegExp(`/espace/${route}$`));await expect(page.getByRole('button',{name:'Déconnexion'})).toBeVisible();
 });
}
test('adresse administrative ne donne aucun droit à un client',async({page})=>{
 test.setTimeout(120_000);
 await page.goto('/espace/administration');await page.locator('#login-email').fill('client@example.test');await page.locator('#login-password').fill('DemoClient123!');await page.getByRole('button',{name:'Se connecter'}).click();await expect(page).toHaveURL(/\/espace\/client$/,{timeout:30_000});await expect(page.getByText('ESPACE ADMINISTRATEUR')).toHaveCount(0);expect((await page.request.get('/api/admin/users/page')).status()).toBe(403);
});
