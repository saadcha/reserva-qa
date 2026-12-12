package ma.reservaqa;
import java.security.Principal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController @RequestMapping("/api")
class ApiController {
 private final BookingService service; private final AvailabilityService availability; private final CatalogService catalog; private final AccountService accounts; private final OverviewService overview; private final PublicCatalogService publicCatalog; private final AdminMonitoringService monitoring; private final AdminActionService adminActions;
 ApiController(BookingService service,AvailabilityService availability,CatalogService catalog,AccountService accounts,OverviewService overview,PublicCatalogService publicCatalog,AdminMonitoringService monitoring,AdminActionService adminActions){this.service=service;this.availability=availability;this.catalog=catalog;this.accounts=accounts;this.overview=overview;this.publicCatalog=publicCatalog;this.monitoring=monitoring;this.adminActions=adminActions;}
 @GetMapping("/csrf") Map<String,String> csrf(CsrfToken token){return Map.of("token",token.getToken(),"headerName",token.getHeaderName());}
 @GetMapping("/auth/me") Map<String,Object> me(Authentication p){return Map.of("email",p.getName(),"roles",p.getAuthorities().stream().map(Object::toString).toList());}
 @PostMapping("/auth/register") @ResponseStatus(HttpStatus.CREATED) void register(@RequestBody AccountService.Registration r){accounts.register(r);}
 record ResetRequest(String email){}
 @PostMapping("/auth/reset-request") @ResponseStatus(HttpStatus.NO_CONTENT) void resetRequest(@RequestBody ResetRequest r){if(r==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);accounts.requestReset(r.email());}
 record ResetConfirmation(String token,String password){}
 @PostMapping("/auth/reset") @ResponseStatus(HttpStatus.NO_CONTENT) void reset(@RequestBody ResetConfirmation r){if(r==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);accounts.reset(r.token(),r.password());}
 record PasswordChange(String currentPassword,String newPassword){}
 @PostMapping("/account/password") @ResponseStatus(HttpStatus.NO_CONTENT) void changePassword(Principal p,@RequestBody PasswordChange r){if(r==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);accounts.changePassword(p.getName(),r.currentPassword(),r.newPassword());}
 @GetMapping("/admin/users") List<AccountService.UserDto> users(){return accounts.all();}
 @GetMapping("/admin/users/page") AccountService.UserPage searchUsers(@RequestParam(defaultValue="") String q,@RequestParam(defaultValue="20") int limit,@RequestParam(defaultValue="0") long afterId){return accounts.searchUsers(q,limit,afterId);}
 @GetMapping("/admin/providers/page") AdminMonitoringService.Page<AdminMonitoringService.Provider> adminProviders(@RequestParam(defaultValue="") String q,@RequestParam(defaultValue="ALL") String status,@RequestParam(defaultValue="20") int limit,@RequestParam(defaultValue="0") long afterId){return monitoring.providers(q,status,limit,afterId);}
 @GetMapping("/admin/services/page") AdminMonitoringService.Page<AdminMonitoringService.Offering> adminServices(@RequestParam(defaultValue="") String q,@RequestParam(defaultValue="ALL") String status,@RequestParam(defaultValue="20") int limit,@RequestParam(defaultValue="0") long afterId){return monitoring.offerings(q,status,limit,afterId);}
 @GetMapping("/admin/bookings/page") AdminMonitoringService.Page<AdminMonitoringService.Booking> adminBookings(@RequestParam(defaultValue="") String q,@RequestParam(defaultValue="ALL") String status,@RequestParam(defaultValue="20") int limit,@RequestParam(defaultValue="0") long afterId){service.expire();return monitoring.bookings(q,status,limit,afterId);}
 @PostMapping("/admin/services/{id}/archive") @ResponseStatus(HttpStatus.NO_CONTENT) void adminArchive(Principal p,@PathVariable long id){adminActions.archive(p.getName(),id);}
 @PostMapping("/admin/services/{id}/reactivate") @ResponseStatus(HttpStatus.NO_CONTENT) void adminReactivate(Principal p,@PathVariable long id){adminActions.reactivate(p.getName(),id);}
 @PostMapping("/admin/bookings/{id}/cancel") @ResponseStatus(HttpStatus.NO_CONTENT) void adminCancel(Principal p,@PathVariable long id){adminActions.cancel(p.getName(),id);}
 record EnabledRequest(Boolean enabled){}
 @PatchMapping("/admin/users/{id}/enabled") @ResponseStatus(HttpStatus.NO_CONTENT) void enabled(Principal p,@PathVariable long id,@RequestBody EnabledRequest r){if(r==null||r.enabled()==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);accounts.setEnabled(p.getName(),id,r.enabled());}
 @GetMapping("/admin/demo-mailbox") Map<String,String> mailbox(@RequestParam String email){return Map.of("token",accounts.readDemoMessage(email));}
 @GetMapping("/simulated-emails/page") OverviewService.EmailPage simulatedEmailPage(Principal p,@RequestParam(defaultValue="20") int limit,@RequestParam(required=false) Long beforeId){service.expire();return overview.simulatedEmailPage(p.getName(),limit,beforeId);}
 @GetMapping("/simulated-emails") List<OverviewService.SimulatedEmail> simulatedEmails(Principal p){service.expire();return overview.simulatedEmails(p.getName());}
 @PostMapping("/simulated-emails/{id}/read") @ResponseStatus(HttpStatus.NO_CONTENT) void readEmail(Principal p,@PathVariable long id){overview.markEmailRead(p.getName(),id);}
 @GetMapping("/notifications") List<OverviewService.Notice> notifications(Principal p){service.expire();return overview.notices(p.getName());}
 @PostMapping("/notifications/{id}/read") @ResponseStatus(HttpStatus.NO_CONTENT) void markRead(Principal p,@PathVariable long id){overview.markRead(p.getName(),id);}
 @PostMapping("/notifications/read-all") Map<String,Integer> readAll(Principal p){return Map.of("updated",overview.markAllRead(p.getName()));}
 @GetMapping("/dashboard") OverviewService.Dashboard dashboard(Principal p){service.expire();return overview.dashboard(p.getName());}
 @GetMapping("/catalog/services") PublicCatalogService.Page publicServices(@RequestParam(defaultValue="") String q,@RequestParam(defaultValue="") String city,@RequestParam(defaultValue="") String category,@RequestParam(defaultValue="12") int limit,@RequestParam(defaultValue="0") int offset){return publicCatalog.search(q,city,category,limit,offset);}
 @GetMapping("/catalog/services/{id}") PublicCatalogService.PublicService publicService(@PathVariable long id){return publicCatalog.service(id);}
 @GetMapping("/catalog/providers/{id}") PublicCatalogService.Provider publicProvider(@PathVariable long id){return publicCatalog.provider(id);}
 @GetMapping("/services") List<BookingService.ServiceDto> services(){return service.services();}
 @GetMapping("/services/{id}/slots") List<AvailabilityService.Range> slots(@PathVariable long id,@RequestParam java.time.LocalDate date,@RequestParam(defaultValue="15") int step){return availability.freeSlots(id,date,step);}
 @GetMapping("/services/{id}/availability") List<AvailabilityService.Window> serviceWindows(@PathVariable long id){return availability.windows(availability.providerForService(id));}
 record BookingRequest(Long serviceId,Instant start,LocalDateTime localStart){}
 private Instant requestedTime(Instant start,LocalDateTime local){
  if((start==null)==(local==null))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Fournir un seul horaire : start ou localStart.");
  return local==null?start:TimeRules.resolve(local);
 }
 private ResponseStatusException conflictIfExclusion(DataIntegrityViolationException e){
  Throwable t=e;while(t.getCause()!=null)t=t.getCause();
  if(t instanceof java.sql.SQLException sql && "23P01".equals(sql.getSQLState()))return new ResponseStatusException(HttpStatus.CONFLICT,"Créneau déjà réservé.");
  throw e;
 }
 @PostMapping("/bookings") @ResponseStatus(HttpStatus.CREATED)
 BookingService.BookingDto book(Principal p,@RequestBody BookingRequest request){
  if(request==null||request.serviceId()==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Données incomplètes.");
  Instant start=requestedTime(request.start(),request.localStart());
  try{return service.create(p.getName(),request.serviceId(),start);}catch(DataIntegrityViolationException e){throw conflictIfExclusion(e);}
 }
 @GetMapping("/bookings/me") List<BookingService.BookingDto> mine(Principal p){service.expire();return service.mine(p.getName());}
 @PostMapping("/bookings/{id}/pay") ResponseEntity<Void> pay(Principal p,@PathVariable long id){return service.pay(p.getName(),id)?ResponseEntity.noContent().build():ResponseEntity.status(HttpStatus.CONFLICT).build();}
 record RescheduleRequest(Instant start,LocalDateTime localStart){}
 @PostMapping("/bookings/{id}/cancel") @ResponseStatus(HttpStatus.NO_CONTENT) void cancel(Principal p,@PathVariable long id){service.cancel(p.getName(),id);}
 @PatchMapping("/bookings/{id}/reschedule") BookingService.BookingDto reschedule(Principal p,@PathVariable long id,@RequestBody RescheduleRequest request){
  if(request==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
  try{return service.reschedule(p.getName(),id,requestedTime(request.start(),request.localStart()));}catch(DataIntegrityViolationException e){throw conflictIfExclusion(e);}
 }
 @GetMapping("/provider/profile") CatalogService.Profile providerProfile(Principal p){return catalog.profile(p.getName());}
 @PutMapping("/provider/profile") CatalogService.Profile updateProviderProfile(Principal p,@RequestBody CatalogService.Profile input){return catalog.updateProfile(p.getName(),input);}
 @GetMapping("/provider/bookings/page") BookingService.ProviderBookingPage providerBookingsPage(Principal p,@RequestParam(defaultValue="10") int limit,@RequestParam(required=false) Instant beforeStart,@RequestParam(required=false) Long beforeId,@RequestParam(defaultValue="ALL") String status){service.expire();return service.providerPage(p.getName(),limit,beforeStart,beforeId,status);}
 @GetMapping("/provider/bookings") List<BookingService.BookingDto> providerBookings(Principal p){service.expire();return service.forProvider(p.getName());}
 @GetMapping("/provider/services") List<CatalogService.Item> myServices(Principal p){return catalog.mine(p.getName());}
 @PostMapping("/provider/services") @ResponseStatus(HttpStatus.CREATED) CatalogService.Item addService(Principal p,@RequestBody CatalogService.Input r){return catalog.create(p.getName(),r);}
 @PutMapping("/provider/services/{id}") CatalogService.Item updateService(Principal p,@PathVariable long id,@RequestBody CatalogService.Input r){return catalog.update(p.getName(),id,r);}
 @DeleteMapping("/provider/services/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) void archiveService(Principal p,@PathVariable long id){catalog.archive(p.getName(),id);}
 @PostMapping("/provider/services/{id}/reactivate") CatalogService.Item reactivateService(Principal p,@PathVariable long id){return catalog.reactivate(p.getName(),id);}
 record WindowRequest(Integer day,java.time.LocalTime start,java.time.LocalTime end){}
 @GetMapping("/provider/availability") List<AvailabilityService.Window> myWindows(Principal p){return availability.windows(availability.providerForEmail(p.getName()));}
 @PostMapping("/provider/availability") @ResponseStatus(HttpStatus.CREATED) AvailabilityService.Window addWindow(Principal p,@RequestBody WindowRequest r){if(r==null||r.day()==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);return availability.addWindow(p.getName(),r.day(),r.start(),r.end());}
 @DeleteMapping("/provider/availability/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) void deleteWindow(Principal p,@PathVariable long id){availability.removeWindow(p.getName(),id);}
 record LeaveRequest(LocalDateTime start,LocalDateTime end){}
 @GetMapping("/provider/leaves") List<AvailabilityService.Leave> myLeaves(Principal p){return availability.leaves(availability.providerForEmail(p.getName()));}
 @PostMapping("/provider/leaves") @ResponseStatus(HttpStatus.CREATED) AvailabilityService.Leave addLeave(Principal p,@RequestBody LeaveRequest r){if(r==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);return availability.addLeave(p.getName(),TimeRules.resolve(r.start()),TimeRules.resolve(r.end()));}
 @DeleteMapping("/provider/leaves/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) void deleteLeave(Principal p,@PathVariable long id){availability.removeLeave(p.getName(),id);}
}
