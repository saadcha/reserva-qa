import { test, expect } from '@playwright/test';

function weekdayInTwoWeeks(){
  const now=new Date();const local=new Intl.DateTimeFormat('en-CA',{timeZone:'Africa/Casablanca',year:'numeric',month:'2-digit',day:'2-digit'}).format(now);
  const day=new Date(`${local}T12:00:00Z`);day.setUTCDate(day.getUTCDate()+14);
  while(day.getUTCDay()===0||day.getUTCDay()===6)day.setUTCDate(day.getUTCDate()+1);
  return day.toISOString().slice(0,10);
}
test('inscription, recherche, réservation, paiement et notification', async ({page})=>{
  const email=`e2e-${Date.now()}-${Math.floor(Math.random()*1e6)}@example.test`;
  await page.goto('/');await page.getByRole('button',{name:'Créer un compte'}).click();
  await page.locator('#extra-email').fill(email);await page.locator('#extra-password').fill('E2eFictif123!');
  await page.getByRole('button',{name:'Créer mon compte'}).click();await expect(page.getByText('Compte créé.',{exact:false})).toBeVisible();
  await page.locator('#login-email').fill(email);await page.locator('#login-password').fill('E2eFictif123!');await page.getByRole('button',{name:'Se connecter'}).click();
  await page.locator('#search-date').fill(weekdayInTwoWeeks());await page.locator('#search-step').selectOption('5');
  await page.getByRole('button',{name:'Chercher les créneaux'}).click();await page.locator('.slot-results button').first().click();
  await page.getByRole('button',{name:'Réserver ce créneau'}).click();await expect(page.getByText('Réservation en attente créée.',{exact:false})).toBeVisible();
  await expect(page.getByText('prix à la réservation',{exact:false})).toBeVisible();
  await expect(page.getByLabel('Récapitulatif de réservation')).toContainText('En attente de paiement simulé');
  await expect(page.getByLabel('Récapitulatif de réservation')).toContainText('MAD');
  await page.locator('#booking-filter').selectOption('CONFIRMED');await expect(page.getByText('Aucune réservation pour ce filtre.')).toBeVisible();await page.locator('#booking-filter').selectOption('ALL');
  await page.getByRole('button',{name:'Payer (simulé)'}).click();await expect(page.getByText('Paiement fictif accepté',{exact:false})).toBeVisible();await expect(page.getByLabel('Récapitulatif de réservation')).toHaveCount(0);
  const inbox=page.locator('.simulated-inbox');await inbox.getByRole('button',{name:'Actualiser les e-mails ↻'}).click();
  const emailMessage=inbox.locator('article').filter({hasText:'Réservation confirmée'}).first();await expect(emailMessage).toBeVisible();await emailMessage.getByRole('button',{name:'Lire'}).click();await expect(emailMessage.getByText('aucun message réel',{exact:false})).toBeVisible();await expect(emailMessage.getByText('· Lu',{exact:false})).toBeVisible();
  await page.getByRole('button',{name:'Actualiser le tableau ↻'}).click();
  const notice=page.locator('.overview article').filter({hasText:'Réservation confirmée'}).first();await expect(notice).toBeVisible();
  await notice.getByRole('button',{name:'Marquer comme lue'}).click();await expect(notice.locator('span')).toHaveText(/· Lue$/);
  const row=page.locator('.booking-list article').filter({hasText:'Confirmée'}).first();await row.getByRole('button',{name:'Reporter'}).click();
  const date=new Date(`${weekdayInTwoWeeks()}T12:00:00Z`);date.setUTCDate(date.getUTCDate()+7);
  await row.locator('input[type="datetime-local"]').fill(`${date.toISOString().slice(0,10)}T15:00`);
  await row.getByRole('button',{name:'Confirmer le report'}).click();await expect(page.getByText('Réservation reportée.')).toBeVisible();
  page.once('dialog',dialog=>dialog.accept());await row.getByRole('button',{name:'Annuler',exact:true}).click();await expect(page.getByText('Réservation annulée.')).toBeVisible();

});
test('espaces prestataire et administrateur visibles après connexion', async({page})=>{
  await page.goto('/');await page.locator('#login-email').fill('prestataire@example.test');await page.locator('#login-password').fill('DemoPrestataire123!');await page.getByRole('button',{name:'Se connecter'}).click();
  await expect(page.getByText('ESPACE PRESTATAIRE')).toBeVisible();await expect(page.getByRole('heading',{name:'Tableau de bord'})).toBeVisible();
  const serviceName=`E2E-service-${Date.now()}`;await page.locator('#catalog-name').fill(serviceName);await page.getByRole('button',{name:'Créer le service'}).click();
  const service=page.locator('.provider-services article').filter({hasText:serviceName});await expect(service).toBeVisible();
  page.once('dialog',dialog=>dialog.accept());await service.getByRole('button',{name:'Archiver'}).click();await expect(service.getByText('Archivé',{exact:false})).toBeVisible();
  await service.getByRole('button',{name:'Réactiver'}).click();await expect(service.getByText('Actif',{exact:false})).toBeVisible();
  await page.getByRole('button',{name:'Déconnexion'}).click();await page.locator('#login-email').fill('admin@example.test');await page.locator('#login-password').fill('DemoAdmin123!');await page.getByRole('button',{name:'Se connecter'}).click();
  await expect(page.getByText('ESPACE ADMINISTRATEUR')).toBeVisible();await expect(page.getByRole('heading',{name:'Tableau de bord'})).toBeVisible();
  await page.locator('#admin-user-filter').fill('prestataire@example.test');await expect(page.locator('[aria-label="Résultats des comptes"] article').filter({hasText:'prestataire@example.test'})).toBeVisible();
});
