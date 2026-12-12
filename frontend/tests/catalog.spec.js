import { test, expect } from '@playwright/test';

test('catalogue public : recherche, fiches et choix du service', async ({ page, request }) => {
 const r=await request.get('/api/catalog/services?city=Rabat&category=Beaut%C3%A9');
 expect(r.ok()).toBeTruthy(); const data=await r.json();
 const item=data.items.find(s=>s.name==='Soin visage'); expect(item).toBeTruthy();
 expect(JSON.stringify(item)).not.toContain('@example.test');
 expect((await request.get('/api/catalog/services/999999999')).status()).toBe(404);
 await page.goto('/');
 await page.getByLabel('Ville', {exact:true}).fill('Rabat');
 await page.getByLabel('Catégorie', {exact:true}).fill('Beauté');
 await page.getByRole('button',{name:/^Rechercher/}).click();
 const card=page.locator('.service-card').filter({hasText:'Soin visage'});
 await expect(card).toBeVisible(); await expect(page.locator('.service-card')).toHaveCount(1);
 await card.getByRole('button',{name:'Voir le service'}).click();
 await expect(page.locator('.catalog-detail')).toContainText('Atelier Lumière');
 await page.locator('.catalog-detail').getByRole('button',{name:'Atelier Lumière'}).click();
 await expect(page.locator('.catalog-detail')).toContainText('Services proposés');
 await page.locator('.catalog-detail').getByRole('button',{name:/Voir ce service/}).click();
 await page.getByRole('button',{name:/Choisir ce service pour réserver/}).click();
 await page.locator('#login-email').fill('client@example.test');
 await page.locator('#login-password').fill('DemoClient123!');
 await page.getByRole('button',{name:/Se connecter/}).click();
 await expect(page.locator('#service')).toHaveValue(String(item.id));
 await page.getByLabel('Ville',{exact:true}).fill('Ville inexistante');
 await page.getByRole('button',{name:/^Rechercher/}).click();
 await expect(page.getByText('Aucun service ne correspond à votre recherche.',{exact:false})).toBeVisible();
});
