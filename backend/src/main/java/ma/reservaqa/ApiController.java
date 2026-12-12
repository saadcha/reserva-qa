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
 private final BookingService service; private final AvailabilityService availability;
 ApiController(BookingService service,AvailabilityService availability){this.service=service;this.availability=availability;}
 @GetMapping("/csrf") Map<String,String> csrf(CsrfToken token){return Map.of("token",token.getToken(),"headerName",token.getHeaderName());}
 @GetMapping("/auth/me") Map<String,Object> me(Authentication p){return Map.of("email",p.getName(),"roles",p.getAuthorities().stream().map(Object::toString).toList());}
 @GetMapping("/services") List<BookingService.ServiceDto> services(){return service.services();}
 @GetMapping("/services/{id}/slots") List<AvailabilityService.Range> slots(@PathVariable long id,@RequestParam java.time.LocalDate date){return availability.freeSlots(id,date);}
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
 record WindowRequest(Integer day,java.time.LocalTime start,java.time.LocalTime end){}
 @GetMapping("/provider/availability") List<AvailabilityService.Window> myWindows(Principal p){return availability.windows(availability.providerForEmail(p.getName()));}
 @PostMapping("/provider/availability") @ResponseStatus(HttpStatus.CREATED) AvailabilityService.Window addWindow(Principal p,@RequestBody WindowRequest r){if(r==null||r.day()==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);return availability.addWindow(p.getName(),r.day(),r.start(),r.end());}
 @DeleteMapping("/provider/availability/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) void deleteWindow(Principal p,@PathVariable long id){availability.removeWindow(p.getName(),id);}
 record LeaveRequest(LocalDateTime start,LocalDateTime end){}
 @GetMapping("/provider/leaves") List<AvailabilityService.Leave> myLeaves(Principal p){return availability.leaves(availability.providerForEmail(p.getName()));}
 @PostMapping("/provider/leaves") @ResponseStatus(HttpStatus.CREATED) AvailabilityService.Leave addLeave(Principal p,@RequestBody LeaveRequest r){if(r==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);return availability.addLeave(p.getName(),TimeRules.resolve(r.start()),TimeRules.resolve(r.end()));}
 @DeleteMapping("/provider/leaves/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) void deleteLeave(Principal p,@PathVariable long id){availability.removeLeave(p.getName(),id);}
}
