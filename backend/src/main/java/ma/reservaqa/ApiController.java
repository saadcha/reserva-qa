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
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController @RequestMapping("/api")
class ApiController {
 private final BookingService service;
 ApiController(BookingService service){this.service=service;}
 @GetMapping("/csrf") Map<String,String> csrf(CsrfToken token){return Map.of("token",token.getToken(),"headerName",token.getHeaderName());}
 @GetMapping("/auth/me") Map<String,String> me(Principal p){return Map.of("email",p.getName());}
 @GetMapping("/services") List<BookingService.ServiceDto> services(){return service.services();}
 record BookingRequest(Long serviceId,Instant start,LocalDateTime localStart){}
 @PostMapping("/bookings") @ResponseStatus(HttpStatus.CREATED)
 BookingService.BookingDto book(Principal p,@RequestBody BookingRequest request){
  if(request==null||request.serviceId()==null||(request.start()==null)==(request.localStart()==null))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Fournir un seul horaire : start ou localStart.");
  Instant start=request.start();
  if(request.localStart()!=null){
   var offsets=ZoneId.of("Africa/Casablanca").getRules().getValidOffsets(request.localStart());
   if(offsets.size()!=1)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Heure locale ambiguë ou inexistante.");
   start=request.localStart().atOffset(offsets.get(0)).toInstant();
  }
  try{return service.create(p.getName(),request.serviceId(),start);}
  catch(DataIntegrityViolationException e){
   Throwable t=e;while(t.getCause()!=null)t=t.getCause();
   if(t instanceof java.sql.SQLException sql && "23P01".equals(sql.getSQLState()))throw new ResponseStatusException(HttpStatus.CONFLICT,"Créneau déjà réservé.");
   throw e;
  }
 }
 @GetMapping("/bookings/me") List<BookingService.BookingDto> mine(Principal p){service.expire();return service.mine(p.getName());}
 @PostMapping("/bookings/{id}/pay") ResponseEntity<Void> pay(Principal p,@PathVariable long id){return service.pay(p.getName(),id)?ResponseEntity.noContent().build():ResponseEntity.status(HttpStatus.CONFLICT).build();}
}
