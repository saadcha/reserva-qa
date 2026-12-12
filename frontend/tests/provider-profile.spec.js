import {test,expect} from '@playwright/test';
test('un prestataire gère sa fiche et publie son service',async({page})=>{
 const unique=Date.now(); const email=`provider-${unique}@example.test`;
 await page.goto('/'); await page.getByRole('button',{name:'Créer un compte'}).click();
 await page.locator('#extra-email').fill(email);await page.locator('#extra-role').selectOption('PROVIDER');await page.locator('#extra-password').fill('FictifProvider123!');
 await page.getByRole('button',{name:'Créer mon compte'}).click();await expect(page.getByText('Compte créé.',{exact:false})).toBeVisible();
 await page.locator('#login-email').fill(email);await page.locator('#login-password').fill('FictifProvider123!');await page.getByRole('button',{name:'Se connecter'}).click();
 await page.locator('#profile-name').fill(`Cabinet ${unique}`);await page.locator('#profile-city').fill('Tanger');await page.locator('#profile-description').fill('Présentation fictive');
 await page.getByRole('button',{name:'Enregistrer ma fiche'}).click();await expect(page.getByText('Fiche publique enregistrée.')).toBeVisible();
 await page.locator('#catalog-name').fill(`Service ${unique}`);await page.locator('#catalog-category-provider').fill('Bien-être');await page.locator('#catalog-description').fill('Un service fictif');await page.getByRole('button',{name:'Créer le service'}).click();
 await expect(page.locator('.provider-services article').filter({hasText:`Service ${unique}`})).toBeVisible();
 await page.getByRole('button',{name:'Déconnexion'}).click();await page.getByLabel('Rechercher',{exact:true}).fill(`Service ${unique}`);await page.getByRole('button',{name:/^Rechercher/}).click();
 const card=page.locator('.service-card').filter({hasText:`Service ${unique}`});await expect(card).toContainText('Tanger');await expect(card).toContainText(`Cabinet ${unique}`);await expect(card).toContainText('Un service fictif');
});
