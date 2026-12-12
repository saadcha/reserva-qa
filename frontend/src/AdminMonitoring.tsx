import {FormEvent,useEffect,useState} from 'react';

type Kind='providers'|'services'|'bookings';
type Provider={id:number;name:string;email:string;city:string;enabled:boolean};
type Offering={id:number;name:string;category:string;providerName:string;priceMad:string;active:boolean};
type Booking={id:number;serviceName:string|null;providerName:string;clientEmail:string;start:string;status:string};
type Entry=Provider|Offering|Booking;
const statusLabels:Record<string,string>={PENDING:'En attente',CONFIRMED:'Confirmée',CANCELLED:'Annulée',EXPIRED:'Expirée',COMPLETED:'Terminée'};
const titles:Record<Kind,string>={providers:'Prestataires',services:'Services',bookings:'Réservations'};
const options:Record<Kind,[string,string][]>={providers:[['ALL','Tous les comptes'],['ACTIVE','Actifs'],['DISABLED','Désactivés']],services:[['ALL','Tous les services'],['ACTIVE','Actifs'],['ARCHIVED','Archivés']],bookings:[['ALL','Tous les statuts'],...Object.entries(statusLabels)]};
function Results({kind}:{kind:Kind}){
 const [input,setInput]=useState(''),[q,setQ]=useState(''),[status,setStatus]=useState('ALL'),[cursors,setCursors]=useState<number[]>([0]),[rows,setRows]=useState<Entry[]>([]),[hasMore,setHasMore]=useState(false),[loading,setLoading]=useState(true),[error,setError]=useState(''),[revision,setRevision]=useState(0);
 const [saving,setSaving]=useState(false),[feedback,setFeedback]=useState('');
 const cursor=cursors[cursors.length-1];
 useEffect(()=>{const c=new AbortController();setRows([]);setHasMore(false);setError('');setLoading(true);
  const params=new URLSearchParams({q,status,limit:'20',afterId:String(cursor)});
  fetch(`/api/admin/${kind}/page?${params}`,{signal:c.signal}).then(r=>{if(!r.ok)throw Error();return r.json();}).then(d=>{setRows(d.items);setHasMore(d.hasMore);}).catch(e=>{if(e.name!=='AbortError')setError('Chargement impossible. Réessayez.');}).finally(()=>{if(!c.signal.aborted)setLoading(false);});return()=>c.abort();
 },[kind,q,status,cursor,revision]);
 async function action(row:Entry){
  const operation=kind==='services'?((row as Offering).active?'archive':'reactivate'):'cancel';
  const text=kind==='services'?(operation==='archive'?'Archiver ce service ?':'Réactiver ce service ?'):'Annuler cette réservation ? La règle des 24 heures reste applicable.';
  if(!window.confirm(text))return;setSaving(true);setFeedback('');try{
   const tokenResponse=await fetch('/api/csrf');if(!tokenResponse.ok)throw Error();const c=await tokenResponse.json();
   const response=await fetch(`/api/admin/${kind}/${row.id}/${operation}`,{method:'POST',headers:{[c.headerName]:c.token}});if(!response.ok)throw Error(String(response.status));
   setRevision(v=>v+1);setFeedback(operation==='archive'?'Service archivé.':operation==='reactivate'?'Service réactivé.':'Réservation annulée.');
  }catch(e){setFeedback(e instanceof Error&&e.message==='409'?'Action refusée : réservation active, statut ou délai de 24 heures.':e instanceof Error&&(e.message==='403'||e.message==='404')?'Action impossible : compte prestataire désactivé, élément absent ou droits insuffisants.':'Action non confirmée. Actualisez avant de réessayer.');}finally{setSaving(false);}
 }
 function search(e:FormEvent){e.preventDefault();setQ(input.trim());setCursors([0]);setRevision(v=>v+1);}
 function changeStatus(value:string){setStatus(value);setCursors([0]);}
 return <section className="admin-monitor-results" aria-label={`Suivi des ${titles[kind].toLowerCase()}`}><form onSubmit={search}><label htmlFor="admin-monitor-search">Rechercher {titles[kind].toLowerCase()}</label><input id="admin-monitor-search" value={input} onChange={e=>setInput(e.target.value)} maxLength={120} placeholder={kind==='providers'?'Nom, ville ou e-mail':kind==='services'?'Service, catégorie ou prestataire':'Service, client ou prestataire'}/><label htmlFor="admin-monitor-status">Filtrer par statut</label><select id="admin-monitor-status" value={status} onChange={e=>changeStatus(e.target.value)}>{options[kind].map(([value,name])=><option key={value} value={value}>{name}</option>)}</select><button className="outline-button">Rechercher dans {titles[kind].toLowerCase()}</button></form>
 <div className="booking-list">{loading?<p role="status">Chargement…</p>:error?<p role="alert">{error}</p>:rows.length===0?<p>Aucun résultat pour ces filtres.</p>:rows.map(row=><article key={row.id}><div>{kind==='providers'?(()=>{const r=row as Provider;return <><strong>{r.name}</strong><span>{r.email} · {r.city||'Ville non renseignée'}</span><small>{r.enabled?'Compte actif':'Compte désactivé'}</small></>;})():kind==='services'?(()=>{const r=row as Offering;return <><strong>{r.name} · {r.priceMad} MAD</strong><span>{r.providerName} · {r.category}</span><small>{r.active?'Service actif':'Service archivé'}</small></>;})():(()=>{const r=row as Booking;return <><strong>#{r.id} · {statusLabels[r.status]||r.status}</strong><span>{r.serviceName||'Service historique'} · {r.providerName}</span><small>{r.clientEmail} · {new Intl.DateTimeFormat('fr-MA',{dateStyle:'medium',timeStyle:'short',timeZone:'Africa/Casablanca'}).format(new Date(r.start))}</small></>;})()}</div>{kind==='services'&&<button type="button" className="outline-button" disabled={saving} onClick={()=>action(row)}>{(row as Offering).active?'Archiver':'Réactiver'}</button>}{kind==='bookings'&&['PENDING','CONFIRMED'].includes((row as Booking).status)&&<button type="button" className="outline-button" disabled={saving} onClick={()=>action(row)}>Annuler la réservation</button>}</article>)}</div>{feedback&&<p role="status" className="booking-message">{feedback}</p>}
 <nav className="catalog-pagination" aria-label={`Pages ${titles[kind].toLowerCase()}`}><button type="button" disabled={loading||cursors.length===1} onClick={()=>setCursors(p=>p.slice(0,-1))}>← Précédent</button><span aria-live="polite">Page {cursors.length}</span><button type="button" disabled={loading||!hasMore} onClick={()=>{const last=rows.at(-1);if(last)setCursors(p=>[...p,last.id]);}}>Suivant →</button></nav><p className="field-hint">Archivage refusé si une réservation active future dépend du service ; annulation soumise à la règle des 24 heures. Les comptes se gèrent dans la liste des utilisateurs.</p></section>;
}
export function AdminMonitoring(){
 const [kind,setKind]=useState<Kind>('providers');
 return <section className="admin-monitor"><h3>Supervision de la plateforme</h3><p className="field-hint">Consultez les prestataires, les services et les réservations.</p><div className="admin-monitor-tabs" aria-label="Sections de supervision">{(Object.keys(titles) as Kind[]).map(k=><button type="button" key={k} aria-pressed={kind===k} onClick={()=>setKind(k)}>{titles[k]}</button>)}</div><Results key={kind} kind={kind}/></section>;
}
